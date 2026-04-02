package com.hitwh.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hitwh.entity.Ticket;
import com.hitwh.entity.TicketOrganizer;
import com.hitwh.mapper.TicketMapper;
import com.hitwh.service.TicketOrganizerService;
import com.hitwh.service.TicketService;
import com.hitwh.result.Result;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;



@Slf4j
@Service
public class TicketServiceImpl
        extends ServiceImpl<TicketMapper, Ticket>
        implements TicketService {


    @Autowired
    private TicketOrganizerService ticketOrganizerService;
    // 发布票务 + 关联主办方（加事务，保证要么都成功、要么都失败）
    @Override
    @Transactional
    public void publishTicket(Ticket ticket, List<Integer> organizerIds) {
        log.info("【票务Service】开始保存票务 - 名称：{}，商户ID：{}", ticket.getName(), ticket.getMerchantId());

        // 1. 保存票务
        this.save(ticket);
        log.debug("【票务Service】票务保存成功 - ID：{}", ticket.getId());

        // 2. 生成关联关系
        List<TicketOrganizer> relations = organizerIds.stream()
                .map(organizerId -> {
                    TicketOrganizer relation = new TicketOrganizer();
                    relation.setTicketId(ticket.getId());
                    relation.setOrganizerId(organizerId);
                    return relation;
                }).collect(Collectors.toList());

        // 3. 批量保存关联关系
        ticketOrganizerService.saveBatch(relations);
        log.info("【票务Service】票务{}关联主办方{}成功", ticket.getId(), organizerIds);
    }

    @Autowired
    private StringRedisTemplate stringRedisTemplate;
    private static final String STOCK_PREFIX = "ticket:stock:";

    @PostConstruct // 项目启动时自动执行
    public void initTicketStockToRedis() {
        log.info("【库存初始化】开始加载所有票务库存到Redis");
        // 查询所有有效票务（status=1）
        List<Ticket> validTickets = this.lambdaQuery().eq(Ticket::getStatus, 1).list();
        // 批量初始化到Redis
        Map<String, String> stockMap = new HashMap<>();
        for (Ticket ticket : validTickets) {
            stockMap.put(STOCK_PREFIX + ticket.getId(), ticket.getStock().toString());
        }
        if (!stockMap.isEmpty()) {
            stringRedisTemplate.opsForValue().multiSet(stockMap);
        }
        log.info("【库存初始化】完成，共加载{}个票务库存", validTickets.size());
    }



    // 按类型/城市/时间分页查询票务
    public Page<Ticket> pageByCondition(
            Integer pageNum,
            Integer pageSize,
            String type,       // 票务类型
            String city,       // 城市
            Date startTime,    // 举办开始时间（筛选>=这个时间）
            Date endTime) {    // 举办结束时间（筛选<=这个时间）


        log.debug("【票务Service】构建查询条件 - 类型：{}，城市：{}，开始时间：{}，结束时间：{}",
                type, city, startTime, endTime);
        // 1. 构建分页对象
        Page<Ticket> page = new Page<>(pageNum, pageSize);

        // 2. 构建查询条件（MyBatis-Plus 条件构造器，超简单）
        LambdaQueryWrapper<Ticket> queryWrapper = new LambdaQueryWrapper<>();

        // 3. 按条件筛选（非空才加条件，避免查不到数据）
        if (StringUtils.hasText(type)) {
            queryWrapper.eq(Ticket::getType, type); // 按类型精准匹配
        }
        if (StringUtils.hasText(city)) {
            queryWrapper.eq(Ticket::getCity, city); // 按城市精准匹配
        }
        if (startTime != null) {
            queryWrapper.ge(Ticket::getStartTime, startTime); // 举办时间>=startTime
        }
        if (endTime != null) {
            queryWrapper.le(Ticket::getEndTime, endTime); // 举办时间<=endTime
        }

        // 4. 按发布时间倒序（最新的票务在前）
        queryWrapper.orderByDesc(Ticket::getCreateTime);

        // 5. 执行分页查询
        Page<Ticket> result = this.page(page, queryWrapper);
        log.debug("【票务Service】查询完成 - 总条数：{}", result.getTotal());

        return result;
    }

    @Override
    public Result<String> merchantUpdateTicket(Integer merchantId, Integer id,Ticket ticket){
        log.info("【票务修改】商户{}开始修改票务 - ID：{}", merchantId, id);

        Ticket dbTicket = this.getById(id);
        if (dbTicket == null) {
            log.warn("【票务修改】商户{}修改失败 - 票务{}不存在", merchantId, id);
            return Result.fail("票务不存在");
        }
        if (!dbTicket.getMerchantId().equals(merchantId)) {
            log.warn("【票务修改】商户{}试图修改不属于自己的票务{}", merchantId, id);
            return Result.fail("只能修改自己发布的票务");
        }

        // 3. 执行修改
        ticket.setId(id);
        boolean updateSuccess = this.updateById(ticket);
        if (!updateSuccess) {
            log.error("【票务修改】商户{}修改票务{}失败", merchantId, id);
            return Result.fail("修改失败");
        }

        log.info("【票务修改】商户{}修改票务{}成功", merchantId, id);
        return Result.success("票务修改成功");
    }


    @Override
    public Result<String> merchantDeleteTicket(Integer merchantId, Integer id) {
        log.info("【票务删除】商户{}开始删除票务 - ID：{}", merchantId, id);

        Ticket dbTicket = this.getById(id);
        if (dbTicket == null) {
            log.warn("【票务删除】商户{}删除失败 - 票务{}不存在", merchantId, id);
            return Result.fail("票务不存在");
        }
        if (!dbTicket.getMerchantId().equals(merchantId)) {
            log.warn("【票务删除】商户{}试图删除不属于自己的票务{}", merchantId, id);
            return Result.fail("只能删除自己发布的票务");
        }

        // 3. 执行删除
        boolean deleteSuccess = this.removeById(id);
        if (!deleteSuccess) {
            log.error("【票务删除】商户{}删除票务{}失败", merchantId, id);
            return Result.fail("删除失败");
        }

        log.info("【票务删除】商户{}删除票务{}成功", merchantId, id);
        return Result.success("票务删除成功");
    }
}
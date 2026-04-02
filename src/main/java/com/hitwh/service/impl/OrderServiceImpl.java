package com.hitwh.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hitwh.entity.Order;
import com.hitwh.entity.Ticket;
import com.hitwh.mapper.OrderMapper;
import com.hitwh.mapper.TicketMapper;
import com.hitwh.service.OrderService;
import com.hitwh.util.ThreadLocalUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;
import java.util.concurrent.TimeUnit;


@Slf4j
@Service
public class OrderServiceImpl
        extends ServiceImpl<OrderMapper, Order>
        implements OrderService {

    // 1. 注入票务Mapper（查票务信息）
    @Autowired
    private TicketMapper ticketMapper;

    // 2. 注入Redis（防超卖）
    @Autowired
    private StringRedisTemplate stringRedisTemplate;

    // 3. Redis库存key前缀（固定值，方便管理）
    private static final String STOCK_PREFIX = "ticket:stock:";

    @Override
    @Transactional
    public void buyTicket(Integer ticketId, Integer num) {
        // TODO: 订单生成
        num = 1 ;//默认一张票
        Ticket ticket = ticketMapper.selectById(ticketId);
        if (ticket == null || ticket.getStatus() != 1) {
            log.warn("【订单Service】购票失败 - 票务{}不存在或已下架", ticketId);
            throw new RuntimeException("票务不存在或已下架");
        }

        Integer userId = ThreadLocalUtil.get("userId");
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime startTime = ticket.getStartTime();
        LocalDateTime endTime = ticket.getEndTime();

        // 校验1：票务未设置购票时间段
        if (startTime == null || endTime == null) {
            log.warn("【订单Service】用户{}购票失败 - 票务{}未配置购票时间段", userId, ticketId);
            throw new RuntimeException("该票务暂未开放购票，请稍后再试");
        }

        // 校验2：当前时间早于购票开始时间
        if (now.isBefore(startTime)) {
            log.warn("【订单Service】用户{}购票失败 - 票务{}购票未开始（开始时间：{}）",
                    userId, ticketId, startTime);
            throw new RuntimeException(String.format("购票尚未开始，开始时间：%s", startTime));
        }

        // 校验3：当前时间晚于购票结束时间
        if (now.isAfter(endTime)) {
            log.warn("【订单Service】用户{}购票失败 - 票务{}购票已结束（结束时间：{}）",
                    userId, ticketId, endTime);
            throw new RuntimeException(String.format("购票已结束，结束时间：%s", endTime));
        }



        // 防重Key：user:order:防重:用户ID:票务ID
        String lockKey = "user:order:lock:" + ThreadLocalUtil.get("userId") + ":" + ticketId;
        // 设置5秒过期（防止死锁），只有不存在时才设置（原子操作）
        Boolean lock = stringRedisTemplate.opsForValue().setIfAbsent(lockKey, "1", 5, TimeUnit.SECONDS);
        if (Boolean.FALSE.equals(lock)) {
            log.warn("【订单Service】用户{}请勿重复购票 - 票务{}", ThreadLocalUtil.get("userId"), ticketId);
            throw new RuntimeException("请勿重复提交订单，请稍后再试");
        }

        String stockKey = STOCK_PREFIX + ticketId; // 拼接Redis key：ticket:stock:1
        Long remainStock = stringRedisTemplate.opsForValue().decrement(stockKey, num);
        if (remainStock < 0) {
            stringRedisTemplate.opsForValue().increment(stockKey, num); // 把扣减的库存加回去
            log.warn("【订单Service】购票失败 - 票务{}库存不足", ticketId);
            throw new RuntimeException("库存不足，购票失败");
        }
        Order order = new Order();
        order.setOrderNo(UUID.randomUUID().toString().replace("-", "")); // 唯一订单号
        order.setUserId(ThreadLocalUtil.get("userId")); // 当前登录用户ID
        order.setTicketId(ticketId); // 购票的票务ID
        order.setTicketNum(num); // 购票数量

        order.setTotalPrice(ticket.getPrice().multiply(new BigDecimal(num)));
        order.setStatus(1); // 1=已购票
        this.save(order); // 保存订单

        ticket.setStock(ticket.getStock() - num);
        ticketMapper.updateById(ticket);
        log.info("【订单Service】用户购票成功，票务{}库存剩余{}", ticketId, ticket.getStock());

    }
    @Override
    @Transactional
    public void refundTicket(Integer orderId) {
        log.info("【订单Service】开始退票 - 订单ID：{}", orderId);

        // 1. 校验订单
        Order order = this.getById(orderId);
        if (order == null || order.getStatus() != 1) {
            log.warn("【订单Service】退票失败 - 订单{}不存在或已退票", orderId);
            throw new RuntimeException("订单不存在或已退票");
        }

        // 2. 恢复Redis库存
        String stockKey = STOCK_PREFIX + order.getTicketId();
        stringRedisTemplate.opsForValue().increment(stockKey, order.getTicketNum());
        log.debug("【订单Service】票务{}库存恢复{}", order.getTicketId(), order.getTicketNum());

        // 3. 更新订单状态
        order.setStatus(2); // 已退票
        this.updateById(order);
        log.debug("【订单Service】订单{}状态更新为已退票", orderId);

        // 4. 恢复数据库库存
        Ticket ticket = ticketMapper.selectById(order.getTicketId());
        ticket.setStock(ticket.getStock() + order.getTicketNum());
        ticketMapper.updateById(ticket);
        log.debug("【订单Service】票务{}数据库库存恢复{}", order.getTicketId(), order.getTicketNum());
    }

    @Override
    public Page<Order> getMyOrders(Integer pageNum, Integer pageSize, Integer userId) {
        log.debug("【订单Service】查询用户{}的订单 - 页码{}，大小{}", userId, pageNum, pageSize);

        Page<Order> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<Order> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Order::getUserId, userId); // 只查自己的订单
        queryWrapper.orderByDesc(Order::getCreateTime);

        return this.page(page, queryWrapper);
    }
}
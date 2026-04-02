package com.hitwh.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hitwh.entity.Organizer;
import com.hitwh.entity.TicketOrganizer;
import com.hitwh.mapper.OrganizerMapper;
import com.hitwh.service.OrganizerService;
import com.hitwh.service.TicketOrganizerService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;


@Slf4j
@Service
public class OrganizerServiceImpl extends ServiceImpl<OrganizerMapper, Organizer> implements OrganizerService {

    @Autowired
    private TicketOrganizerService ticketOrganizerService; // 关联表Service

    // 1. 管理员分页查询主办方
    @Override
    public Page<Organizer> adminPage(Integer pageNum, Integer pageSize) {
        log.info("【主办方Service】管理员分页查询主办方 - 页码：{}，每页条数：{}", pageNum, pageSize);
        Page<Organizer> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<Organizer> wrapper = new LambdaQueryWrapper<>();
        wrapper.orderByDesc(Organizer::getCreateTime);
        return this.page(page, wrapper);
    }

    // 2. 管理员新增主办方
    @Override
    public void adminAddOrganizer(Organizer organizer, Integer adminId) {
        log.info("【主办方Service】管理员{}新增主办方 - 名称：{}", adminId, organizer.getName());
        if (!StringUtils.hasText(organizer.getName())) {
            throw new RuntimeException("主办方名称不能为空");
        }
        organizer.setCreateTime(LocalDateTime.now());
        organizer.setUpdateTime(LocalDateTime.now());
        boolean saveSuccess = this.save(organizer);
        if (!saveSuccess) {
            throw new RuntimeException("新增主办方失败");
        }
        log.info("【主办方Service】管理员{}新增主办方成功 - ID：{}", adminId, organizer.getId());
    }

    // 3. 管理员修改主办方
    @Override
    public void adminUpdateOrganizer(Organizer organizer, Integer adminId) {
        Integer organizerId = organizer.getId();
        log.info("【主办方Service】管理员{}修改主办方 - ID：{}，名称：{}", adminId, organizerId, organizer.getName());
        Organizer dbOrganizer = this.getById(organizerId);
        if (dbOrganizer == null) {
            throw new RuntimeException("主办方不存在");
        }
        if (!StringUtils.hasText(organizer.getName())) {
            throw new RuntimeException("主办方名称不能为空");
        }
        organizer.setUpdateTime(LocalDateTime.now());
        boolean updateSuccess = this.updateById(organizer);
        if (!updateSuccess) {
            throw new RuntimeException("修改主办方失败");
        }
        log.info("【主办方Service】管理员{}修改主办方{}成功", adminId, organizerId);
    }

    // 4. 管理员删除主办方
    @Override
    public void adminDeleteOrganizer(Integer id, Integer adminId) {
        log.info("【主办方Service】管理员{}删除主办方 - ID：{}", adminId, id);
        Organizer dbOrganizer = this.getById(id);
        if (dbOrganizer == null) {
            throw new RuntimeException("主办方不存在");
        }

        // 级联删除关联表数据（你的ticket_organizer表）
        LambdaQueryWrapper<TicketOrganizer> relationWrapper = new LambdaQueryWrapper<>();
        relationWrapper.eq(TicketOrganizer::getOrganizerId, id);
        ticketOrganizerService.remove(relationWrapper);

        boolean deleteSuccess = this.removeById(id);
        if (!deleteSuccess) {
            throw new RuntimeException("删除主办方失败");
        }
        log.info("【主办方Service】管理员{}删除主办方{}成功", adminId, id);
    }

    // 5. 普通用户根据票务ID查主办方
    @Override
    public List<Organizer> getOrganizersByTicketId(Integer ticketId) {
        log.info("【主办方Service】查询票务{}对应的主办方", ticketId);

        // 第一步：查ticket_organizer关联表，获取主办方ID列表
        List<Integer> organizerIds = ticketOrganizerService.getOrganizerIdsByTicketId(ticketId);

        if (organizerIds.isEmpty()) {
            log.warn("【主办方Service】票务{}未关联任何主办方", ticketId);
            return List.of();
        }

        // 第二步：根据主办方ID查主办方信息
        return this.listByIds(organizerIds);
    }
}
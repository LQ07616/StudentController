package com.hitwh.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.hitwh.entity.Organizer;

import java.util.List;

public interface OrganizerService extends IService<Organizer> {
    // 管理员分页查询主办方
    Page<Organizer> adminPage(Integer pageNum, Integer pageSize);

    // 管理员新增主办方
    void adminAddOrganizer(Organizer organizer, Integer adminId);

    // 管理员修改主办方
    void adminUpdateOrganizer(Organizer organizer, Integer adminId);

    // 管理员删除主办方
    void adminDeleteOrganizer(Integer id, Integer adminId);

    // 普通用户/商户/管理员根据票务ID查对应的主办方
    List<Organizer> getOrganizersByTicketId(Integer ticketId);
}
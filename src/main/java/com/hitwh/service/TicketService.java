// TicketService.java
package com.hitwh.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.hitwh.entity.Ticket;
import com.hitwh.result.Result;

import java.util.Date;
import java.util.List;

public interface TicketService extends IService<Ticket> {
    // 第三阶段新增：发布票务并关联主办方
    void publishTicket(Ticket ticket, List<Integer> organizerIds);


    Page<Ticket> pageByCondition(Integer pageNum, Integer pageSize, String type, String city, Date startTime, Date endTime);

    Result<String> merchantUpdateTicket(Integer merchantId, Integer id,Ticket ticket);

    Result<String> merchantDeleteTicket(Integer merchantId, Integer id );
}
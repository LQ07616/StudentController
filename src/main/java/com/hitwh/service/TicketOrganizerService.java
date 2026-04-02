package com.hitwh.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.hitwh.entity.TicketOrganizer;

import java.util.List;

public interface TicketOrganizerService extends IService<TicketOrganizer> {
    List<Integer> getOrganizerIdsByTicketId(Integer ticketId);

}
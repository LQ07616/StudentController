package com.hitwh.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hitwh.entity.TicketOrganizer;
import com.hitwh.mapper.TicketOrganizerMapper;
import com.hitwh.service.TicketOrganizerService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
public class TicketOrganizerServiceImpl extends ServiceImpl<TicketOrganizerMapper, TicketOrganizer> implements TicketOrganizerService {

    // 根据票务ID查询关联的主办方ID列表
    @Override
    public List<Integer> getOrganizerIdsByTicketId(Integer ticketId) {
        LambdaQueryWrapper<TicketOrganizer> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(TicketOrganizer::getTicketId, ticketId);
        List<TicketOrganizer> relations = this.list(wrapper);
        // 提取主办方ID
        return relations.stream()
                .map(TicketOrganizer::getOrganizerId)
                .collect(Collectors.toList());
    }
}
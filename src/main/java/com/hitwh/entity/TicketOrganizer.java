package com.hitwh.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("ticket_organizer")
public class TicketOrganizer {
    @TableId
    private Integer ticketId;
    @TableField
    private Integer organizerId;
}
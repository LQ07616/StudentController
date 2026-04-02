// OrderService.java
package com.hitwh.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.hitwh.entity.Order;

public interface OrderService extends IService<Order> {

    void buyTicket(Integer ticketId, Integer num);

    void refundTicket(Integer orderId);

    Page<Order> getMyOrders(Integer pageNum, Integer pageSize, Integer userId);
}
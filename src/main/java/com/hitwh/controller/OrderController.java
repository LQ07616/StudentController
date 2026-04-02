package com.hitwh.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hitwh.entity.Order;
import com.hitwh.service.OrderService;
import com.hitwh.result.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@Tag(name = "订单接口")
@Slf4j
@RestController
@RequestMapping("/orders")
public class OrderController {

    @Autowired
    private OrderService orderService;

    @Operation(summary = "普通用户购票")
    // 1. 普通用户购票
    @PostMapping
    public Result<String> buy(
            @RequestParam Integer ticketId,
            @RequestParam(defaultValue = "1") Integer num,
            HttpServletRequest request) {
        // 1. 普通用户权限校验
        Result<Void> checkResult = checkUserPermission(request);
        if (checkResult != null) {
            return Result.fail(checkResult.getMsg());
        }

        // 2. 业务逻辑
        Integer userId = (Integer) request.getAttribute("userId");
        log.info("【订单购票】用户{}开始购票 - 票务ID：{}，数量：{}", userId, ticketId, num);

        try {
            orderService.buyTicket(ticketId, num); // 传入userId（适配Service改造）
        } catch (RuntimeException e) {
            log.warn("【订单购票】用户{}购票失败 - 票务ID：{}，原因：{}", userId, ticketId, e.getMessage());
            return Result.fail(e.getMessage());
        } catch (Exception e) {
            log.error("【订单购票】用户{}购票异常 - 票务ID：{}", userId, ticketId, e);
            return Result.fail("购票失败：系统异常");
        }

        log.info("【订单购票】用户{}购票成功 - 票务ID：{}，数量：{}", userId, ticketId, num);
        return Result.success("购票成功");
    }


    @Operation(summary = "普通用户退票")
    // 2. 普通用户退票
    @PutMapping("/{id}/refund")
    public Result<String> refund(
            @PathVariable Integer id,
            HttpServletRequest request) {
        // 1. 普通用户权限校验
        Result<Void> checkResult = checkUserPermission(request);
        if (checkResult != null) {
            return Result.fail(checkResult.getMsg());
        }

        // 2. 校验是不是自己的订单
        Integer userId = (Integer) request.getAttribute("userId");
        log.info("【订单退票】用户{}开始退票 - 订单ID：{}", userId, id);

        Order dbOrder = orderService.getById(id);
        if (dbOrder == null) {
            log.warn("【订单退票】用户{}退票失败 - 订单{}不存在", userId, id);
            return Result.fail("订单不存在");
        }
        if (!dbOrder.getUserId().equals(userId)) {
            log.warn("【订单退票】用户{}试图退不属于自己的订单{}", userId, id);
            return Result.fail("只能退自己的订单");
        }

        // 3. 执行退票
        try {
            orderService.refundTicket(id);
        } catch (RuntimeException e) {
            log.warn("【订单退票】用户{}退票失败 - 订单{}，原因：{}", userId, id, e.getMessage());
            return Result.fail(e.getMessage());
        }

        log.info("【订单退票】用户{}退票成功 - 订单ID：{}", userId, id);
        return Result.success("退票成功");
    }


    @Operation(summary = "普通用户查询自己的订单")
    // 3. 普通用户查询自己的订单
    @GetMapping("/my")
    public Result<Page<Order>> myOrders(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            HttpServletRequest request) {
        // 1. 普通用户权限校验
        Result<Void> checkResult = checkUserPermission(request);
        if (checkResult != null) {
            return Result.fail(checkResult.getMsg());
        }

        // 2. 查自己的订单
        Integer userId = (Integer) request.getAttribute("userId");
        log.info("【订单查询】用户{}查询自己的订单 - 页码：{}，大小：{}", userId, page, size);

        Page<Order> pageResult = orderService.getMyOrders(page, size, userId);

        log.info("【订单查询】用户{}查询成功 - 总条数：{}", userId, pageResult.getTotal());
        return Result.success("查询成功", pageResult);
    }

    @Operation(summary = "管理员查看全平台订单")
    // 4. 管理员查看全平台订单
    @GetMapping("/all")
    public Result<Page<Order>> allOrders(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            HttpServletRequest request) {
        // 1. 管理员权限校验
        Result<Void> checkResult = checkAdminPermission(request);
        if (checkResult != null) {
            return Result.fail(checkResult.getMsg());
        }

        // 2. 查全量订单
        Integer adminId = (Integer) request.getAttribute("userId");
        log.info("【订单查询】管理员{}查询全平台订单 - 页码：{}，大小：{}", adminId, page, size);

        Page<Order> pageResult = orderService.page(new Page<>(page, size));

        log.info("【订单查询】管理员{}查询成功 - 总条数：{}", adminId, pageResult.getTotal());
        return Result.success("查询成功", pageResult);
    }

    private Result<Void> checkUserPermission(HttpServletRequest request) {
        Integer userId = (Integer) request.getAttribute("userId");
        Integer userType = (Integer) request.getAttribute("userType");

        log.debug("【订单权限校验】当前用户 - ID：{}，类型：{}", userId, userType);

        if (userId == null || userType == null) {
            log.warn("【订单权限校验】用户未登录");
            return Result.fail("请先登录");
        }
        if (userType != 0) {
            log.warn("【订单权限校验】用户{}（类型{}）非普通用户，无权限操作订单", userId, userType);
            return Result.fail("仅普通用户可操作订单");
        }
        return null;
    }

    // 校验管理员（userType=2）
    private Result<Void> checkAdminPermission(HttpServletRequest request) {
        Integer userId = (Integer) request.getAttribute("userId");
        Integer userType = (Integer) request.getAttribute("userType");

        if (userId == null || userType == null) {
            return Result.fail("请先登录");
        }
        if (userType != 2) {
            log.warn("【订单权限校验】用户{}（类型{}）无管理员权限", userId, userType);
            return Result.fail("仅管理员可查看全平台订单");
        }
        return null;
    }
}
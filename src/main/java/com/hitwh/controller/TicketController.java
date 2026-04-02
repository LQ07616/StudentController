package com.hitwh.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hitwh.entity.Ticket;
import com.hitwh.service.TicketService;
import com.hitwh.result.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.util.Date;
import java.util.List;

@Tag(name = "票务接口")
@Slf4j
@RestController
@RequestMapping("/tickets")
public class TicketController {

    @Autowired
    private TicketService ticketService;

    @Operation(summary = "分页查询票务")
    // 1. 分页查询
    @GetMapping("/page")
    public Result<Page<Ticket>> pageByCondition(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String type,       // 可选：票务类型
            @RequestParam(required = false) String city,       // 可选：城市
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") Date startTime, // 举办开始时间
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") Date endTime) { // 举办结束时间

        Page<Ticket> pageResult = ticketService.pageByCondition(page, size, type, city, startTime, endTime);
        return Result.success("查询成功", pageResult);
    }

    @Operation(summary = "商户发布票务")
    // 2. 商户发布票务
    @PostMapping
    public Result<String> publish(
            @RequestBody Ticket ticket,
            @RequestParam List<Integer> organizerIds,
            HttpServletRequest request) {
        // 1. 商户权限校验
        Result<Void> checkResult = checkMerchantPermission(request);
        if (checkResult != null) {
            return Result.fail(checkResult.getMsg());
        }

        // 2. 业务逻辑
        Integer merchantId = (Integer) request.getAttribute("userId");
        log.info("【票务发布】商户{}开始发布票务 - 名称：{}，关联主办方：{}", merchantId, ticket.getName(), organizerIds);

        ticket.setMerchantId(merchantId); // 绑定发布商户ID
        try {
            ticketService.publishTicket(ticket, organizerIds);
        } catch (Exception e) {
            log.error("【票务发布】商户{}发布失败 - 名称：{}", merchantId, ticket.getName(), e);
            return Result.fail("发布失败：" + e.getMessage());
        }

        log.info("【票务发布】商户{}发布成功 - 票务ID：{}", merchantId, ticket.getId());
        return Result.success("票务发布成功");
    }


    @Operation(summary = "商户修改自己的票务")
    // 3. 商户修改自己的票务
    @PutMapping("/{id}")
    public Result<String> update(
            @PathVariable Integer id,
            @RequestBody Ticket ticket,
            HttpServletRequest request) {
        // 1. 商户权限校验
        Result<Void> checkResult = checkMerchantPermission(request);
        if (checkResult != null) {
            return Result.fail(checkResult.getMsg());
        }

        // 2. 校验是不是自己的票务
        Integer merchantId = (Integer) request.getAttribute("userId");
        return ticketService.merchantUpdateTicket(merchantId,id, ticket);
        }




        @Operation(summary = "商户删除自己的票务")
    // 4. 商户删除自己的票务
    @DeleteMapping("/{id}")
    public Result<String> delete(
            @PathVariable Integer id,
            HttpServletRequest request) {
        // 1. 商户权限校验
        Result<Void> checkResult = checkMerchantPermission(request);
        if (checkResult != null) {
            return Result.fail(checkResult.getMsg());
        }

        Integer merchantId = (Integer) request.getAttribute("userId");
        return ticketService.merchantDeleteTicket(merchantId, id);

    }


    @Operation(summary = "商户查询自己的票务")
    // 商户查自己的票务
    @GetMapping("/my")
    public Result<Page<Ticket>> myTickets(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            HttpServletRequest request) {
        // 商户权限校验
        Result<Void> checkResult = checkMerchantPermission(request);
        if (checkResult != null) {
            return Result.fail(checkResult.getMsg());
        }

        Integer merchantId = (Integer) request.getAttribute("userId");
        log.info("【票务查询】商户{}查询自己的票务 - 页码：{}，大小：{}", merchantId, page, size);

        // 只查自己发布的票务
        Page<Ticket> pageResult = ticketService.lambdaQuery()
                .eq(Ticket::getMerchantId, merchantId)
                .page(new Page<>(page, size));

        return Result.success("查询成功", pageResult);
    }




    // 权限判断：是否是商户（userType=1）
    private Result<Void> checkMerchantPermission(HttpServletRequest request) {
        // 从拦截器解析的request中取用户信息
        Integer userId = (Integer) request.getAttribute("userId");
        Integer userType = (Integer) request.getAttribute("userType");

        log.debug("【票务权限校验】当前用户 - ID：{}，类型：{}", userId, userType);

        if (userId == null || userType == null) {
            log.warn("【票务权限校验】用户未登录");
            return Result.fail("请先登录");
        }
        if (userType != 1) {
            log.warn("【票务权限校验】用户{}（类型{}）非商户，无权限操作票务", userId, userType);
            return Result.fail("仅商户可操作票务");
        }
        return null; // 校验通过
    }
}
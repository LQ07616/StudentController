package com.hitwh.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hitwh.entity.Organizer;
import com.hitwh.service.OrganizerService;
import com.hitwh.result.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 管理员主办方管理接口（增删改查）
 */
@Tag(name = "主办方相关接口")
@Slf4j
@RestController
@RequestMapping("/admin/organizers")
public class OrganizerController {

    @Autowired
    private OrganizerService organizerService;

    // 校验管理员权限（复用逻辑）
    private Result<Void> checkAdminPermission(HttpServletRequest request) {
        Integer userId = (Integer) request.getAttribute("userId");
        Integer userType = (Integer) request.getAttribute("userType");
        if (userId == null || userType == null || userType != 2) {
            return Result.fail("仅管理员可操作主办方");
        }
        return null;
    }

    @Operation(summary = "管理员分页查询主办方")
    // 1. 管理员分页查询主办方
    @GetMapping
    public Result<Page<Organizer>> page(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            HttpServletRequest request) {
        Result<Void> checkResult = checkAdminPermission(request);
        if (checkResult != null) {
            return Result.fail(checkResult.getMsg());
        }
        Page<Organizer> page = organizerService.adminPage(pageNum, pageSize);
        return Result.success("查询成功", page);
    }

    @Operation(summary = "管理员新增主办方")
    // 2. 管理员新增主办方
    @PostMapping
    public Result<String> add(
            @RequestBody Organizer organizer,
            HttpServletRequest request) {
        Result<Void> checkResult = checkAdminPermission(request);
        if (checkResult != null) {
            return Result.fail(checkResult.getMsg());
        }
        Integer adminId = (Integer) request.getAttribute("userId");
        organizerService.adminAddOrganizer(organizer, adminId);
        return Result.success("新增主办方成功");
    }

    @Operation(summary = "管理员修改主办方")
    // 3. 管理员修改主办方
    @PutMapping("/{id}")
    public Result<String> update(
            @PathVariable Integer id,
            @RequestBody Organizer organizer,
            HttpServletRequest request) {
        Result<Void> checkResult = checkAdminPermission(request);
        if (checkResult != null) {
            return Result.fail(checkResult.getMsg());
        }
        organizer.setId(id);
        Integer adminId = (Integer) request.getAttribute("userId");
        organizerService.adminUpdateOrganizer(organizer, adminId);
        return Result.success("修改主办方成功");
    }

    @Operation(summary = "管理员删除主办方")
    // 4. 管理员删除主办方
    @DeleteMapping("/{id}")
    public Result<String> delete(
            @PathVariable Integer id,
            HttpServletRequest request) {
        Result<Void> checkResult = checkAdminPermission(request);
        if (checkResult != null) {
            return Result.fail(checkResult.getMsg());
        }
        Integer adminId = (Integer) request.getAttribute("userId");
        organizerService.adminDeleteOrganizer(id, adminId);
        return Result.success("删除主办方成功");
    }


    @Operation(summary = "普通用户根据票务ID查主办方")
    // 普通用户根据票务ID查主办方
    @GetMapping("/ticket/{ticketId}")
    public Result<List<Organizer>> getByTicketId(@PathVariable Integer ticketId) {
        if (ticketId == null) {
            return Result.fail("票务ID不能为空");
        }
        List<Organizer> organizers = organizerService.getOrganizersByTicketId(ticketId);
        return Result.success("查询成功", organizers);
    }
}
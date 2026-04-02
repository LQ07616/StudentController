package com.hitwh.controller;


import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hitwh.entity.AdminLoginRequest;
import com.hitwh.entity.User;
import com.hitwh.service.AdminService;
import com.hitwh.service.UserService;
import com.hitwh.result.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;


@Tag(name = "管理员模块", description = "管理员登录、主办方管理、用户管理、批量导入")
@Slf4j
@RestController
@RequestMapping("/admin")
public class AdminController {

    @Autowired
    private AdminService adminService;

    @Autowired
    private UserService userService;

    @Operation(summary = "管理员登录", description = "仅平台管理员可登录，返回token")
    @PostMapping("/login")
    public Result<String> adminLogin(@RequestBody AdminLoginRequest request) {
        log.info("【管理员登录】接受请求 - 账号: {}", request.getAccount());
        return adminService.adminLogin(request.getAccount(), request.getPassword());
    }

    @Operation(summary = "查询所有用户", description = "仅平台管理员可查询所有用户")
    @GetMapping("/users")
    public Result<Page<User>> listUsers(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize
            ,HttpServletRequest request) {
        // 1. 权限校验
        Result<Void> checkResult = checkAdminPermission(request);
        if (checkResult != null) {
            return Result.fail(checkResult.getMsg());
        }

        // 2. 执行分页查询
        log.info("【管理员接口】开始查询所有用户 - 页码：{}，每页条数：{}", pageNum, pageSize);
        Page<User> userPage = userService.page(new Page<>(pageNum, pageSize));

        // 3. 日志 + 返回结果
        log.info("【管理员接口】用户查询成功 - 总条数：{}，当前页条数：{}", userPage.getTotal(), userPage.getRecords().size());
        return Result.success("查询成功", userPage);
    }



    @Operation(summary = "添加用户", description = "平台管理员可添加用户")
    @PostMapping("/users")
    public Result<String> addUser(@RequestBody User user, HttpServletRequest request) {
        // 1. 权限校验
        Result<Void> checkResult = checkAdminPermission(request);
        if (checkResult != null) {
            return Result.fail(checkResult.getMsg());
        }

        Integer currentAdminId = (Integer) request.getAttribute("userId");
        return userService.adminAddUser(user, currentAdminId);
    }

    @Operation(summary = "更新用户信息", description = "平台管理员可更新用户信息")
    @PutMapping("/users/{id}")
    public Result<String> updateUser(
            @PathVariable Integer id,
            @RequestBody User user,
            HttpServletRequest request) {
        // 1. 权限校验
        Result<Void> checkResult = checkAdminPermission(request);
        if (checkResult != null) {
            return Result.fail(checkResult.getMsg());
        }
        // 2. 业务逻辑
        Integer currentAdminId = (Integer) request.getAttribute("userId");
        return  userService.adminUpdateUser(user, currentAdminId , id);
    }



    @Operation(summary = "删除用户", description = "平台管理员删除用户")
    @DeleteMapping("/users/{id}")
    public Result<String> deleteUser(
            @PathVariable Integer id,
            HttpServletRequest request) {
        // 1. 权限校验
        Result<Void> checkResult = checkAdminPermission(request);
        if (checkResult != null) {
            return Result.fail(checkResult.getMsg());
        }
        // 2. 业务逻辑
        Integer currentAdminId = (Integer) request.getAttribute("userId");
        return userService.adminDeleteUser(id,currentAdminId);
    }



    @Operation(summary = "批量导入用户", description = "平台管理员可批量导入用户")
    @PostMapping("/users/import")
    public Result<String> importUsers(
            @RequestParam("file") MultipartFile file,
            HttpServletRequest request){
        // 1. 权限校验
        Result<Void> checkResult = checkAdminPermission(request);
        if (checkResult != null) {
            return Result.fail(checkResult.getMsg());
        }

        // 2. 业务逻辑
        Integer currentAdminId = (Integer) request.getAttribute("userId");
        return userService.importUsers(file,currentAdminId);
    }



    private Result<Void> checkAdminPermission(HttpServletRequest request) {
        // 1. 从request中取出拦截器解析的用户信息
        Integer userId = (Integer) request.getAttribute("userId");
        Integer userType = (Integer) request.getAttribute("userType");

        log.debug("【管理员权限校验】当前登录用户 - ID：{}，类型：{}", userId, userType);

        // 2. 校验逻辑
        if (userId == null || userType == null) {
            log.warn("【权限校验失败】用户未登录或Token解析异常");
            return Result.fail("请先登录");
        }
        if (userType != 2) {
            log.warn("【权限校验失败】用户{}（类型{}）无管理员权限", userId, userType);
            return Result.fail("仅管理员可执行此操作");
        }

        // 3. 校验通过
        log.debug("【权限校验成功】用户{}为管理员，允许操作", userId);
        return null; // 返回null表示校验通过
    }

}

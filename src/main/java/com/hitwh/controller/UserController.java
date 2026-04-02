package com.hitwh.controller;


import com.hitwh.entity.User;
import com.hitwh.service.UserService;
import com.hitwh.result.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;


@Tag(name = "用户模块", description = "用户注册/登录/个人信息管理")
@Slf4j
@RestController
@RequestMapping("/users")
public class UserController {

    // 注入UserService
    @Autowired
    private UserService userService;

    @Operation(summary = "用户注册", description = "支持普通用户/商户注册")
    @PostMapping("/register")
    public Result<String> register(@RequestBody User user) {
        log.info("【用户注册】接收请求 - 手机号：{}，用户类型：{}", user.getPhone(), user.getUserType());
        Result<String> result = userService.register(user);
        if (result.getCode() == 200) {
            log.info("【用户注册】成功 - 手机号：{}", user.getPhone());
        } else {
            log.warn("【用户注册】失败 - 手机号{}：{}", user.getPhone(), result.getMsg());
        }
        return result;
    }

    @Operation(summary = "用户登录", description = "返回token，后续接口需携带token访问")
    @PostMapping("/login")
    public Result<String> login(@RequestBody User user) {
        String loginKey = user.getPhone() != null ? user.getPhone() : user.getMerchantCode();
        log.info("【用户登录】接收请求 - 登录标识：{}", loginKey);
        // 调用业务层
        Result<String> result = userService.login(user);
        // 记录响应结果
        if (result.getCode() == 200) {
            log.info("【用户登录】成功 - 登录标识：{}", loginKey);
        } else {
            log.warn("【用户登录】失败 - 登录标识{}：{}", loginKey, result.getMsg());
        }
        return result;
    }


    @Operation(summary = "查询个人信息", description = "需登录，返回当前用户脱敏信息")
    // 1. 查询个人信息
    @GetMapping("/info")
    public Result<User> getMyInfo(HttpServletRequest request) {
        Integer userId = (Integer) request.getAttribute("userId");
        if (userId == null) {
            return Result.fail("请先登录");
        }
        User user = userService.getMyInfo(userId);
        return Result.success("查询成功", user);
    }

    @Operation(summary = "修改个人信息", description = "需登录")
    @PutMapping("/info")
    public Result<String> updateMyInfo(@RequestBody User user, HttpServletRequest request) {
        Integer userId = (Integer) request.getAttribute("userId");
        if (userId == null) {
            return Result.fail("请先登录");
        }
        // 强制绑定当前用户ID（Controller层最后一次校验）
        user.setId(userId);
        userService.updateMyInfo(user);
        return Result.success("修改个人信息成功");
    }

}

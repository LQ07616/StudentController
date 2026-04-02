package com.hitwh.result;

import lombok.Data;

@Data
public class Result<T> {
    // 状态码：200=成功，500=失败
    private int code;
    // 提示消息（比如“注册成功”“密码错误”）
    private String msg;
    // 接口返回的数据（比如登录成功返回用户信息，查询列表返回数据列表）
    private T data;

    public Result() {
    }

    public Result(int code, String msg, T data) {
        this.code = code;
        this.msg = msg;
        this.data = data;
    }

    // 1. 成功（带数据）：比如查询列表返回“查询成功”+列表数据
    public static <T> Result<T> success(String msg, T data) {
        Result<T> result = new Result<>();
        result.setCode(200);
        result.setMsg(msg);
        result.setData(data);
        return result;
    }

    // 2. 成功（不带数据）：比如注册成功、登录成功，只返回提示语
    public static <T> Result<T> success(String msg) {
        return success(msg, null);
    }

    // 3. 失败（不带数据）：比如手机号已注册、密码错误，返回错误提示
    public static <T> Result<T> fail(String msg) {
        Result<T> result = new Result<>();
        result.setCode(500);
        result.setMsg(msg);
        result.setData(null);
        return result;
    }

}

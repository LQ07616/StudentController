package com.hitwh.entity;

import lombok.Data;

@Data // Lombok 自动生成 getter/setter
public class AdminLoginRequest {
    private String account;
    private String password;
}
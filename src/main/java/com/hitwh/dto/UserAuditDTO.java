package com.hitwh.dto;


import lombok.Data;

@Data
public class UserAuditDTO {
    private Integer id;          // 商户ID
    private String phone;       // 商户手机号
    private String nickname;    // 商户昵称
    private Integer userType;   // 用户类型（1=商户）
    private Integer status;     // 审核状态（0=待审核）
}

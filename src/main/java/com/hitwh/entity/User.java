package com.hitwh.entity;

import com.alibaba.excel.annotation.ExcelProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.Date;

@Schema(description = "用户")
@Data
public class User {
    // 对应user表的id字段（主键，自增）
    @Schema(description = "主键")
    private Integer id;
    @ExcelProperty(value="手机号")
    @Schema(description = "手机号")
    // 对应phone字段（手机号，登录账号）
    private String phone;
    @Schema(description = "密码")
    // 对应password字段（MD5加密后的密码）
    private String password;
    @ExcelProperty(value="用户种类")
    @Schema(description = "用户种类")
    // 对应user_type字段（0-普通用户，1-商户用户  2-平台管理员（状态默认1，无需审核））
    private Integer userType;
    // 对应nickname字段（唯一昵称）
    @Schema(description = "唯一昵称")
    private String nickname;
    // 对应merchant_code字段（仅商户用户有）
    @Schema(description = "仅商户拥有的code")
    private String merchantCode;
    @Schema(description = "审核状态")
    // 对应status字段（0-审核中，1-正常，2-审核不通过）
    private Integer auditStatus;

    // 对应create_time字段（创建时间）
    private Date createTime;
}

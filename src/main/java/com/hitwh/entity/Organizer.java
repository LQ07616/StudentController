package com.hitwh.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.Date;

@Schema(description = "主办方")
@Data
@TableName("organizer")
public class Organizer {
    @TableId(type = IdType.AUTO)
    @Schema(description = "主键")
    private Integer id;
    @Schema(description = "名称")
    private String name;
    @Schema(description = "手机号")
    private String phone;
    @Schema(description = "地址")
    private String address;
    @Schema(description = "状态")
    private Integer status; // 0=禁用，1=正常
    @TableField(fill = FieldFill.INSERT)

    private LocalDateTime createTime;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
package com.hitwh.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import java.math.BigDecimal;
import java.util.Date;

@Schema(description = "订单表")
@Data
@TableName("`order`") // order是SQL关键字，需要加反引号
public class Order {
    @TableId(type = IdType.AUTO)
    @Schema(description = "ID,主键自增")
    private Integer id;
    @Schema(description = "订单编号")
    private String orderNo;
    @Schema(description = "用户ID")
    private Integer userId; // 关联第二阶段的user表
    @Schema(description = "票务ID")
    private Integer ticketId; // 关联第三阶段的ticket表
    @Schema(description = "订单数量")
    private Integer ticketNum;
    @Schema(description = "订单总价")
    private BigDecimal totalPrice;
    @Schema(description = "订单状态")
    private Integer status; // 1=已购票，2=已退票
    @TableField(fill = FieldFill.INSERT)
    @Schema(description = "创建时间")
    private Date createTime;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    @Schema(description = "更新时间")
    private Date updateTime;
}
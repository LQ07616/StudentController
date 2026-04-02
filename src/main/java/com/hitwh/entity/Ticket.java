package com.hitwh.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Date;
import java.util.List;

@Schema(description = "票务表")
@Data
@TableName("ticket")
public class Ticket {
    @TableId(type = IdType.AUTO)
    @Schema(description = "票务ID,主键")
    private Integer id;
    @Schema(description = "票务名称")
    private String name;
    @Schema(description = "票务类型")
    private String type;
    @Schema(description = "票务价格")
    private BigDecimal price;
    @Schema(description = "票务库存")
    private Integer stock;
    @Schema(description = "开始时间")
    private LocalDateTime startTime;
    @Schema(description = "结束时间")
    private LocalDateTime endTime;
    @Schema(description = "举办城市")
    private String city;
    @Schema(description = "票务状态")
    private Integer status; // 0=下架，1=上架
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
    private Integer merchantId; // 关联第二阶段的user表

    // 多对多关联：一个票务对应多个主办方（非数据库字段）
    @TableField(exist = false)
    private List<Organizer> organizers;
}
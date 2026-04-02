package com.hitwh.entity;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.Date;

@Schema(description = "商户审核表")
@Data
public class Audit {
    @Schema(description = "商户审核表id,主键自增")
    // 对应audit表的id字段（主键，自增）
    private Integer id;
    @Schema(description = "商户id")
    // 对应merchant_id字段（关联user表的商户id）
    private Integer merchantId;
    @Schema(description = "商户审核状态")
    // 对应audit_status字段（0-审核中，1-通过，2-不通过）
    private Integer auditStatus;
    @Schema(description = "驳回理由")
    // 对应reject_reason字段（驳回理由）
    private String rejectReason;
    @Schema(description = "审核时间")
    // 对应audit_time字段（审核时间）
    private Date auditTime;
}

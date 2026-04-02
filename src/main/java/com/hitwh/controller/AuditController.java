package com.hitwh.controller;

import com.hitwh.entity.Audit;
import com.hitwh.entity.User;
import com.hitwh.service.AuditService;
import com.hitwh.result.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "商户审核接口")
@Slf4j
@RestController
@RequestMapping("/audit")
public class AuditController {
    @Autowired
    private AuditService auditService;

    /**
     * 1. 查询待审核商户列表（GET：纯查询，无敏感参数）
     * 路径：http://localhost:8080/audit/wait-list
     */

    @Operation(summary = "查询待审核商户列表")
    @GetMapping("/merchants/wait-list")
    public Result<List<User>> getWaitAuditMerchant() {
        log.info("【商户审核】接受请求 - 查询待审核商户列表");
        Result<List<User>> result = auditService.getWaitAuditMerchant();
        if(result.getCode() == 200){
            log.info("【商户审核】返回结果 - 待审核商户数量：{}", result.getData().size());
        }else{
            log.warn("【商户审核】查询失败：{}", result.getMsg());
        }
        return result;
    }

    /**
     * 2. 审核商户
     * 参数：JSON格式的Audit对象（merchantId/auditStatus/rejectReason）
     */
    @Operation(summary = "管理员审核商户")
    @PostMapping("/merchants/do-audit")
    public Result<String> auditMerchant(@RequestBody Audit audit) {
        log.info("【商户审核】接受请求 - 审核商户：{}", audit);
        Result<String> result = auditService.auditMerchant(audit);
        if(result.getCode() == 200){
            log.info("【商户审核】成功 - 商户ID：{}",audit.getMerchantId());
        }else{
            log.warn("【商户审核】失败 - 商户ID：{}",audit.getMerchantId());
        }
        return result;
    }


}

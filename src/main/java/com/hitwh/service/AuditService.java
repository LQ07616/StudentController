package com.hitwh.service;

import com.hitwh.entity.Audit;
import com.hitwh.entity.User;
import com.hitwh.result.Result;

import java.util.List;

/**
 * 审核业务逻辑接口
 */
public interface AuditService {
    /**
     * 1. 查询待审核商户列表
     */
    Result<List<User>> getWaitAuditMerchant();

    /**
     * 2. 审核商户（通过/拒绝）
     */
    Result<String> auditMerchant(Audit audit);
}
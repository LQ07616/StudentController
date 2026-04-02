package com.hitwh.mapper;


import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.hitwh.entity.Audit;
import com.hitwh.entity.User;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface AuditMapper extends BaseMapper<Audit> {
    /**
     * 1. 查询待审核商户列表（user表：类型1+状态0）
     */
    List<User> selectWaitAuditMerchant();

    /**
     * 2. 插入审核记录（首次审核时，往audit表加记录）
     */
    int insertAudit(Audit audit);

    /**
     * 3. 更新审核记录（重复审核时，更新已有记录）
     */
    int updateAudit(Audit audit);

    /**
     * 4. 根据商户ID查询审核记录（判断是否已审核过）
     */
    Audit selectAuditByMerchantId(Integer merchantId);

    /**
     * 5. 更新商户用户状态（核心：修改user表的status）
     */
    int updateMerchantStatus(@Param("merchantId") Integer merchantId,@Param("audit_status") Integer audit_status);

}

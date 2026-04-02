package com.hitwh.service.impl;

import com.hitwh.entity.Audit;
import com.hitwh.entity.User;
import com.hitwh.exception.BusinessException;
import com.hitwh.mapper.AuditMapper;
import com.hitwh.mapper.UserMapper;
import com.hitwh.service.AuditService;
import com.hitwh.result.Result;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.List;
import java.util.concurrent.TimeUnit;



@Slf4j
@Service
public class AuditServiceImpl implements AuditService {

    // 注入审核Mapper+用户Mapper（需要操作两张表）
    @Autowired
    private AuditMapper auditMapper;
    @Autowired
    private UserMapper userMapper;
    @Autowired
    private StringRedisTemplate stringRedisTemplate; // 注入Redis模板

    private final static int MAX_RETRY = 5;
    // Redis key前缀，避免和其他业务冲突
    private static final String REDIS_NICKNAME_PREFIX = "nickname:lock:";
    private static final String REDIS_MERCODE_PREFIX = "mercode:lock";

    @Override
    public Result<List<User>> getWaitAuditMerchant() {
        // 查询待审核商户列表
        List<User> merchantList = auditMapper.selectWaitAuditMerchant();
        if (merchantList == null || merchantList.isEmpty()) {
            log.info("【商户审核】查询待审核商户 - 无待审核数据");
            return Result.success("暂无待审核商户", merchantList);
        }
        log.info("【商户审核】查询待审核商户 - 待审核商户数量：{}", merchantList.size());
        // 敏感信息置空（不返回密码）
        merchantList.forEach(merchant -> merchant.setPassword(null));
        return Result.success("查询待审核商户成功", merchantList);

    }


    @Override
    public Result<String> auditMerchant(Audit audit) {
        Integer merchantId = audit.getMerchantId();
        Integer auditStatus = audit.getAuditStatus();
        String rejectReason = audit.getRejectReason();
        // 1. 校验参数：商户ID和审核状态不能为空
        if (merchantId == null || auditStatus == null) {
            log.warn("【商户审核】审核商户 - 参数错误：商户ID/审核状态为空");
            //return Result.fail("参数错误：商户ID和审核状态不能为空");
            throw new BusinessException("参数错误：商户ID和审核状态不能为空");
        }
        // 2. 校验审核状态：只能是1（通过）/2（拒绝）
        if (auditStatus != 1 && auditStatus != 2) {
            log.warn("【商户审核】参数校验失败 - 商户ID{}，非法审核状态：{}", merchantId, auditStatus);
            //return Result.fail("审核状态错误：只能是1（通过）或2（拒绝）");
            throw new BusinessException("审核状态错误：只能是1（通过）或2（拒绝）");
        }

        // 3. 校验商户是否存在（防止传错ID）
        User merchant = userMapper.selectUserById(merchantId);
        if (merchant == null || merchant.getUserType() != 1) {
            log.warn("【商户审核】商户不存在 - 商户ID{}，非商户类型", merchantId);
            //return Result.fail("该商户不存在");
            throw new BusinessException("该商户不存在");
        }

        if (auditStatus == 2) {
            // 校验理由是否为空或空白字符串（比如只传了空格）
            if (rejectReason == null || rejectReason.trim().isEmpty()) {
                //return Result.fail("审核拒绝时必须填写驳回理由");
                throw new BusinessException("审核拒绝时必须填写驳回理由");
            }
        }

        if (auditStatus == 1) {
            // 生成唯一昵称
            String baseNickname = "商户_" + (System.currentTimeMillis() % 1000);
            String nickname = generateNickname(baseNickname);
            // 生成唯一商户编号
            String baseMerCode = "MER_" + (System.currentTimeMillis() % 10000);
            String merCode =generateMerCode(baseMerCode);

            // 更新商户信息
            int updateInfoCount = userMapper.updateMerchantInfo(merchantId, nickname, merCode);
            if (updateInfoCount == 0) {
                log.error("【商户审核】更新商户信息失败 - 商户ID{}", merchantId);
                //return Result.fail("生成商户昵称/编号失败");
                throw new BusinessException("生成商户昵称/编号失败");
            }
            log.info("【商户审核】生成商户信息 - 商户ID{}，昵称：{}，编号：{}", merchantId, nickname, merCode);
        }


        // 4. 核心：更新商户用户状态（1=通过，2=拒绝）
            int updateUserCount = auditMapper.updateMerchantStatus(merchantId, auditStatus);
            if (updateUserCount == 0) {
                log.error("【商户审核】商户状态更新失败 - 商户ID{}", merchantId);
                //return Result.fail("审核失败，商户状态更新失败");
                throw new BusinessException("审核失败，商户状态更新失败");
            }

            // 5. 设置审核时间（当前系统时间）
            audit.setAuditTime(new Date());
            // 6. 判断是否已有审核记录：有则更新，无则插入
            Audit existAudit = auditMapper.selectAuditByMerchantId(merchantId);
            int auditCount;
            if (existAudit == null) {
                // 首次审核：插入记录
                auditCount = auditMapper.insertAudit(audit);
            } else {
                // 重复审核：更新记录
                auditCount = auditMapper.updateAudit(audit);
            }

            if (auditCount > 0) {
                log.info("【商户审核】商户审核结果保存成功 - 商户ID{}", merchantId);
                return auditStatus == 1 ? Result.success("商户审核通过") : Result.success("商户审核拒绝");
            } else {
                log.error("【商户审核】商户审核结果保存失败 - 商户ID{}", merchantId);
                //return Result.fail("审核失败，审核记录保存失败");
                throw new BusinessException("审核失败，审核记录保存失败");
            }
        }

    private String generateNickname(String baseNickname) {
        int suffix = 0;
        int retryCount = 0;
        while (retryCount < MAX_RETRY) {
            String nickname = baseNickname + (suffix > 0 ? "_" + suffix : "");
            String redisKey = REDIS_NICKNAME_PREFIX + nickname;

            if (stringRedisTemplate.opsForValue().setIfAbsent(redisKey, "1", 1, TimeUnit.MINUTES)) {
                log.info("Redis锁成功 - 昵称：{}", nickname);
                return nickname;
            } else {
                suffix++;
                retryCount++;
                log.warn("Redis锁失败（昵称已存在）- 重试第{}次，新昵称：{}", retryCount, baseNickname + "_" + suffix);
            }
        }
        throw new BusinessException("生成昵称失败，请重试");
    }

    private String generateMerCode(String baseMerCode ) {
        int suffix = 0;
        int retryCount = 0;
        while (retryCount < MAX_RETRY) {
            String MerCode = baseMerCode + (suffix > 0 ? "_" + suffix : "");
            String redisKey = REDIS_MERCODE_PREFIX + MerCode;

            if (stringRedisTemplate.opsForValue().setIfAbsent(redisKey, "1", 1, TimeUnit.MINUTES)) {
                log.info("Redis锁成功 - 商户编号：{}", MerCode);
                return MerCode;
            } else {
                suffix++;
                retryCount++;
                log.warn("Redis锁失败（昵称已存在）- 重试第{}次，新昵称：{}", retryCount, baseMerCode + "_" + suffix);
            }
        }
        throw new BusinessException("生成昵称失败，请重试");
    }

    }

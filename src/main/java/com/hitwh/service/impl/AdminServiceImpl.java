package com.hitwh.service.impl;

import com.hitwh.entity.User;
import com.hitwh.exception.BusinessException;
import com.hitwh.service.AdminService;
import com.hitwh.util.JWTUtils;
import com.hitwh.result.Result;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class AdminServiceImpl implements AdminService {

    User admin = new User();
    private static final String FIXED_ADMIN_ACCOUNT = "AdminMaster";
    private static final String FIXED_ADMIN_PASSWORD = "AdminMaster";




    @Override
    public Result<String> adminLogin(String account, String password) {
        if (FIXED_ADMIN_ACCOUNT.equals(account) && FIXED_ADMIN_PASSWORD.equals(password)) {
            // 登录成功：构造管理员信息返回（无需存库，仅用于前端识别）

            admin.setId(0); // 管理员ID用0标识（与普通/商户用户ID区分）
            admin.setPhone(FIXED_ADMIN_ACCOUNT); // 账号用固定值
            admin.setUserType(2); // 标识为管理员（0=普通，1=商户，2=管理员）
            admin.setNickname("管理员");
            admin.setAuditStatus(1); // 管理员状态默认正常
            String token = JWTUtils.generateToken(admin.getId(), admin.getUserType());
            log.info("【管理员登录】登录成功 - 账号：{}", account);

            return Result.success("管理员登录成功", token);
        } else {
            log.warn("【管理员登录】登录失败 - 账号：{}", account);
            // 账号密码不匹配
            throw new BusinessException("管理员账号密码不匹配");
        }
    }
}

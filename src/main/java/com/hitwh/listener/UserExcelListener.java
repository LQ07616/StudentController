package com.hitwh.listener;

import com.alibaba.excel.context.AnalysisContext;
import com.alibaba.excel.event.AnalysisEventListener;
import com.hitwh.entity.User;
import com.hitwh.service.UserService;
import com.hitwh.util.MD5Util;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;

/**
 * Excel读取监听器：处理每行用户数据
 */
@Slf4j
public class UserExcelListener extends AnalysisEventListener<User> {
    // 批量插入阈值（避免内存溢出）
    private static final int BATCH_SIZE = 100;
    // 缓存列表
    private List<User> userList = new ArrayList<>(BATCH_SIZE);
    // UserService（构造器注入）
    private final UserService userService;

    // 构造器注入Service
    public UserExcelListener(UserService userService) {
        this.userService = userService;
    }

    // 处理每行数据
    @Override
    public void invoke(User user, AnalysisContext context) {
        // 1. 生成唯一昵称
        String nickname = userService.generateNickname(userService.generateBaseNickname(user));
        user.setNickname(nickname);

        // 2. 密码加密（默认wangran123）
        user.setPassword(MD5Util.encrypt("wangran123"));

        // 3. 商户用户自动审核
        if (user.getUserType() == 1) {
            user.setAuditStatus(1);
        }

        // 4. 加入缓存
        userList.add(user);

        // 5. 批量保存
        if (userList.size() >= BATCH_SIZE) {
            saveData();
            userList.clear();
        }
    }

    // 所有数据解析完后保存剩余数据
    @Override
    public void doAfterAllAnalysed(AnalysisContext context) {
        saveData();
        log.info("Excel导入用户完成，共处理{}条数据", userList.size());
    }

    // 批量保存到数据库
    private void saveData() {
        if (!userList.isEmpty()) {
            userService.saveBatch(userList);
            log.info("批量保存{}条用户数据成功", userList.size());
        }
    }
}
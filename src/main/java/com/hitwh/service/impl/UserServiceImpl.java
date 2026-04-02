package com.hitwh.service.impl;


import com.alibaba.excel.EasyExcel;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hitwh.entity.User;
import com.hitwh.exception.BusinessException;
import com.hitwh.listener.UserExcelListener;
import com.hitwh.mapper.UserMapper;
import com.hitwh.service.UserService;
import com.hitwh.util.JWTUtils;
import com.hitwh.util.MD5Util;
import com.hitwh.result.Result;
import lombok.extern.slf4j.Slf4j;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.concurrent.TimeUnit;


@Slf4j
@Service
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {

    private final static int MAX_RETRY = 5;
    // Redis key前缀，避免和其他业务冲突
    private static final String REDIS_NICKNAME_PREFIX = "nickname:lock:";


    // 注入UserMapper
    @Autowired
    private UserMapper userMapper;

    @Autowired
    private StringRedisTemplate stringRedisTemplate; // 注入Redis模板

    @Override
    public Result<String> register(User user) {

        // 1. 先判断手机号是否已注册
        User existUser = userMapper.selectUserByPhone(user.getPhone());
        if(existUser != null)
        {
            log.warn("【用户注册】业务校验失败 - 手机号{}已注册",user.getPhone());
            //return Result.fail("该手机号已注册");
            throw new BusinessException("该手机号已注册");
        }

        //密码不能为空
        if (user.getPassword() == null || user.getPassword().trim().isEmpty()) {
            log.warn("【用户注册】参数校验失败 - 密码为空");
            //return Result.fail("密码不能为空");
            throw new BusinessException("密码不能为空");
        }

        // 2. 密码MD5加密
        String encryptPassword = MD5Util.encrypt(user.getPassword());
        user.setPassword(encryptPassword);
        log.debug("【用户注册】密码加密完成 - 手机号：{}", user.getPhone());

        if (user.getUserType() == 0) {
            // 普通用户：自动生成唯一昵称
            String phoneSuffix = user.getPhone().substring(7); // 取手机号后四位
            String baseNickname = "用户_" + phoneSuffix;
            String nickname = generateNickname(baseNickname);

            user.setNickname(nickname);
            user.setAuditStatus(1); // 普通用户直接激活
            user.setMerchantCode(null); // 普通用户无商户编号
            log.info("【用户注册】普通用户昵称生成 - 手机号{}，昵称：{}", user.getPhone(), nickname);
        } else if (user.getUserType() == 1) {
            // 商户用户：注册时不生成昵称/商户编号，待审核后生成
            user.setNickname(null);
            user.setMerchantCode(null);
            user.setAuditStatus(0); // 待审核
            log.info("【用户注册】商户用户初始化 - 手机号{}，状态：待审核", user.getPhone());
        } else {
            log.warn("【用户注册】业务校验失败 - 手机号{}，非法用户类型：{}", user.getPhone(), user.getUserType());
            //return Result.fail("用户类型错误（0=普通，1=商户）");
            throw new BusinessException("用户类型错误（0=普通，1=商户）");
        }

        // 4. 插入数据库
        int insertCount = userMapper.insertUser(user);
        if (insertCount > 0) {
            log.info("【用户注册】插入数据库成功 - 手机号{}", user.getPhone());
            return Result.success("注册成功");
        } else {
            log.error("【用户注册】插入数据库失败 - 手机号{}", user.getPhone());
            //return Result.fail("注册失败，请重试");
            throw new BusinessException("注册失败，请重试");
        }

    }

    @Override
    public Result<String> login(User user) {

        String phone = user.getPhone();
        String merchantCode = user.getMerchantCode();
        String password = user.getPassword();
        User loginUser = null;

        if (password == null || password.trim().isEmpty()) {
            log.warn("【用户登录】参数校验失败 - 密码为空");
            //return Result.fail("密码不能为空");
            throw new BusinessException("密码不能为空");
        }


        if (phone != null && !phone.trim().isEmpty()) {
            // 方式1：手机号+密码（普通用户/商户用户通用）
            loginUser = userMapper.selectUserByPhone(phone);
        } else if (merchantCode != null && !merchantCode.trim().isEmpty()) {
            // 方式2：商户编号+密码（仅商户用户）
            loginUser = userMapper.selectUserByMerchantCode(merchantCode);
        } else {
            log.warn("【用户登录】参数校验失败 - 手机号/商户编号均为空");
            //return Result.fail("请传入手机号或商户编号");
            throw new BusinessException("请传入手机号或商户编号");
        }


        if (loginUser == null) {
            log.warn("【用户登录】用户不存在 - 登录标识：{}", phone != null ? phone : merchantCode);
            //return Result.fail("手机号/商户编号未注册");
            throw new BusinessException("手机号/商户编号未注册");
        }


        String encryptedPwd = MD5Util.encrypt(password);
        if (!encryptedPwd.equals(loginUser.getPassword())) {
            log.warn("【用户登录】密码错误 - 手机号：{}", loginUser.getPhone());
            //return Result.fail("密码错误");
            throw new BusinessException("密码错误");
        }

        if (loginUser.getAuditStatus() != 1) {
            log.warn("【用户登录】账号未审核或审核不通过 - 手机号：{}", loginUser.getPhone());
            //return Result.fail("账号未审核或审核不通过");
            throw new BusinessException("账号未审核或审核不通过");
        }

        loginUser.setPassword(null);
        String token = JWTUtils.generateToken(loginUser.getId(), loginUser.getUserType());
        log.info("【用户登录】登录成功 - 手机号：{}", loginUser.getPhone());
        return Result.success("登录成功", token);
    }



    //Redis 操作


     public String generateBaseNickname(User user) {
        if(user.getUserType() == 0){
            String phoneSuffix = user.getPhone().substring(7); // 取手机号后四位
            String baseNickname = "用户_" + phoneSuffix;
            return baseNickname;
        }else if(user.getUserType() == 1){
            String phoneSuffix = user.getPhone().substring(7); // 取手机号后四位
            String baseNickname = "商户_" + phoneSuffix;
            return baseNickname;
        }else{
            return null;
        }
    }



     public String generateNickname(String baseNickname) {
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


    @Override
    public void importUsersFromExcel(MultipartFile file) {
        try{
            EasyExcel.read(file.getInputStream(), User.class, new UserExcelListener(this))
                    .sheet() // 读取第一个sheet
                    .doRead();
        }catch (IOException e) {
            log.error("Excel导入失败", e);
            throw new RuntimeException("读取Excel文件失败：" + e.getMessage());
        }
    }


    @Override
    public User getMyInfo(Integer userId) {
        log.info("【用户Service】查询用户{}的个人信息", userId);
        // 1. 查询用户
        User user = this.getById(userId);
        if (user == null) {
            log.warn("【用户Service】用户{}不存在", userId);
            throw new RuntimeException("用户不存在");
        }
        // 2. 数据脱敏（核心逻辑：Service层处理）
        user.setPassword(null); // 密码置空
        if (user.getPhone() != null && user.getPhone().length() == 11) {
            user.setPhone(user.getPhone().replaceAll("(\\d{3})\\d{4}(\\d{4})", "$1****$2"));
        }
        log.info("【用户Service】查询用户{}个人信息成功", userId);
        return user;
    }


    @Override
    public void updateMyInfo(User user) {
        Integer userId = user.getId();
        log.info("【用户Service】用户{}开始修改个人信息", userId);

        // 1. 校验用户存在
        User dbUser = this.getById(userId);
        if (dbUser == null) {
            throw new RuntimeException("用户不存在");
        }

        // 2. 业务规则校验（核心逻辑：Service层处理）
        // 2.1 禁止修改用户类型
        user.setUserType(null);
        // 2.2 禁止修改状态
        user.setAuditStatus(null);
        // 2.3 密码加密（如果传了新密码）
        if (user.getPassword() != null && !user.getPassword().isEmpty()) {
            user.setPassword(MD5Util.encrypt(user.getPassword()));
            log.debug("【用户Service】用户{}密码已加密", userId);
        }

        // 3. 执行修改
        boolean updateSuccess = this.updateById(user);
        if (!updateSuccess) {
            log.error("【用户Service】用户{}修改个人信息失败", userId);
            throw new RuntimeException("修改失败，请重试");
        }
        log.info("【用户Service】用户{}修改个人信息成功", userId);
    }


    @Override//管理员添加用户
    public Result<String> adminAddUser(User user, Integer currentAdminId) {

        log.info("【管理员接口】管理员{}开始新增用户 - 手机号：{}，类型：{}", currentAdminId, user.getPhone(), user.getUserType());

        // 2.1 商户用户自动审核
        if (user.getUserType() == 1) {
            user.setAuditStatus(1);
            log.debug("【管理员接口】新增商户用户，自动设置为已审核状态");
        }

        // 2.2 密码加密（默认密码wangran123）
        String password = user.getPassword() == null ? "wangran123" : user.getPassword();
        user.setPassword(MD5Util.encrypt(password));
        log.debug("【管理员接口】用户密码已MD5加密");

        // 2.3 保存用户
        boolean saveSuccess = this.save(user);
        if (!saveSuccess) {
            log.error("【管理员接口】新增用户失败 - 手机号：{}", user.getPhone());
            return Result.fail("新增用户失败");
        }
        // 3. 返回结果
        log.info("【管理员接口】管理员{}新增用户成功 - 用户ID：{}", currentAdminId, user.getId());
        return Result.success("新增用户成功");
    }

    @Override
    public Result<String> adminUpdateUser(User user,Integer currentAdminId,Integer id){
        log.info("【管理员接口】管理员{}开始修改用户 - 用户ID：{}", currentAdminId, id);

        // 2.1 校验用户是否存在
        User dbUser = this.getById(id);
        if (dbUser == null) {
            log.warn("【管理员接口】修改用户失败 - 用户ID{}不存在", id);
            return Result.fail("用户不存在");
        }

        // 2.2
        if (user.getPassword() != null && !user.getPassword().isEmpty()) {
            user.setPassword(MD5Util.encrypt(user.getPassword()));
            log.debug("【管理员接口】用户{}密码已重新加密", id);
        }

        // 2.3 执行修改
        user.setId(id); // 确保ID正确
        boolean updateSuccess = this.updateById(user);
        if (!updateSuccess) {
            log.error("【管理员接口】修改用户{}失败", id);
            return Result.fail("修改用户失败");
        }

        // 3. 返回结果
        log.info("【管理员接口】管理员{}修改用户{}成功", currentAdminId, id);
        return Result.success("修改用户成功");
    }

    @Override
    public Result<String> adminDeleteUser(Integer id, Integer currentAdminId){
        log.info("【管理员接口】管理员{}开始删除用户 - 用户ID：{}", currentAdminId, id);

        // 2.1 校验用户是否存在
        User dbUser = this.getById(id);
        if (dbUser == null) {
            log.warn("【管理员接口】删除用户失败 - 用户ID{}不存在", id);
            return Result.fail("用户不存在");
        }

        boolean deleteSuccess = this.removeById(id);
        if (!deleteSuccess) {
            log.error("【管理员接口】删除用户{}失败", id);
            return Result.fail("删除用户失败");
        }
        log.info("【管理员接口】管理员{}删除用户{}成功", currentAdminId, id);
        return Result.success("删除用户成功");
    }

    public Result<String> importUsers(MultipartFile file, Integer currentAdminId){
        log.info("【管理员接口】管理员{}开始导入用户 - 文件名：{}，大小：{}KB",
                currentAdminId, file.getOriginalFilename(), file.getSize()/1024);

        // 2.1 校验文件
        if (file.isEmpty()) {
            log.warn("【管理员接口】导入用户失败 - 文件为空");
            return Result.fail("请上传非空的Excel文件");
        }
        if (!file.getOriginalFilename().endsWith(".xlsx") && !file.getOriginalFilename().endsWith(".xls")) {
            log.warn("【管理员接口】导入用户失败 - 文件格式错误：{}", file.getOriginalFilename());
            return Result.fail("仅支持Excel格式（.xlsx/.xls）");
        }

        // 2.2 执行导入
        try {
            this.importUsersFromExcel(file);
        } catch (Exception e) {
            log.error("【管理员接口】导入用户失败 - 文件名：{}", file.getOriginalFilename(), e);
            return Result.fail("导入失败：" + e.getMessage());
        }

        // 3. 返回结果
        log.info("【管理员接口】管理员{}导入用户成功 - 文件名：{}", currentAdminId, file.getOriginalFilename());
        return Result.success("批量导入用户成功");
    }
}


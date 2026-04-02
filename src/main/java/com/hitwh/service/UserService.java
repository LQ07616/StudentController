package com.hitwh.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.hitwh.entity.User;
import com.hitwh.result.Result;
import org.springframework.web.multipart.MultipartFile;

public interface UserService extends IService<User> {

    /**
     * 用户注册
     * @param user 前端传入的用户信息（手机号、密码、昵称、用户类型等）
     * @return 统一响应结果（成功/失败提示）
     */
    Result<String> register(User user);

    /**
     * 用户登录
     *
     * @param user 前端传入的用户信息（手机号、密码）
     * @return 统一响应结果（成功返回用户信息，失败返回提示）
     */
    Result<String> login(User  user);



    void importUsersFromExcel(MultipartFile file);

    // 生成唯一昵称（避免重复）
    String generateBaseNickname(User  user);

    String generateNickname(String baseNickname);

    User getMyInfo(Integer userId);
    // 修改个人信息
    void updateMyInfo(User user);

    Result<String> adminAddUser(User user,Integer currentAdminId);

    Result<String> adminUpdateUser(User user,Integer currentAdminId,Integer id);

    Result<String> adminDeleteUser(Integer id,Integer currentAdminId);

    Result<String> importUsers(MultipartFile file, Integer currentAdminId);

}

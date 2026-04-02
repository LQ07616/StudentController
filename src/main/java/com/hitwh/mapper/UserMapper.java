package com.hitwh.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hitwh.entity.User;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface UserMapper extends BaseMapper<User> {

    int insertUser(User user);

    User selectUserByPhone(String phone);

    User selectUserById(Integer merchantId);

    User selectUserByMerchantCode(String merchantCode);

    User selectUserByNickname(String nickname);

    int updateMerchantInfo(@Param("id") Integer id, @Param("nickname") String nickname, @Param("merchantCode") String merchantCode);

}

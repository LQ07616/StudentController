package com.hitwh.util;

import cn.hutool.crypto.digest.DigestUtil;

public class MD5Util {
    public static String encrypt(String password) {
        // hutool的DigestUtil.md5Hex()直接返回32位MD5加密串，不用处理异常
        return DigestUtil.md5Hex(password);
    }
}

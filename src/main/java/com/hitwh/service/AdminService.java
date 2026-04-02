package com.hitwh.service;

import com.hitwh.result.Result;

public interface AdminService {

    Result<String> adminLogin(String account, String password);
}

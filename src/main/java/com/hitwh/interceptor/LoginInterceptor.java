package com.hitwh.interceptor;

import com.hitwh.util.JWTUtils;
import com.hitwh.result.Result;
import com.hitwh.util.ThreadLocalUtil;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.servlet.HandlerInterceptor;
import tools.jackson.databind.ObjectMapper;


@Slf4j
public class LoginInterceptor implements HandlerInterceptor {
        @Override
        public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
              String token = request.getHeader("Authorization");
              log.info("【JWT拦截】校验请求 - 接口路径：{}，Token：{}", request.getRequestURI(), token);
              if (token == null || token.isEmpty()) {
                  log.warn("【拦截】用户未登录");
                  returnJson(response, Result.fail("请先登录"));
                  return false;
              }

            if (token.startsWith("Bearer ")) {
                token = token.substring(7); // 截取掉“Bearer ”（注意有个空格）
            }

            try{
                Claims claims = JWTUtils.parseToken(token);

                Integer userId = (Integer) claims.get("userId", Integer.class);
                Integer userType = (Integer) claims.get("userType", Integer.class);
                request.setAttribute("userId", claims.get("userId"));
                request.setAttribute("userType", claims.get("userType"));

                //同时存到 ThreadLocal
                ThreadLocalUtil.set("userId", userId);
                ThreadLocalUtil.set("userType", userType);

                log.info("【JWT拦截】用户已登录 - 用户ID：{}，用户类型：{}", userId, userType);
                return true;
            }catch(RuntimeException e){
                log.warn("【JWT拦截】失败 - 接口{}：{}", request.getRequestURI(), e.getMessage());
                returnJson(response, Result.fail(e.getMessage()));
                return false;
            }
        }

        private void returnJson(HttpServletResponse response, Result<?> result)throws Exception{
                response.setCharacterEncoding("UTF-8");
                response.setContentType("application/json; charset=utf-8");
            response.getWriter().write(new ObjectMapper().writeValueAsString(result));


        }

}

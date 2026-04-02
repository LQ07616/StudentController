package com.hitwh.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.Contact;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class Knife4jConfig {

    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("望冉购票平台")
                        .version("1.0")
                        .description("望冉购票平台项目API接口文档")
                        .contact(new Contact().name("凌烟").email("1066905327@qq.com")));
    }

    // 接口分组配置
    @Bean
    public GroupedOpenApi publicApi() {
        return GroupedOpenApi.builder()
                .group("public") // 分组名称
                .packagesToScan("com.hitwh.controller") // 扫描的包
                .build();
    }
}
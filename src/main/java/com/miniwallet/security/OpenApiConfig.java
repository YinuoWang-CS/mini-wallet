package com.miniwallet.security;  // 和 SecurityConfig 放在同一个文件夹

import io.swagger.v3.oas.annotations.OpenAPIDefinition;  // 下面 5 个 import 都来自刚加的 Swagger 库
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Configuration;

@Configuration  // 告诉 Spring：这是一个配置类，启动时读取它
@OpenAPIDefinition(
        info = @Info(title = "Mini Wallet API", version = "1.0"),  // 页面顶部显示的标题和版本
        security = @SecurityRequirement(name = "bearerAuth"))      // 所有接口默认都要用下面定义的 bearerAuth
@SecurityScheme(
        name = "bearerAuth",                 // 给这种认证方式起个名字，和上面那行对应
        type = SecuritySchemeType.HTTP,      // 通过 HTTP 请求头传
        scheme = "bearer",                   // 格式是 "Authorization: Bearer xxx"
        bearerFormat = "JWT")                // token 的类型是 JWT
public class OpenApiConfig {  // 类里面不用写任何代码，上面的注解就是全部配置
}
package com.miniwallet;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication  // 告诉 Spring：从这个包开始，自动扫描并装配所有组件
public class MiniWalletApplication {
    public static void main(String[] args) {  // 程序入口：启动整个 Web 服务
        SpringApplication.run(MiniWalletApplication.class, args);
    }
}

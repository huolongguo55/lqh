package com.campusmedical;

import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;
import org.springframework.boot.SpringApplication;

/**
 * 项目后端启动入口。
 * 这里关闭 Spring 默认的用户服务装配，避免和项目自定义的 JWT 鉴权链冲突。
 */
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class CampusMedicalApplication {

    /**
     * 启动 Spring Boot 应用并装载整个后端模块。
     */
    public static void main(String[] args) {
        SpringApplication.run(CampusMedicalApplication.class, args);
    }
}

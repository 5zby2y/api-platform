package com.zby.api.user;

import org.apache.dubbo.config.spring.context.annotation.EnableDubbo;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@EnableDubbo
@MapperScan("com.zby.api.user.mapper")
@SpringBootApplication
public class ApiUserApplication {

    public static void main(String[] args) {

        SpringApplication.run(
                ApiUserApplication.class,
                args
        );
    }
}
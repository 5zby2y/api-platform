package com.zby.api.interfaceinfo;

import org.apache.dubbo.config.spring.context.annotation.EnableDubbo;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@EnableDubbo
@MapperScan("com.zby.api.interfaceinfo.mapper")
@SpringBootApplication
public class ApiInterfaceApplication {

    public static void main(String[] args) {

        SpringApplication.run(
                ApiInterfaceApplication.class,
                args
        );
    }
}
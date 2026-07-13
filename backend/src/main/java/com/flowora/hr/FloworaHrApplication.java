package com.flowora.hr;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.flowora.hr.mapper")
public class FloworaHrApplication {

    public static void main(String[] args) {
        SpringApplication.run(FloworaHrApplication.class, args);
    }
}

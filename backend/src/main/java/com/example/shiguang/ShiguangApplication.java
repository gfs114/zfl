package com.example.shiguang;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 拾光约拍平台启动类。
 * 通过 @MapperScan 统一扫描 mapper 包下的 MyBatis-Plus Mapper 接口。
 */
@SpringBootApplication
@MapperScan("com.example.shiguang.mapper")
public class ShiguangApplication {

    public static void main(String[] args) {
        SpringApplication.run(ShiguangApplication.class, args);
    }

}
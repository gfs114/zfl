package com.example.shiguang.config;

import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.OptimisticLockerInnerInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * MyBatis-Plus 插件配置（对齐第 11 讲讲义）。
 * 注册乐观锁插件（防撞单的 @Version 生效）与分页插件；分页插件按官方建议放在最后。
 */
@Configuration
public class MyBatisPlusConfig {

    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        // 乐观锁：配合 booking_slots / shoot_orders 的 @Version，防止并发抢占与状态并发篡改
        interceptor.addInnerInterceptor(new OptimisticLockerInnerInterceptor());
        // 分页插件：自动追加 LIMIT 并执行 COUNT；setOverflow 页码超范围回第一页，setMaxLimit 防恶意大页
        PaginationInnerInterceptor pagination = new PaginationInnerInterceptor(DbType.MYSQL);
        pagination.setOverflow(true);
        pagination.setMaxLimit(100L);
        interceptor.addInnerInterceptor(pagination);
        return interceptor;
    }
}
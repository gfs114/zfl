package com.example.shiguang.vo;

import lombok.Data;

import java.time.LocalDateTime;

/** 评价展示（含客户昵称）。 */
@Data
public class ReviewVO {

    private Long id;

    private Long orderId;

    private Integer rating;

    private String tags;

    private String content;

    private String clientNickname;

    private LocalDateTime createdAt;
}
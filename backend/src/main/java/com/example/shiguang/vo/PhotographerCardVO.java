package com.example.shiguang.vo;

import lombok.Data;

import java.math.BigDecimal;

/** 摄影师卡片（发现大厅列表项）。 */
@Data
public class PhotographerCardVO {

    private Long id;

    private Long userId;

    private String nickname;

    private String avatarUrl;

    private String city;

    private String styleTags;

    private String coverUrl;

    private BigDecimal avgRating;

    private Integer completedOrders;

    private Integer creditScore;

    /** 前端契约：在售套餐最低价（"¥xx 起"），由服务层组装 */
    private BigDecimal minPrice;
}
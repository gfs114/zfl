package com.example.shiguang.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/** 摄影师主页详情（含作品集、上架套餐、近期评价）。 */
@Data
public class PhotographerDetailVO {

    private Long id;

    private Long userId;

    private String nickname;

    private String avatarUrl;

    private String city;

    private String styleTags;

    private String bio;

    private String equipmentDesc;

    private String coverUrl;

    /** 代表作图片 URL 数组 */
    private List<String> portfolioUrls;

    private BigDecimal avgRating;

    private Integer completedOrders;

    private Integer creditScore;

    private Integer auditStatus;

    /** 已上架套餐列表 */
    private List<PackageCardVO> packages;

    /** 近期客户评价 */
    private List<ReviewVO> recentReviews;
}
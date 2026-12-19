package com.example.shiguang.vo;

import lombok.Data;

import java.math.BigDecimal;

/** 套餐卡片/详情（含摄影师昵称与城市，便于列表与下单展示）。 */
@Data
public class PackageCardVO {

    private Long id;

    private Long photographerId;

    private String photographerNickname;

    private String city;

    private String title;

    private String styleTag;

    private BigDecimal price;

    private BigDecimal durationHours;

    private Integer rawPhotoCount;

    private Integer retouchCount;

    private BigDecimal extraPhotoPrice;

    private Integer maxRevisionTimes;

    /** 前端契约别名：加修单价与 extraPhotoPrice 同值，序列化时同步输出 */
    public BigDecimal getExtraPrice() {
        return extraPhotoPrice;
    }

    private String description;

    private String coverUrl;

    private Integer auditStatus;
}
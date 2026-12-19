package com.example.shiguang.service;

import com.example.shiguang.dto.ReviewDTO;
import com.example.shiguang.vo.ReviewVO;

/** 订单评价服务。 */
public interface ReviewService {

    /** T7 事务：验收后发表评价并重算摄影师均分 */
    ReviewVO createReview(Long orderId, ReviewDTO dto);

    /** 该订单是否已评价（前端详情页 reviewed 标记） */
    boolean existsByOrder(Long orderId);
}
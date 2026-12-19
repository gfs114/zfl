package com.example.shiguang.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.shiguang.common.OrderStatus;
import com.example.shiguang.dto.ReviewDTO;
import com.example.shiguang.entity.OrderReview;
import com.example.shiguang.entity.PhotographerProfile;
import com.example.shiguang.entity.ShootOrder;
import com.example.shiguang.entity.SysUser;
import com.example.shiguang.exception.BusinessException;
import com.example.shiguang.mapper.OrderReviewMapper;
import com.example.shiguang.mapper.PhotographerProfileMapper;
import com.example.shiguang.service.OrderSupport;
import com.example.shiguang.service.ReviewService;
import com.example.shiguang.vo.ReviewVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/** 评价服务实现：一单限评一次，验收后发表并重算摄影师均分。 */
@Service
@RequiredArgsConstructor
public class ReviewServiceImpl implements ReviewService {

    private final OrderReviewMapper reviewMapper;
    private final PhotographerProfileMapper profileMapper;
    private final OrderSupport support;

    @Override
    @Transactional
    public ReviewVO createReview(Long orderId, ReviewDTO dto) {
        ShootOrder order = support.getOrder(orderId);
        support.requireClient(order);
        if (!OrderStatus.COMPLETED.equals(order.getOrderStatus())) {
            throw new BusinessException("订单验收完成后才能评价");
        }
        // 一单限评一次
        Long count = reviewMapper.selectCount(new LambdaQueryWrapper<OrderReview>().eq(OrderReview::getOrderId, orderId));
        if (count != null && count > 0) {
            throw new BusinessException(409, "该订单已评价过");
        }
        SysUser client = support.currentUser();
        OrderReview review = new OrderReview();
        review.setOrderId(orderId);
        review.setClientId(client.getId());
        review.setPhotographerId(order.getPhotographerId());
        review.setRating(dto.getRating());
        review.setTags(dto.getTags());
        review.setContent(dto.getContent());
        reviewMapper.insert(review);

        // 聚合重算该摄影师最新均分并写回档案
        List<OrderReview> reviews = reviewMapper.selectList(new LambdaQueryWrapper<OrderReview>()
                .eq(OrderReview::getPhotographerId, order.getPhotographerId()));
        double avg = reviews.stream().mapToInt(OrderReview::getRating).average().orElse(5.0);
        PhotographerProfile profile = profileMapper.selectById(order.getPhotographerId());
        if (profile != null) {
            profile.setAvgRating(BigDecimal.valueOf(avg).setScale(2, RoundingMode.HALF_UP));
            profileMapper.updateById(profile);
        }

        ReviewVO vo = new ReviewVO();
        vo.setId(review.getId());
        vo.setOrderId(orderId);
        vo.setRating(review.getRating());
        vo.setTags(review.getTags());
        vo.setContent(review.getContent());
        vo.setClientNickname(client.getNickname());
        vo.setCreatedAt(review.getCreatedAt());
        return vo;
    }

    /** 一单限评一次：按订单号查评价记录数 */
    @Override
    public boolean existsByOrder(Long orderId) {
        Long count = reviewMapper.selectCount(
                new LambdaQueryWrapper<OrderReview>().eq(OrderReview::getOrderId, orderId));
        return count != null && count > 0;
    }
}
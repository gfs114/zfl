package com.example.shiguang.controller;

import com.example.shiguang.common.JsonResult;
import com.example.shiguang.dto.ReviewDTO;
import com.example.shiguang.service.ReviewService;
import com.example.shiguang.vo.ReviewVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 订单评价：验收后发表星级与标签评价。 */
@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class ReviewController {

    private final ReviewService reviewService;

    @PostMapping("/{id}/review")
    @PreAuthorize("hasRole('USER')")
    public JsonResult<ReviewVO> create(@PathVariable Long id, @Valid @RequestBody ReviewDTO dto) {
        return JsonResult.success("评价成功", reviewService.createReview(id, dto));
    }
}
package com.example.shiguang.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.shiguang.common.Jsons;
import com.example.shiguang.common.PageResult;
import com.example.shiguang.dto.ProfileDTO;
import com.example.shiguang.entity.OrderReview;
import com.example.shiguang.entity.PhotoPackage;
import com.example.shiguang.entity.PhotographerProfile;
import com.example.shiguang.entity.SysUser;
import com.example.shiguang.exception.BusinessException;
import com.example.shiguang.exception.ResourceNotFoundException;
import com.example.shiguang.mapper.OrderReviewMapper;
import com.example.shiguang.mapper.PhotoPackageMapper;
import com.example.shiguang.mapper.PhotographerProfileMapper;
import com.example.shiguang.mapper.SysUserMapper;
import com.example.shiguang.security.SecurityUtil;
import com.example.shiguang.service.PhotographerService;
import com.example.shiguang.vo.PackageCardVO;
import com.example.shiguang.vo.PhotographerCardVO;
import com.example.shiguang.vo.PhotographerDetailVO;
import com.example.shiguang.vo.ReviewVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** 摄影师服务实现：公开发现查询与摄影师档案维护。 */
@Service
@RequiredArgsConstructor
public class PhotographerServiceImpl implements PhotographerService {

    private final PhotographerProfileMapper profileMapper;
    private final SysUserMapper sysUserMapper;
    private final PhotoPackageMapper packageMapper;
    private final OrderReviewMapper reviewMapper;

    @Override
    public PageResult<PhotographerCardVO> pagePublic(String city, String styleTag, String keyword,
                                                     String sortBy, long pageNum, long pageSize) {
        Page<PhotographerProfile> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<PhotographerProfile> wrapper = new LambdaQueryWrapper<PhotographerProfile>()
                // 仅展示审核通过的摄影师
                .eq(PhotographerProfile::getAuditStatus, 1)
                .eq(city != null && !city.isBlank(), PhotographerProfile::getCity, city)
                .like(styleTag != null && !styleTag.isBlank(), PhotographerProfile::getStyleTags, styleTag);
        // 排序字段白名单映射，避免 SQL 注入
        switch (sortBy == null ? "rating" : sortBy) {
            case "orders" -> wrapper.orderByDesc(PhotographerProfile::getCompletedOrders);
            case "newest" -> wrapper.orderByDesc(PhotographerProfile::getCreatedAt);
            default -> wrapper.orderByDesc(PhotographerProfile::getAvgRating);
        }
        Page<PhotographerProfile> result = profileMapper.selectPage(page, wrapper);

        // 批量取用户昵称/头像，避免 N+1
        Map<Long, SysUser> userMap = loadUsers(result.getRecords().stream().map(PhotographerProfile::getUserId).toList());
        List<PhotographerCardVO> list = result.getRecords().stream()
                .filter(p -> matchKeyword(p, userMap, keyword))
                .map(p -> toCard(p, userMap.get(p.getUserId())))
                .toList();
        return buildPageResult(result, list);
    }

    private PageResult<PhotographerCardVO> buildPageResult(Page<PhotographerProfile> page, List<PhotographerCardVO> list) {
        PageResult<PhotographerCardVO> r = new PageResult<>();
        r.setList(list);
        r.setTotal(page.getTotal());
        r.setPageNum(page.getCurrent());
        r.setPageSize(page.getSize());
        r.setPages(page.getPages());
        return r;
    }

    @Override
    public PhotographerDetailVO getPublicDetail(Long id) {
        PhotographerProfile profile = profileMapper.selectById(id);
        if (profile == null || profile.getAuditStatus() == null || profile.getAuditStatus() != 1) {
            throw new ResourceNotFoundException("摄影师不存在或未通过审核");
        }
        SysUser user = sysUserMapper.selectById(profile.getUserId());

        PhotographerDetailVO vo = toDetail(profile, user);
        // 已上架套餐
        List<PhotoPackage> packages = packageMapper.selectList(new LambdaQueryWrapper<PhotoPackage>()
                .eq(PhotoPackage::getPhotographerId, id)
                .eq(PhotoPackage::getAuditStatus, 1)
                .orderByAsc(PhotoPackage::getPrice));
        vo.setPackages(packages.stream().map(p -> toPackageCard(p, profile, user)).toList());
        // 近期评价（最多 5 条）
        List<OrderReview> reviews = reviewMapper.selectList(new LambdaQueryWrapper<OrderReview>()
                .eq(OrderReview::getPhotographerId, id)
                .orderByDesc(OrderReview::getCreatedAt)
                .last("LIMIT 5"));
        vo.setRecentReviews(reviews.stream().map(this::toReview).toList());
        return vo;
    }

    @Override
    public void saveProfile(ProfileDTO dto) {
        PhotographerProfile profile = currentProfile();
        // 关键资料变更后重新进入待审核，等待管理员复核
        profile.setCity(dto.getCity());
        profile.setStyleTags(dto.getStyleTags());
        profile.setBio(dto.getBio());
        profile.setEquipmentDesc(dto.getEquipmentDesc());
        profile.setCoverUrl(dto.getCoverUrl());
        profile.setPortfolioUrls(Jsons.toJson(dto.getPortfolioUrls()));
        profile.setAuditStatus(0);
        profile.setAuditRemark(null);
        profileMapper.updateById(profile);
    }

    @Override
    public PhotographerDetailVO getMyProfile() {
        PhotographerProfile profile = currentProfile();
        SysUser user = sysUserMapper.selectById(profile.getUserId());
        PhotographerDetailVO vo = toDetail(profile, user);
        List<PhotoPackage> packages = packageMapper.selectList(new LambdaQueryWrapper<PhotoPackage>()
                .eq(PhotoPackage::getPhotographerId, profile.getId())
                .orderByDesc(PhotoPackage::getCreatedAt));
        vo.setPackages(packages.stream().map(p -> toPackageCard(p, profile, user)).toList());
        return vo;
    }

    /** 当前登录摄影师档案，缺失或越权时抛出异常 */
    private PhotographerProfile currentProfile() {
        String username = SecurityUtil.getCurrentUsername();
        if (username == null) {
            throw new BusinessException(401, "未登录或登录已过期");
        }
        SysUser user = sysUserMapper.selectOne(new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, username));
        if (user == null) {
            throw new ResourceNotFoundException("用户不存在");
        }
        PhotographerProfile profile = profileMapper.selectOne(
                new LambdaQueryWrapper<PhotographerProfile>().eq(PhotographerProfile::getUserId, user.getId()));
        if (profile == null) {
            throw new BusinessException(403, "当前账号不是摄影师");
        }
        return profile;
    }

    private Map<Long, SysUser> loadUsers(List<Long> userIds) {
        if (userIds.isEmpty()) {
            return Map.of();
        }
        return sysUserMapper.selectBatchIds(userIds).stream()
                .collect(Collectors.toMap(SysUser::getId, Function.identity()));
    }

    private boolean matchKeyword(PhotographerProfile p, Map<Long, SysUser> userMap, String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return true;
        }
        SysUser u = userMap.get(p.getUserId());
        String nickname = u == null ? "" : u.getNickname();
        return nickname.contains(keyword)
                || (p.getStyleTags() != null && p.getStyleTags().contains(keyword))
                || (p.getCity() != null && p.getCity().contains(keyword));
    }

    private PhotographerCardVO toCard(PhotographerProfile p, SysUser user) {
        PhotographerCardVO vo = new PhotographerCardVO();
        vo.setId(p.getId());
        vo.setUserId(p.getUserId());
        vo.setCity(p.getCity());
        vo.setStyleTags(p.getStyleTags());
        vo.setCoverUrl(p.getCoverUrl());
        vo.setAvgRating(p.getAvgRating());
        vo.setCompletedOrders(p.getCompletedOrders());
        vo.setCreditScore(p.getCreditScore());
        // 前端契约：在售套餐最低价（"¥xx 起"）
        PhotoPackage cheapest = packageMapper.selectOne(new LambdaQueryWrapper<PhotoPackage>()
                .eq(PhotoPackage::getPhotographerId, p.getId())
                .eq(PhotoPackage::getAuditStatus, 1)
                .orderByAsc(PhotoPackage::getPrice)
                .last("LIMIT 1"));
        vo.setMinPrice(cheapest == null ? null : cheapest.getPrice());
        if (user != null) {
            vo.setNickname(user.getNickname());
            vo.setAvatarUrl(user.getAvatarUrl());
        }
        return vo;
    }

    private PhotographerDetailVO toDetail(PhotographerProfile p, SysUser user) {
        PhotographerDetailVO vo = new PhotographerDetailVO();
        vo.setId(p.getId());
        vo.setUserId(p.getUserId());
        vo.setCity(p.getCity());
        vo.setStyleTags(p.getStyleTags());
        vo.setBio(p.getBio());
        vo.setEquipmentDesc(p.getEquipmentDesc());
        vo.setCoverUrl(p.getCoverUrl());
        vo.setPortfolioUrls(Jsons.toStringList(p.getPortfolioUrls()));
        vo.setAvgRating(p.getAvgRating());
        vo.setCompletedOrders(p.getCompletedOrders());
        vo.setCreditScore(p.getCreditScore());
        vo.setAuditStatus(p.getAuditStatus());
        if (user != null) {
            vo.setNickname(user.getNickname());
            vo.setAvatarUrl(user.getAvatarUrl());
        }
        return vo;
    }

    private PackageCardVO toPackageCard(PhotoPackage pkg, PhotographerProfile profile, SysUser user) {
        PackageCardVO vo = new PackageCardVO();
        vo.setId(pkg.getId());
        vo.setPhotographerId(pkg.getPhotographerId());
        vo.setCity(profile.getCity());
        vo.setTitle(pkg.getTitle());
        vo.setStyleTag(pkg.getStyleTag());
        vo.setPrice(pkg.getPrice());
        vo.setDurationHours(pkg.getDurationHours());
        vo.setRawPhotoCount(pkg.getRawPhotoCount());
        vo.setRetouchCount(pkg.getRetouchCount());
        vo.setExtraPhotoPrice(pkg.getExtraPhotoPrice());
        vo.setMaxRevisionTimes(pkg.getMaxRevisionTimes());
        vo.setDescription(pkg.getDescription());
        vo.setCoverUrl(pkg.getCoverUrl());
        vo.setAuditStatus(pkg.getAuditStatus());
        if (user != null) {
            vo.setPhotographerNickname(user.getNickname());
        }
        return vo;
    }

    private ReviewVO toReview(OrderReview review) {
        ReviewVO vo = new ReviewVO();
        vo.setId(review.getId());
        vo.setOrderId(review.getOrderId());
        vo.setRating(review.getRating());
        vo.setTags(review.getTags());
        vo.setContent(review.getContent());
        vo.setCreatedAt(review.getCreatedAt());
        SysUser client = sysUserMapper.selectById(review.getClientId());
        vo.setClientNickname(client == null ? "" : client.getNickname());
        return vo;
    }
}
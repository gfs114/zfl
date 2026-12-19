package com.example.shiguang.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.shiguang.common.PageResult;
import com.example.shiguang.dto.PackageDTO;
import com.example.shiguang.entity.PhotoPackage;
import com.example.shiguang.entity.PhotographerProfile;
import com.example.shiguang.entity.SysUser;
import com.example.shiguang.exception.BusinessException;
import com.example.shiguang.exception.ResourceNotFoundException;
import com.example.shiguang.mapper.PhotoPackageMapper;
import com.example.shiguang.mapper.PhotographerProfileMapper;
import com.example.shiguang.mapper.SysUserMapper;
import com.example.shiguang.security.SecurityUtil;
import com.example.shiguang.service.PackageService;
import com.example.shiguang.vo.PackageCardVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** 套餐服务实现：公开筛选浏览 + 摄影师套餐增改与上下架。 */
@Service
@RequiredArgsConstructor
public class PackageServiceImpl implements PackageService {

    private final PhotoPackageMapper packageMapper;
    private final PhotographerProfileMapper profileMapper;
    private final SysUserMapper sysUserMapper;

    @Override
    public PageResult<PackageCardVO> pagePublic(String city, String styleTag, BigDecimal minPrice, BigDecimal maxPrice,
                                                String keyword, String sortBy, long pageNum, long pageSize) {
        Page<PhotoPackage> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<PhotoPackage> wrapper = new LambdaQueryWrapper<PhotoPackage>()
                .eq(PhotoPackage::getAuditStatus, 1)
                .eq(styleTag != null && !styleTag.isBlank(), PhotoPackage::getStyleTag, styleTag)
                .ge(minPrice != null, PhotoPackage::getPrice, minPrice)
                .le(maxPrice != null, PhotoPackage::getPrice, maxPrice)
                .like(keyword != null && !keyword.isBlank(), PhotoPackage::getTitle, keyword);

        // 城市在摄影师档案表：先按城市过滤出摄影师 id 集合，再限定套餐
        if (city != null && !city.isBlank()) {
            List<Long> photographerIds = profileMapper.selectList(new LambdaQueryWrapper<PhotographerProfile>()
                            .eq(PhotographerProfile::getCity, city).eq(PhotographerProfile::getAuditStatus, 1))
                    .stream().map(PhotographerProfile::getId).toList();
            if (photographerIds.isEmpty()) {
                return emptyPage(page);
            }
            wrapper.in(PhotoPackage::getPhotographerId, photographerIds);
        }
        // 排序白名单映射
        switch (sortBy == null ? "newest" : sortBy) {
            case "priceAsc" -> wrapper.orderByAsc(PhotoPackage::getPrice);
            case "priceDesc" -> wrapper.orderByDesc(PhotoPackage::getPrice);
            default -> wrapper.orderByDesc(PhotoPackage::getCreatedAt);
        }
        Page<PhotoPackage> result = packageMapper.selectPage(page, wrapper);
        return PageResult.of(result, this::toCard);
    }

    @Override
    public PackageCardVO getPublicDetail(Long id) {
        PhotoPackage pkg = packageMapper.selectById(id);
        if (pkg == null || pkg.getAuditStatus() == null || pkg.getAuditStatus() != 1) {
            throw new ResourceNotFoundException("套餐不存在或未上架");
        }
        return toCard(pkg);
    }

    @Override
    public PageResult<PhotoPackage> pageMy(Integer auditStatus, long pageNum, long pageSize) {
        PhotographerProfile profile = currentProfile();
        Page<PhotoPackage> page = new Page<>(pageNum, pageSize);
        Page<PhotoPackage> result = packageMapper.selectPage(page, new LambdaQueryWrapper<PhotoPackage>()
                .eq(PhotoPackage::getPhotographerId, profile.getId())
                .eq(auditStatus != null, PhotoPackage::getAuditStatus, auditStatus)
                .orderByDesc(PhotoPackage::getCreatedAt));
        return PageResult.of(result);
    }

    @Override
    public PhotoPackage createMy(PackageDTO dto) {
        PhotographerProfile profile = currentProfile();
        // 仅审核通过的摄影师可发布套餐
        if (profile.getAuditStatus() == null || profile.getAuditStatus() != 1) {
            throw new BusinessException("摄影师资质未通过审核，暂不能发布套餐");
        }
        PhotoPackage pkg = new PhotoPackage();
        pkg.setPhotographerId(profile.getId());
        applyDto(pkg, dto);
        pkg.setAuditStatus(0);
        packageMapper.insert(pkg);
        return pkg;
    }

    @Override
    public PhotoPackage updateMy(Long id, PackageDTO dto) {
        PhotoPackage pkg = ownedPackage(id);
        applyDto(pkg, dto);
        // 修改后重新进入待审核
        pkg.setAuditStatus(0);
        packageMapper.updateById(pkg);
        return pkg;
    }

    @Override
    public void changeStatus(Long id, String action) {
        PhotoPackage pkg = ownedPackage(id);
        switch (action) {
            case "OFF_SHELF" -> pkg.setAuditStatus(3);
            case "SUBMIT_AUDIT" -> pkg.setAuditStatus(0);
            default -> throw new BusinessException("不支持的操作类型");
        }
        packageMapper.updateById(pkg);
    }

    /** 前端契约：在售(1)↔下架(3)一键切换，待审/驳回状态不可直接上架 */
    @Override
    public void toggleMy(Long id) {
        PhotoPackage pkg = ownedPackage(id);
        if (pkg.getAuditStatus() != null && pkg.getAuditStatus() == 1) {
            pkg.setAuditStatus(3);
        } else if (pkg.getAuditStatus() != null && pkg.getAuditStatus() == 3) {
            pkg.setAuditStatus(1);
        } else {
            throw new BusinessException("套餐审核通过后才能上架");
        }
        packageMapper.updateById(pkg);
    }

    /** 校验套餐归属当前摄影师 */
    private PhotoPackage ownedPackage(Long id) {
        PhotographerProfile profile = currentProfile();
        PhotoPackage pkg = packageMapper.selectById(id);
        if (pkg == null) {
            throw new ResourceNotFoundException("套餐不存在");
        }
        if (!pkg.getPhotographerId().equals(profile.getId())) {
            throw new BusinessException(403, "无权操作他人的套餐");
        }
        return pkg;
    }

    private PhotographerProfile currentProfile() {
        String username = SecurityUtil.getCurrentUsername();
        if (username == null) {
            throw new BusinessException(401, "未登录或登录已过期");
        }
        SysUser user = sysUserMapper.selectOne(new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, username));
        PhotographerProfile profile = user == null ? null : profileMapper.selectOne(
                new LambdaQueryWrapper<PhotographerProfile>().eq(PhotographerProfile::getUserId, user.getId()));
        if (profile == null) {
            throw new BusinessException(403, "当前账号不是摄影师");
        }
        return profile;
    }

    private void applyDto(PhotoPackage pkg, PackageDTO dto) {
        pkg.setTitle(dto.getTitle());
        pkg.setStyleTag(dto.getStyleTag());
        pkg.setPrice(dto.getPrice());
        pkg.setDurationHours(dto.getDurationHours());
        // 前端不提交保底底片数，缺省 30 张；加修单价按前端字段 extraPrice 写入
        pkg.setRawPhotoCount(dto.getRawPhotoCount() != null ? dto.getRawPhotoCount() : 30);
        pkg.setRetouchCount(dto.getRetouchCount());
        pkg.setExtraPhotoPrice(dto.getExtraPrice());
        pkg.setMaxRevisionTimes(dto.getMaxRevisionTimes());
        pkg.setDescription(dto.getDescription());
        pkg.setCoverUrl(dto.getCoverUrl());
    }

    private PackageCardVO toCard(PhotoPackage pkg) {
        PackageCardVO vo = new PackageCardVO();
        vo.setId(pkg.getId());
        vo.setPhotographerId(pkg.getPhotographerId());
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
        // 关联摄影师档案与用户昵称
        PhotographerProfile profile = profileMapper.selectById(pkg.getPhotographerId());
        if (profile != null) {
            vo.setCity(profile.getCity());
            SysUser user = sysUserMapper.selectById(profile.getUserId());
            if (user != null) {
                vo.setPhotographerNickname(user.getNickname());
            }
        }
        return vo;
    }

    private PageResult<PackageCardVO> emptyPage(Page<PhotoPackage> page) {
        PageResult<PackageCardVO> r = new PageResult<>();
        r.setList(List.of());
        r.setTotal(0L);
        r.setPageNum(page.getCurrent());
        r.setPageSize(page.getSize());
        r.setPages(0L);
        return r;
    }
}
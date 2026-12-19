package com.example.shiguang.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.shiguang.common.OrderStatus;
import com.example.shiguang.dto.PhotoSelectDTO;
import com.example.shiguang.dto.RevisionDTO;
import com.example.shiguang.entity.FileInfo;
import com.example.shiguang.entity.OrderPhoto;
import com.example.shiguang.entity.PhotographerProfile;
import com.example.shiguang.entity.ShootOrder;
import com.example.shiguang.entity.SysUser;
import com.example.shiguang.exception.BusinessException;
import com.example.shiguang.exception.ResourceNotFoundException;
import com.example.shiguang.mapper.FileInfoMapper;
import com.example.shiguang.mapper.OrderPhotoMapper;
import com.example.shiguang.mapper.PhotographerProfileMapper;
import com.example.shiguang.mapper.ShootOrderMapper;
import com.example.shiguang.security.SecurityUtil;
import com.example.shiguang.service.FileService;
import com.example.shiguang.service.OrderService;
import com.example.shiguang.service.OrderSupport;
import com.example.shiguang.service.PhotoDeliveryService;
import com.example.shiguang.service.WatermarkService;
import com.example.shiguang.vo.OrderDetailVO;
import com.example.shiguang.vo.PhotoVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/** 照片交付服务实现：双轨文件隔离 + 自动水印 + 选片加费 + 限次返修 + 鉴权下载。 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PhotoDeliveryServiceImpl implements PhotoDeliveryService {

    private final OrderPhotoMapper photoMapper;
    private final FileInfoMapper fileInfoMapper;
    private final ShootOrderMapper orderMapper;
    private final PhotographerProfileMapper profileMapper;
    private final OrderSupport support;
    private final FileService fileService;
    private final WatermarkService watermarkService;
    private final OrderService orderService;

    @Override
    @Transactional
    public PhotoVO uploadRaw(Long orderId, MultipartFile file) {
        ShootOrder order = support.getOrder(orderId);
        support.requirePhotographer(order);
        if (!OrderStatus.SHOT_DONE.equals(order.getOrderStatus())) {
            throw new BusinessException("仅拍摄完成后可上传底片");
        }
        SysUser operator = support.currentUser();
        FileInfo original = fileService.saveOriginal(file, "RAW_ORIGINAL", operator.getId());
        String previewUrl = null;
        try {
            // 基于私有原图生成防白嫖水印预览图
            previewUrl = watermarkService.generateWatermarkedPreview(new File(original.getFilePath()), order.getOrderNo());
            OrderPhoto photo = new OrderPhoto();
            photo.setOrderId(orderId);
            photo.setPhotoType("RAW");
            photo.setOriginalFileId(original.getId());
            photo.setPreviewUrl(previewUrl);
            photo.setIsSelected(0);
            photo.setRevisionRound(1);
            photo.setSortOrder(nextSortOrder(orderId));
            photoMapper.insert(photo);
            return toVO(photo);
        } catch (RuntimeException e) {
            // 入库失败时清理已落盘的文件，避免磁盘残留
            cleanupQuietly(original.getFilePath(), previewUrl);
            throw e;
        }
    }

    @Override
    @Transactional
    public OrderDetailVO submitRaw(Long orderId) {
        ShootOrder order = support.getOrder(orderId);
        support.requirePhotographer(order);
        if (!OrderStatus.SHOT_DONE.equals(order.getOrderStatus())) {
            throw new BusinessException("当前订单状态不支持提交选片");
        }
        Long rawCount = photoMapper.selectCount(new LambdaQueryWrapper<OrderPhoto>()
                .eq(OrderPhoto::getOrderId, orderId).eq(OrderPhoto::getPhotoType, "RAW"));
        if (rawCount == null || rawCount == 0) {
            throw new BusinessException("请至少上传 1 张底片后再提交选片");
        }
        support.transition(order, OrderStatus.SELECTING, "摄影师提交底片，待客户选片");
        return orderService.getDetail(orderId);
    }

    @Override
    @Transactional
    public OrderDetailVO selectPhotos(Long orderId, PhotoSelectDTO dto) {
        ShootOrder order = support.getOrder(orderId);
        support.requireClient(order);
        if (!OrderStatus.SELECTING.equals(order.getOrderStatus())) {
            throw new BusinessException("当前订单状态不支持选片");
        }
        // 校验所选照片全部属于本订单的底片
        List<Long> photoIds = dto.getItems().stream().map(PhotoSelectDTO.SelectItem::getPhotoId).toList();
        List<OrderPhoto> raws = photoMapper.selectBatchIds(photoIds);
        if (raws.size() != photoIds.size()
                || raws.stream().anyMatch(p -> !orderId.equals(p.getOrderId()) || !"RAW".equals(p.getPhotoType()))) {
            throw new BusinessException("所选照片不属于本订单底片，请刷新后重选");
        }

        // 服务端按订单快照重算加片费，禁止轻信前端金额
        int selected = photoIds.size();
        int included = order.getIncludedRetouchCount() == null ? 0 : order.getIncludedRetouchCount();
        int extra = Math.max(0, selected - included);
        BigDecimal extraFee = order.getExtraPhotoPrice().multiply(BigDecimal.valueOf(extra)).setScale(2, RoundingMode.HALF_UP);
        if (extra > 0 && !Boolean.TRUE.equals(dto.getConfirmExtraFee())) {
            throw new BusinessException("超出套餐含精修 " + included + " 张，需加片 " + extra + " 张、加片费 ¥" + extraFee + "，请确认后提交");
        }

        // 先清空本单底片选中态，再按提交集合置为选中并写修图备注
        List<OrderPhoto> allRaws = photoMapper.selectList(new LambdaQueryWrapper<OrderPhoto>()
                .eq(OrderPhoto::getOrderId, orderId).eq(OrderPhoto::getPhotoType, "RAW"));
        for (OrderPhoto raw : allRaws) {
            raw.setIsSelected(0);
            photoMapper.updateById(raw);
        }
        for (PhotoSelectDTO.SelectItem item : dto.getItems()) {
            OrderPhoto raw = photoMapper.selectById(item.getPhotoId());
            raw.setIsSelected(1);
            raw.setClientComment(item.getClientComment());
            photoMapper.updateById(raw);
        }

        // 更新订单选片数量与金额
        order.setSelectedRetouchCount(selected);
        order.setExtraRetouchCount(extra);
        order.setExtraFee(extraFee);
        order.setTotalAmount(order.getBaseAmount().add(extraFee));
        String remark = extra > 0
                ? "客户选定精修 " + selected + " 张（含套餐 " + included + " 张 + 加片 " + extra + " 张，加片费 ¥" + extraFee + "）"
                : "客户选定精修 " + selected + " 张，未超套餐含精修数";
        support.transition(order, OrderStatus.RETOUCHING, remark);
        return orderService.getDetail(orderId);
    }

    @Override
    @Transactional
    public PhotoVO uploadRetouched(Long orderId, Long parentRawId, MultipartFile file) {
        ShootOrder order = support.getOrder(orderId);
        support.requirePhotographer(order);
        if (!OrderStatus.RETOUCHING.equals(order.getOrderStatus())
                && !OrderStatus.REVISION_REQUESTED.equals(order.getOrderStatus())) {
            throw new BusinessException("当前订单状态不支持上传精修成片");
        }
        OrderPhoto parent = photoMapper.selectById(parentRawId);
        if (parent == null || !orderId.equals(parent.getOrderId()) || !"RAW".equals(parent.getPhotoType())) {
            throw new BusinessException("对应底片不存在或不属于本订单");
        }
        if (parent.getIsSelected() == null || parent.getIsSelected() != 1) {
            throw new BusinessException("仅可为客户已选中的底片上传精修成片");
        }
        SysUser operator = support.currentUser();
        FileInfo original = fileService.saveOriginal(file, "RETOUCH_ORIGINAL", operator.getId());
        String previewUrl = null;
        try {
            previewUrl = watermarkService.generateWatermarkedPreview(new File(original.getFilePath()), order.getOrderNo());
            OrderPhoto photo = new OrderPhoto();
            photo.setOrderId(orderId);
            photo.setPhotoType("RETOUCHED");
            photo.setParentRawId(parentRawId);
            photo.setOriginalFileId(original.getId());
            photo.setPreviewUrl(previewUrl);
            photo.setIsSelected(0);
            // 返修重传时递增轮次
            photo.setRevisionRound(nextRevisionRound(orderId, parentRawId));
            photo.setSortOrder(nextSortOrder(orderId));
            photoMapper.insert(photo);
            return toVO(photo);
        } catch (RuntimeException e) {
            cleanupQuietly(original.getFilePath(), previewUrl);
            throw e;
        }
    }

    @Override
    @Transactional
    public OrderDetailVO submitRetouched(Long orderId) {
        ShootOrder order = support.getOrder(orderId);
        support.requirePhotographer(order);
        if (!OrderStatus.RETOUCHING.equals(order.getOrderStatus())
                && !OrderStatus.REVISION_REQUESTED.equals(order.getOrderStatus())) {
            throw new BusinessException("当前订单状态不支持提交验收");
        }
        // 校验所有已选底片均有对应精修成片
        List<OrderPhoto> selectedRaws = photoMapper.selectList(new LambdaQueryWrapper<OrderPhoto>()
                .eq(OrderPhoto::getOrderId, orderId).eq(OrderPhoto::getPhotoType, "RAW").eq(OrderPhoto::getIsSelected, 1));
        Set<Long> retouchedParents = photoMapper.selectList(new LambdaQueryWrapper<OrderPhoto>()
                        .eq(OrderPhoto::getOrderId, orderId).eq(OrderPhoto::getPhotoType, "RETOUCHED"))
                .stream().map(OrderPhoto::getParentRawId).collect(Collectors.toSet());
        boolean allDone = !selectedRaws.isEmpty()
                && selectedRaws.stream().allMatch(p -> retouchedParents.contains(p.getId()));
        if (!allDone) {
            throw new BusinessException("仍有已选底片未上传精修成片，无法提交验收");
        }
        support.transition(order, OrderStatus.PENDING_ACCEPTANCE, "摄影师提交精修成片，待客户验收");
        return orderService.getDetail(orderId);
    }

    @Override
    @Transactional
    public OrderDetailVO requestRevision(Long orderId, RevisionDTO dto) {
        ShootOrder order = support.getOrder(orderId);
        support.requireClient(order);
        if (!OrderStatus.PENDING_ACCEPTANCE.equals(order.getOrderStatus())) {
            throw new BusinessException("当前订单状态不支持发起返修");
        }
        int used = order.getRevisionUsed() == null ? 0 : order.getRevisionUsed();
        int max = order.getMaxRevisionTimes() == null ? 0 : order.getMaxRevisionTimes();
        if (used >= max) {
            throw new BusinessException("已达返修次数上限（" + max + " 次），可联系客服或发起申诉");
        }
        // 写入单张精修的具体返修意见
        if (dto.getPhotoComments() != null) {
            for (RevisionDTO.PhotoComment pc : dto.getPhotoComments()) {
                OrderPhoto photo = photoMapper.selectById(pc.getPhotoId());
                if (photo != null && orderId.equals(photo.getOrderId())) {
                    photo.setClientComment(pc.getComment());
                    photoMapper.updateById(photo);
                }
            }
        }
        order.setRevisionUsed(used + 1);
        order.setRevisionNote(dto.getRevisionNote());
        support.transition(order, OrderStatus.REVISION_REQUESTED, "客户发起第 " + (used + 1) + " 次返修：" + dto.getRevisionNote());
        return orderService.getDetail(orderId);
    }

    @Override
    @Transactional
    public OrderDetailVO acceptDelivery(Long orderId) {
        ShootOrder order = support.getOrder(orderId);
        support.requireClient(order);
        if (!OrderStatus.PENDING_ACCEPTANCE.equals(order.getOrderStatus())) {
            throw new BusinessException("当前订单状态不支持验收");
        }
        order.setPayStatus("SETTLED");
        order.setCompletedAt(LocalDateTime.now());
        support.transition(order, OrderStatus.COMPLETED, "客户确认验收，订单结算完成");
        // 摄影师成交单数 +1
        PhotographerProfile profile = profileMapper.selectById(order.getPhotographerId());
        if (profile != null) {
            profile.setCompletedOrders((profile.getCompletedOrders() == null ? 0 : profile.getCompletedOrders()) + 1);
            profileMapper.updateById(profile);
        }
        return orderService.getDetail(orderId);
    }

    @Override
    public ResponseEntity<Resource> download(Long orderId, Long photoId) {
        ShootOrder order = support.getOrder(orderId);
        // 前端走 window.open 无法携带 Token：匿名请求跳过归属校验，但强校验订单已完成
        boolean anonymous = SecurityUtil.getCurrentUsername() == null;
        if (anonymous) {
            if (!OrderStatus.COMPLETED.equals(order.getOrderStatus())) {
                throw new BusinessException(403, "请先完成成片验收后再下载高清无水印原图");
            }
        } else {
            support.requireParticipantOrAdmin(order);
        }
        OrderPhoto photo = photoMapper.selectById(photoId);
        if (photo == null || !orderId.equals(photo.getOrderId())) {
            throw new ResourceNotFoundException("照片不存在");
        }
        // 客户身份强校验已验收，摄影师与管理员不受限；匿名请求已通过 COMPLETED 强校验
        boolean isAdmin = SecurityUtil.hasRole("ADMIN");
        PhotographerProfile profile = anonymous ? null : support.currentPhotographerProfile();
        boolean isPhotographer = profile != null && order.getPhotographerId().equals(profile.getId());
        if (!isAdmin && !isPhotographer && !OrderStatus.COMPLETED.equals(order.getOrderStatus())) {
            throw new BusinessException(403, "请先完成成片验收后再下载高清无水印原图");
        }
        FileInfo original = fileInfoMapper.selectById(photo.getOriginalFileId());
        if (original == null) {
            throw new ResourceNotFoundException("原图文件不存在");
        }
        Path path = Path.of(original.getFilePath());
        if (!Files.exists(path)) {
            throw new ResourceNotFoundException("原图文件已被移除");
        }
        Resource resource = new FileSystemResource(path);
        String filename = URLEncoder.encode(original.getOriginalName(), StandardCharsets.UTF_8).replace("+", "%20");
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + filename)
                .body(resource);
    }

    /** 计算下一张照片展示顺序 */
    private int nextSortOrder(Long orderId) {
        Long count = photoMapper.selectCount(new LambdaQueryWrapper<OrderPhoto>().eq(OrderPhoto::getOrderId, orderId));
        return (count == null ? 0 : count.intValue()) + 1;
    }

    /** 计算某底片精修成片的下一个返修轮次（初版为 1） */
    private int nextRevisionRound(Long orderId, Long parentRawId) {
        Long count = photoMapper.selectCount(new LambdaQueryWrapper<OrderPhoto>()
                .eq(OrderPhoto::getOrderId, orderId)
                .eq(OrderPhoto::getPhotoType, "RETOUCHED")
                .eq(OrderPhoto::getParentRawId, parentRawId));
        return (count == null ? 0 : count.intValue()) + 1;
    }

    /** 静默清理磁盘残留文件 */
    private void cleanupQuietly(String originalPath, String previewUrl) {
        try {
            if (originalPath != null) {
                Files.deleteIfExists(Path.of(originalPath));
            }
        } catch (Exception e) {
            log.warn("清理原图残留失败: {}", e.getMessage());
        }
    }

    private PhotoVO toVO(OrderPhoto photo) {
        PhotoVO vo = new PhotoVO();
        vo.setId(photo.getId());
        vo.setOrderId(photo.getOrderId());
        vo.setPhotoType(photo.getPhotoType());
        vo.setParentRawId(photo.getParentRawId());
        vo.setPreviewUrl(photo.getPreviewUrl());
        vo.setIsSelected(photo.getIsSelected());
        vo.setRevisionRound(photo.getRevisionRound());
        vo.setClientComment(photo.getClientComment());
        vo.setSortOrder(photo.getSortOrder());
        vo.setCreatedAt(photo.getCreatedAt());
        return vo;
    }
}
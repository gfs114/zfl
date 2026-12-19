package com.example.shiguang.controller;

import com.example.shiguang.common.JsonResult;
import com.example.shiguang.common.PageResult;
import com.example.shiguang.common.OrderStatus;
import com.example.shiguang.dto.DisputeCreateDTO;
import com.example.shiguang.dto.FeRevisionRequest;
import com.example.shiguang.dto.FeSelectionRequest;
import com.example.shiguang.dto.PhotoSelectDTO;
import com.example.shiguang.dto.ReviewDTO;
import com.example.shiguang.dto.RevisionDTO;
import com.example.shiguang.entity.ShootOrder;
import com.example.shiguang.service.DisputeService;
import com.example.shiguang.service.OrderService;
import com.example.shiguang.service.PhotoDeliveryService;
import com.example.shiguang.service.ReviewService;
import com.example.shiguang.vo.FeOrderDetailVO;
import com.example.shiguang.vo.FeOrderListVO;
import com.example.shiguang.vo.FePhotoVO;
import com.example.shiguang.vo.FeStatusLogVO;
import com.example.shiguang.vo.OrderDetailVO;
import com.example.shiguang.vo.OrderListVO;
import com.example.shiguang.vo.PhotoVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * 前端契约客户工作台接口（/api/client/orders/**）：
 * 在既有 OrderService / PhotoDeliveryService / ReviewService / DisputeService 之上
 * 做路径与字段适配，业务规则与事务全部复用原实现。
 */
@RestController
@RequestMapping("/api/client/orders")
@RequiredArgsConstructor
public class ClientOrderController {

    private static final DateTimeFormatter LOG_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final OrderService orderService;
    private final PhotoDeliveryService photoDeliveryService;
    private final ReviewService reviewService;
    private final DisputeService disputeService;

    /** 我的订单：分页 + 状态筛选（ONGOING 为前端聚合态，Service 已支持） */
    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public JsonResult<PageResult<FeOrderListVO>> orders(
            @RequestParam(name = "page", defaultValue = "1") long page,
            @RequestParam(name = "pageSize", defaultValue = "10") long pageSize,
            @RequestParam(required = false) String status) {
        PageResult<OrderListVO> result = orderService.pageMy(status, null, page, pageSize);
        List<FeOrderListVO> records = result.getList().stream().map(this::toListVO).toList();
        // PageResult 复用 total 等分页元数据，仅替换当前页数据
        PageResult<FeOrderListVO> body = new PageResult<>();
        body.setList(records);
        body.setTotal(result.getTotal());
        body.setPageNum(result.getPageNum());
        body.setPageSize(result.getPageSize());
        body.setPages(result.getPages());
        return JsonResult.success("查询成功", body);
    }

    /** 订单详情：客户本人/摄影师本人/管理员可见（getDetail 内部做归属校验） */
    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public JsonResult<FeOrderDetailVO> detail(@PathVariable Long id) {
        return JsonResult.success("查询成功", toDetailVO(orderService.getDetail(id), id));
    }

    /** 订单照片：选片阶段返回底片，验收/完成阶段返回精修成片（后端 RETOUCHED 映射前端 FINAL） */
    @GetMapping("/{id}/photos")
    @PreAuthorize("isAuthenticated()")
    public JsonResult<List<FePhotoVO>> photos(@PathVariable Long id) {
        OrderDetailVO detail = orderService.getDetail(id);
        String status = detail.getOrder().getOrderStatus();
        List<PhotoVO> photos = detail.getPhotos() == null ? List.of() : detail.getPhotos();
        List<PhotoVO> visible;
        if (OrderStatus.SELECTING.equals(status)) {
            visible = photos.stream().filter(p -> "RAW".equals(p.getPhotoType())).toList();
        } else {
            visible = photos.stream().filter(p -> "RETOUCHED".equals(p.getPhotoType())).toList();
        }
        return JsonResult.success("查询成功", visible.stream().map(this::toPhotoVO).toList());
    }

    /** 模拟托管支付 */
    @PostMapping("/{id}/pay")
    @PreAuthorize("hasRole('USER')")
    public JsonResult<Void> pay(@PathVariable Long id) {
        orderService.pay(id);
        return JsonResult.success("托管支付成功");
    }

    /** 取消订单（前端不带理由，后端补默认文案，事务内退款释档） */
    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasRole('USER')")
    public JsonResult<Void> cancel(@PathVariable Long id) {
        orderService.cancel(id, "客户取消订单");
        return JsonResult.success("订单已取消");
    }

    /** 提交选片：photoIds + remarks 转换为后端 items 明细，加片费由服务端复核 */
    @PostMapping("/{id}/selection")
    @PreAuthorize("hasRole('USER')")
    public JsonResult<Void> selection(@PathVariable Long id,
                                      @Valid @RequestBody FeSelectionRequest request) {
        List<PhotoSelectDTO.SelectItem> items = new ArrayList<>();
        for (Long photoId : request.photoIds()) {
            PhotoSelectDTO.SelectItem item = new PhotoSelectDTO.SelectItem();
            item.setPhotoId(photoId);
            if (request.remarks() != null && request.remarks().get(photoId) != null) {
                item.setClientComment(request.remarks().get(photoId));
            }
            items.add(item);
        }
        PhotoSelectDTO dto = new PhotoSelectDTO();
        dto.setItems(items);
        dto.setConfirmExtraFee(true);
        photoDeliveryService.selectPhotos(id, dto);
        return JsonResult.success("选片已提交");
    }

    /** 确认验收：结算并解锁原图下载 */
    @PostMapping("/{id}/accept")
    @PreAuthorize("hasRole('USER')")
    public JsonResult<Void> accept(@PathVariable Long id) {
        photoDeliveryService.acceptDelivery(id);
        return JsonResult.success("验收完成");
    }

    /** 申请返修：opinion 转后端 revisionNote，受免费返修上限约束 */
    @PostMapping("/{id}/revision")
    @PreAuthorize("hasRole('USER')")
    public JsonResult<Void> revision(@PathVariable Long id,
                                     @Valid @RequestBody FeRevisionRequest request) {
        RevisionDTO dto = new RevisionDTO();
        dto.setRevisionNote(request.opinion());
        photoDeliveryService.requestRevision(id, dto);
        return JsonResult.success("返修意见已提交");
    }

    /** 评价：rating/tags/content 与后端契约一致，一单限一次 */
    @PostMapping("/{id}/review")
    @PreAuthorize("hasRole('USER')")
    public JsonResult<Void> review(@PathVariable Long id, @Valid @RequestBody ReviewDTO dto) {
        reviewService.createReview(id, dto);
        return JsonResult.success("评价已发布");
    }

    /** 发起申诉：前端 disputeType（中文标签）映射后端 reasonType */
    @PostMapping("/{id}/disputes")
    @PreAuthorize("isAuthenticated()")
    public JsonResult<Void> dispute(@PathVariable Long id,
                                     @Valid @RequestBody com.example.shiguang.dto.FeDisputeCreateRequest request) {
        DisputeCreateDTO dto = new DisputeCreateDTO();
        dto.setReasonType(request.disputeType());
        dto.setDescription(request.description());
        dto.setEvidenceUrls(request.evidenceUrls());
        disputeService.createDispute(id, dto);
        return JsonResult.success("申诉已提交");
    }

    // ---------- 前端契约 VO 转换 ----------

    private FeOrderListVO toListVO(OrderListVO vo) {
        return new FeOrderListVO(vo.getId(), vo.getOrderNo(), vo.getPackageTitle(),
                vo.getCounterpartNickname(), vo.getCounterpartNickname(),
                vo.getShootDate() == null ? "" : vo.getShootDate().toString(),
                vo.getTimeSlot(), vo.getTotalAmount(), vo.getOrderStatus(), vo.getRemark());
    }

    private FeOrderDetailVO toDetailVO(OrderDetailVO detail, Long orderId) {
        ShootOrder order = detail.getOrder();
        List<FeStatusLogVO> statusLogs = detail.getTimeline() == null ? List.of()
                : detail.getTimeline().stream()
                        .map(l -> new FeStatusLogVO(l.getToStatus(), l.getRemark(),
                                l.getCreatedAt() == null ? "" : LOG_TIME.format(l.getCreatedAt())))
                        .toList();
        // 当前精修轮次 = 已用返修次数 + 1（首轮交付为 1）
        return new FeOrderDetailVO(
                order.getId(), order.getOrderNo(), detail.getPackageTitle(),
                order.getShootDate() == null ? "" : order.getShootDate().toString(),
                order.getTimeSlot(), detail.getPhotographerNickname(), detail.getClientNickname(),
                order.getOrderStatus(), order.getBaseAmount(), order.getExtraFee(),
                order.getExtraRetouchCount(), order.getTotalAmount(), order.getRevisionUsed(),
                order.getMaxRevisionTimes(), order.getIncludedRetouchCount(), order.getExtraPhotoPrice(),
                order.getRevisionUsed() == null ? 1 : order.getRevisionUsed() + 1,
                reviewService.existsByOrder(orderId), order.getClientNote(), statusLogs);
    }

    private FePhotoVO toPhotoVO(PhotoVO photo) {
        // 后端 photo_type RAW/RETOUCHED 映射前端契约 phase RAW/FINAL
        String phase = "RETOUCHED".equals(photo.getPhotoType()) ? "FINAL" : photo.getPhotoType();
        return new FePhotoVO(photo.getId(), "IMG_" + photo.getId() + ".jpg",
                photo.getPreviewUrl(), phase,
                photo.getIsSelected() != null && photo.getIsSelected() == 1,
                photo.getClientComment(), photo.getRevisionRound());
    }
}
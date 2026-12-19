package com.example.shiguang.controller;

import com.example.shiguang.common.JsonResult;
import com.example.shiguang.common.PageResult;
import com.example.shiguang.dto.AuditDTO;
import com.example.shiguang.dto.FeArbitrateRequest;
import com.example.shiguang.dto.FeAuditRequest;
import com.example.shiguang.dto.PackageAuditDTO;
import com.example.shiguang.dto.UserStatusDTO;
import com.example.shiguang.exception.BusinessException;
import com.example.shiguang.service.AdminService;
import com.example.shiguang.service.DisputeService;
import com.example.shiguang.vo.AdminOverviewVO;
import com.example.shiguang.vo.FeAdminUserVO;
import com.example.shiguang.vo.FeAuditPackageVO;
import com.example.shiguang.vo.FeAuditPhotographerVO;
import com.example.shiguang.vo.FeDisputeDetailVO;
import com.example.shiguang.vo.FeDisputeListVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 管理员后台：运营看板、资质/套餐审核、用户管理、纠纷仲裁。
 * GET 端点按前端契约返回（数组/records/英文字段），操作端点同时保留旧 PUT/PATCH 契约。
 */
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final AdminService adminService;
    private final DisputeService disputeService;

    /** 运营看板：按前端契约组装字段名（pendingAudits/pendingDisputes/statusDist/styleDist） */
    @GetMapping("/overview")
    public JsonResult<Map<String, Object>> overview() {
        AdminOverviewVO vo = adminService.overview();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("totalOrders", vo.getTotalOrders());
        data.put("pendingAudits",
                (vo.getPendingPhotographerAudits() == null ? 0 : vo.getPendingPhotographerAudits())
                        + (vo.getPendingPackageAudits() == null ? 0 : vo.getPendingPackageAudits()));
        data.put("pendingDisputes", vo.getOpenDisputes());
        data.put("escrowAmount", vo.getEscrowAmount());
        data.put("settledAmount", vo.getSettledAmount());
        data.put("statusDist", vo.getOrderStatusDistribution());
        // 热门风格 List<Map> → 前端期望的 {styleTag: count} 对象
        Map<String, Long> styleDist = new LinkedHashMap<>();
        if (vo.getHotStyleDistribution() != null) {
            for (Map<String, Object> row : vo.getHotStyleDistribution()) {
                Object tag = row.get("styleTag");
                Object cnt = row.get("cnt");
                if (tag != null && cnt != null) {
                    styleDist.put(String.valueOf(tag), Long.parseLong(String.valueOf(cnt)));
                }
            }
        }
        data.put("styleDist", styleDist);
        return JsonResult.success("查询成功", data);
    }

    /** 待审核摄影师资质（前端直接按数组渲染） */
    @GetMapping("/audits/photographers")
    public JsonResult<List<FeAuditPhotographerVO>> photographerAudits() {
        return JsonResult.success("查询成功", adminService.listPhotographerAudits());
    }

    /** 审核摄影师资质（旧 PUT 契约） */
    @PutMapping("/audits/photographers/{id}")
    public JsonResult<Void> auditPhotographer(@PathVariable Long id, @Valid @RequestBody AuditDTO dto) {
        adminService.auditPhotographer(id, dto);
        return JsonResult.success("审核完成");
    }

    /** 审核摄影师资质（前端 POST 契约：pass/remark） */
    @PostMapping("/audits/photographers/{id}")
    public JsonResult<Void> auditPhotographerFe(@PathVariable Long id, @Valid @RequestBody FeAuditRequest request) {
        if (!request.pass() && (request.remark() == null || request.remark().isBlank())) {
            throw new BusinessException("驳回时必须填写驳回理由");
        }
        AuditDTO dto = new AuditDTO();
        dto.setApproved(request.pass());
        dto.setAuditRemark(request.remark());
        adminService.auditPhotographer(id, dto);
        return JsonResult.success("审核已提交");
    }

    /** 审核台套餐列表（待审 + 在售，前端直接按数组渲染） */
    @GetMapping("/audits/packages")
    public JsonResult<List<FeAuditPackageVO>> packageAudits() {
        return JsonResult.success("查询成功", adminService.listPackageAudits());
    }

    /** 审核套餐（旧 PUT 契约） */
    @PutMapping("/audits/packages/{id}")
    public JsonResult<Void> auditPackage(@PathVariable Long id, @Valid @RequestBody PackageAuditDTO dto) {
        adminService.auditPackage(id, dto);
        return JsonResult.success("审核完成");
    }

    /** 审核套餐（前端 POST 契约：pass/remark） */
    @PostMapping("/audits/packages/{id}")
    public JsonResult<Void> auditPackageFe(@PathVariable Long id, @Valid @RequestBody FeAuditRequest request) {
        if (!request.pass() && (request.remark() == null || request.remark().isBlank())) {
            throw new BusinessException("驳回时必须填写驳回理由");
        }
        PackageAuditDTO dto = new PackageAuditDTO();
        dto.setAuditStatus(request.pass() ? 1 : 2);
        dto.setAuditRemark(request.remark());
        adminService.auditPackage(id, dto);
        return JsonResult.success("审核已提交");
    }

    /** 违规在售套餐强制下架（前端契约） */
    @PostMapping("/audits/packages/{id}/force-off")
    public JsonResult<Void> forceOff(@PathVariable Long id) {
        PackageAuditDTO dto = new PackageAuditDTO();
        dto.setAuditStatus(3);
        dto.setAuditRemark("违规强制下架");
        adminService.auditPackage(id, dto);
        return JsonResult.success("已强制下架");
    }

    /** 用户列表（前端契约：keyword 搜索 + records 分页 + 英文 role） */
    @GetMapping("/users")
    public JsonResult<PageResult<FeAdminUserVO>> users(
            @RequestParam(required = false) String keyword,
            @RequestParam(name = "page", required = false) Long page,
            @RequestParam(name = "pageNum", required = false) Long pageNum,
            @RequestParam(defaultValue = "15") long pageSize) {
        long current = pageNum != null ? pageNum : (page != null ? page : 1L);
        return JsonResult.success("查询成功", adminService.pageUsersFe(keyword, current, pageSize));
    }

    /** 启用/禁用用户（旧 PATCH 契约） */
    @PatchMapping("/users/{id}/status")
    public JsonResult<Void> changeUserStatus(@PathVariable Long id, @Valid @RequestBody UserStatusDTO dto) {
        adminService.changeUserStatus(id, dto);
        return JsonResult.success("操作成功");
    }

    /** 账号启停一键切换（前端契约） */
    @PostMapping("/users/{id}/toggle")
    public JsonResult<Void> toggleUser(@PathVariable Long id) {
        adminService.toggleUser(id);
        return JsonResult.success("操作成功");
    }

    /** 纠纷列表（前端直接按数组渲染） */
    @GetMapping("/disputes")
    public JsonResult<List<FeDisputeListVO>> disputes() {
        return JsonResult.success("查询成功", disputeService.listFe());
    }

    /** 纠纷详情（前端契约：举证 + 订单时间线 + 仲裁要素） */
    @GetMapping("/disputes/{id}")
    public JsonResult<FeDisputeDetailVO> disputeDetail(@PathVariable Long id) {
        return JsonResult.success("查询成功", disputeService.getDisputeDetail(id));
    }

    /**
     * 仲裁（前端契约：result=REFUND_FULL/REFUND_PART/REJECT）。
     * REFUND_FULL 按订单总额退款，REFUND_PART 按提交金额，REJECT 驳回维持结单。
     */
    @PostMapping("/disputes/{id}/arbitrate")
    public JsonResult<Void> arbitrate(@PathVariable Long id, @Valid @RequestBody FeArbitrateRequest request) {
        com.example.shiguang.dto.ArbitrateDTO dto = new com.example.shiguang.dto.ArbitrateDTO();
        BigDecimal refundAmount;
        if ("REFUND_FULL".equals(request.result())) {
            dto.setDecision("REFUND");
            refundAmount = disputeService.getDisputeDetail(id).totalAmount();
        } else if ("REFUND_PART".equals(request.result())) {
            dto.setDecision("REFUND");
            refundAmount = request.refundAmount();
        } else {
            dto.setDecision("REJECT");
            refundAmount = BigDecimal.ZERO;
        }
        if (refundAmount == null) {
            throw new BusinessException("部分退款必须填写退款金额");
        }
        dto.setRefundAmount(refundAmount);
        // 信用分扣减上限 30（后端校验约束）
        dto.setCreditPenalty(Math.min(request.deductCredit() == null ? 0 : request.deductCredit(), 30));
        dto.setArbitrationResult(request.remark());
        disputeService.arbitrate(id, dto);
        return JsonResult.success("仲裁已生效");
    }
}
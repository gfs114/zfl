package com.example.shiguang.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;

/**
 * 客户下单请求。前端契约按「日期 + 时段」选档，
 * 兼容旧契约的 slotId / shootLocation / clientNote 字段。
 */
@Data
public class OrderCreateDTO {

    @NotNull(message = "套餐不能为空")
    private Long packageId;

    /** 前端契约：拍摄日期（与 timeSlot 组合定位档期） */
    @NotNull(message = "拍摄日期不能为空")
    private LocalDate shootDate;

    /** 前端契约：MORNING / AFTERNOON */
    @NotBlank(message = "拍摄时段不能为空")
    @Pattern(regexp = "MORNING|AFTERNOON", message = "时段仅支持 MORNING/AFTERNOON")
    private String timeSlot;

    /** 前端契约：客户备注 */
    @Size(max = 500, message = "备注长度不能超过500")
    private String remark;

    /** 旧契约：档期 id（传入时优先使用，不再按日期时段定位） */
    private Long slotId;

    @Size(max = 200, message = "拍摄地点长度不能超过200")
    private String shootLocation;

    @Size(max = 500, message = "备注长度不能超过500")
    private String clientNote;
}
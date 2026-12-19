package com.example.shiguang.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 套餐创建/更新请求。字段对齐前端契约（extraPrice 加修单价），
 * 保底底片数前端不提交，缺省按 30 张兜底。
 */
@Data
public class PackageDTO {

    @NotBlank(message = "套餐名称不能为空")
    @Size(max = 100, message = "套餐名称长度不能超过100")
    private String title;

    @NotBlank(message = "主风格标签不能为空")
    @Size(max = 50, message = "风格标签长度不能超过50")
    private String styleTag;

    @NotNull(message = "套餐价格不能为空")
    @DecimalMin(value = "0.01", message = "套餐价格必须大于0")
    private BigDecimal price;

    @NotNull(message = "拍摄时长不能为空")
    @DecimalMin(value = "0.5", message = "拍摄时长至少0.5小时")
    private BigDecimal durationHours;

    /** 前端契约：含精修张数 */
    @NotNull(message = "含精修张数不能为空")
    @Min(value = 1, message = "含精修张数至少1张")
    private Integer retouchCount;

    /** 前端契约：加修单价 */
    @NotNull(message = "加修单价不能为空")
    @DecimalMin(value = "0.00", message = "加修单价不能为负")
    private BigDecimal extraPrice;

    @NotNull(message = "返修次数上限不能为空")
    @Min(value = 0, message = "返修次数不能小于0")
    @Max(value = 5, message = "返修次数不能超过5")
    private Integer maxRevisionTimes;

    /** 保底底片数（旧契约字段，前端不提交时缺省 30 张） */
    private Integer rawPhotoCount;

    @Size(max = 2000, message = "套餐详情长度不能超过2000")
    private String description;

    private String coverUrl;
}
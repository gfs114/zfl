package com.example.shiguang.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/** 纠纷申诉提交请求（客户或摄影师发起）。 */
@Data
public class DisputeCreateDTO {

    /** 申诉原因类型（前端传中文标签如「爽约」，原样存储不做枚举强校验） */
    @NotBlank(message = "申诉原因类型不能为空")
    @Size(max = 50, message = "申诉原因类型不能超过50")
    private String reasonType;

    @NotBlank(message = "纠纷描述不能为空")
    @Size(max = 1000, message = "纠纷描述长度不能超过1000")
    private String description;

    /** 举证截图 URL 数组 */
    @Size(max = 9, message = "举证图最多9张")
    private List<String> evidenceUrls;
}
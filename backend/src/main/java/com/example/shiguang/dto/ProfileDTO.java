package com.example.shiguang.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/** 摄影师认证档案提交/更新请求。 */
@Data
public class ProfileDTO {

    @NotBlank(message = "常驻城市不能为空")
    @Size(max = 50, message = "城市长度不能超过50")
    private String city;

    @NotBlank(message = "擅长风格不能为空")
    @Size(max = 200, message = "风格标签长度不能超过200")
    private String styleTags;

    @Size(max = 500, message = "个人简介长度不能超过500")
    private String bio;

    @Size(max = 200, message = "器材说明长度不能超过200")
    private String equipmentDesc;

    private String coverUrl;

    /** 代表作图片 URL 数组 */
    @Size(max = 9, message = "代表作最多9张")
    private List<String> portfolioUrls;
}
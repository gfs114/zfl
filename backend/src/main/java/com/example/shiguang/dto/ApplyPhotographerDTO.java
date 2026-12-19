package com.example.shiguang.dto;

import jakarta.validation.constraints.Size;

/**
 * 客户申请成为独立摄影师的提交资料（全部可选）：
 * 申请即创建待审核档案并切换角色，详细资质可在认证档案页继续完善。
 */
public record ApplyPhotographerDTO(

        @Size(max = 20, message = "常驻城市不能超过20字")
        String city,

        @Size(max = 200, message = "擅长风格不能超过200字")
        String styleTags,

        @Size(max = 500, message = "个人简介不能超过500字")
        String bio,

        @Size(max = 200, message = "常用器材不能超过200字")
        String equipmentDesc
) {
}
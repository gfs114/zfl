package com.example.shiguang.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/** 客户在线选片提交请求。 */
@Data
public class PhotoSelectDTO {

    @NotEmpty(message = "请至少选择1张底片")
    @Valid
    private List<SelectItem> items;

    /** 超出含精修数时，客户是否确认加片费 */
    @NotNull(message = "请确认是否接受加片费用")
    private Boolean confirmExtraFee;

    /** 单张选片项。 */
    @Data
    public static class SelectItem {
        @NotNull(message = "照片id不能为空")
        private Long photoId;

        @Size(max = 300, message = "修图要求长度不能超过300")
        private String clientComment;
    }
}
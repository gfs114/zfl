package com.example.shiguang.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/** 客户发起返修请求。 */
@Data
public class RevisionDTO {

    @NotBlank(message = "返修意见不能为空")
    @Size(max = 500, message = "返修意见长度不能超过500")
    private String revisionNote;

    @Valid
    private List<PhotoComment> photoComments;

    /** 单张精修照片的具体返修意见。 */
    @Data
    public static class PhotoComment {
        @NotNull(message = "照片id不能为空")
        private Long photoId;

        @Size(max = 300, message = "返修备注长度不能超过300")
        private String comment;
    }
}
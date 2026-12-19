package com.example.shiguang.service;

import com.example.shiguang.dto.PhotoSelectDTO;
import com.example.shiguang.dto.RevisionDTO;
import com.example.shiguang.vo.OrderDetailVO;
import com.example.shiguang.vo.PhotoVO;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.web.multipart.MultipartFile;

/** 防白嫖照片交付服务：底片/精修上传、选片加片、返修、验收与鉴权原图下载。 */
public interface PhotoDeliveryService {

    /** T3 事务：SHOT_DONE 下上传底片（私有原图 + 水印预览图入库） */
    PhotoVO uploadRaw(Long orderId, MultipartFile file);

    /** 提交底片供客户选片：SHOT_DONE → SELECTING */
    OrderDetailVO submitRaw(Long orderId);

    /** T4 事务：客户在线选片，超含精修数自动核算加片费并推进 RETOUCHING */
    OrderDetailVO selectPhotos(Long orderId, PhotoSelectDTO dto);

    /** T3 事务：上传精修成片（自动递增返修轮次） */
    PhotoVO uploadRetouched(Long orderId, Long parentRawId, MultipartFile file);

    /** 校验全部已选底片均有精修后提审：→ PENDING_ACCEPTANCE */
    OrderDetailVO submitRetouched(Long orderId);

    /** T5 事务：客户发起有限次返修：PENDING_ACCEPTANCE → REVISION_REQUESTED */
    OrderDetailVO requestRevision(Long orderId, RevisionDTO dto);

    /** T6 事务：客户验收 → COMPLETED + SETTLED + 摄影师成交数+1（解锁原图下载） */
    OrderDetailVO acceptDelivery(Long orderId);

    /** 鉴权流式下载无水印原图：客户端强校验 COMPLETED */
    ResponseEntity<Resource> download(Long orderId, Long photoId);
}
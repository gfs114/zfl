package com.example.shiguang.service;

import com.example.shiguang.common.PageResult;
import com.example.shiguang.dto.PackageDTO;
import com.example.shiguang.entity.PhotoPackage;
import com.example.shiguang.vo.PackageCardVO;

import java.math.BigDecimal;

/** 套餐公开浏览与摄影师套餐管理服务。 */
public interface PackageService {

    /** 公开多维筛选分页查询已上架套餐 */
    PageResult<PackageCardVO> pagePublic(String city, String styleTag, BigDecimal minPrice, BigDecimal maxPrice,
                                         String keyword, String sortBy, long pageNum, long pageSize);

    /** 公开套餐详情 */
    PackageCardVO getPublicDetail(Long id);

    /** 摄影师查看自己的套餐列表 */
    PageResult<PhotoPackage> pageMy(Integer auditStatus, long pageNum, long pageSize);

    /** 摄影师新建套餐（初始待审核，需档案已通过） */
    PhotoPackage createMy(PackageDTO dto);

    /** 摄影师修改本人套餐（校验归属，修改后重进待审核） */
    PhotoPackage updateMy(Long id, PackageDTO dto);

    /** 摄影师主动下架或重新提交审核 */
    void changeStatus(Long id, String action);

    /** 前端契约：在售/下架一键切换（auditStatus 1↔3） */
    void toggleMy(Long id);
}
package com.example.shiguang.service;

import com.example.shiguang.common.PageResult;
import com.example.shiguang.dto.ProfileDTO;
import com.example.shiguang.vo.PhotographerCardVO;
import com.example.shiguang.vo.PhotographerDetailVO;

/** 摄影师发现与档案服务。 */
public interface PhotographerService {

    /** 公开分页查询审核通过的摄影师卡片 */
    PageResult<PhotographerCardVO> pagePublic(String city, String styleTag, String keyword,
                                              String sortBy, long pageNum, long pageSize);

    /** 公开摄影师主页详情（作品集 + 上架套餐 + 近期评价） */
    PhotographerDetailVO getPublicDetail(Long id);

    /** 摄影师提交/更新认证档案（关键资料变更重进待审核） */
    void saveProfile(ProfileDTO dto);

    /** 摄影师查看自己的档案（工作台回显） */
    PhotographerDetailVO getMyProfile();
}
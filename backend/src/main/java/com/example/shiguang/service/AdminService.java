package com.example.shiguang.service;

import com.example.shiguang.common.PageResult;
import com.example.shiguang.dto.AuditDTO;
import com.example.shiguang.dto.PackageAuditDTO;
import com.example.shiguang.dto.UserStatusDTO;
import com.example.shiguang.entity.PhotoPackage;
import com.example.shiguang.entity.PhotographerProfile;
import com.example.shiguang.entity.SysUser;
import com.example.shiguang.vo.AdminOverviewVO;
import com.example.shiguang.vo.FeAdminUserVO;
import com.example.shiguang.vo.FeAuditPackageVO;
import com.example.shiguang.vo.FeAuditPhotographerVO;

import java.util.List;

/** 管理员后台服务：运营看板、资质/套餐审核、用户管理。 */
public interface AdminService {

    /** 运营数据看板 */
    AdminOverviewVO overview();

    /** 摄影师入驻审核队列 */
    PageResult<PhotographerProfile> pagePhotographerAudits(Integer auditStatus, long pageNum, long pageSize);

    /** 审核摄影师资质（通过/驳回） */
    void auditPhotographer(Long id, AuditDTO dto);

    /** 套餐审核队列 */
    PageResult<PhotoPackage> pagePackageAudits(Integer auditStatus, long pageNum, long pageSize);

    /** 审核套餐上架、驳回或强制下架 */
    void auditPackage(Long id, PackageAuditDTO dto);

    /** 用户列表分页查询（角色/状态/关键字） */
    PageResult<SysUser> pageUsers(String role, Integer status, String keyword, long pageNum, long pageSize);

    /** 启用/禁用用户（禁止禁用当前管理员本人） */
    void changeUserStatus(Long id, UserStatusDTO dto);

    /** 前端契约：待审核摄影师列表（含用户昵称，直接按数组渲染） */
    List<FeAuditPhotographerVO> listPhotographerAudits();

    /** 前端契约：审核台套餐列表（待审 + 在售，含摄影师昵称） */
    List<FeAuditPackageVO> listPackageAudits();

    /** 前端契约：用户列表（role 转英文标识，createdAt 格式化，不暴露密码） */
    PageResult<FeAdminUserVO> pageUsersFe(String keyword, long pageNum, long pageSize);

    /** 前端契约：账号启停一键切换（禁用后立即无法登录） */
    void toggleUser(Long id);
}
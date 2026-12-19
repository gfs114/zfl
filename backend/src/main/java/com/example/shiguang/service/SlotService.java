package com.example.shiguang.service;

import com.example.shiguang.dto.SlotBatchDTO;
import com.example.shiguang.vo.SlotCalendarVO;

import java.time.LocalDate;
import java.util.List;

/** 档期查询与摄影师档期管理服务。 */
public interface SlotService {

    /** 公开查询某摄影师日期区间内各日 上午/下午 档期状态 */
    List<SlotCalendarVO> getCalendar(Long photographerId, LocalDate startDate, LocalDate endDate);

    /** 摄影师批量开放或屏蔽空闲档期（已锁定档期禁止覆盖） */
    void batchSlots(SlotBatchDTO dto);
}
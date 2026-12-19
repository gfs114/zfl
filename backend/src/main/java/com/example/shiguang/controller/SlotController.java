package com.example.shiguang.controller;

import com.example.shiguang.common.JsonResult;
import com.example.shiguang.dto.FeSlotActionRequest;
import com.example.shiguang.dto.FeSlotBatchRequest;
import com.example.shiguang.dto.SlotBatchDTO;
import com.example.shiguang.service.PhotographerService;
import com.example.shiguang.service.SlotService;
import com.example.shiguang.vo.FeSlotVO;
import com.example.shiguang.vo.PhotographerDetailVO;
import com.example.shiguang.vo.SlotCalendarVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** 档期公开查询（前端扁平契约）+ 摄影师档期单格/批量管理。 */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class SlotController {

    private final SlotService slotService;
    private final PhotographerService photographerService;

    /**
     * 公开：查询某摄影师档期，返回前端契约的扁平结构
     * {shootDate, timeSlot, slotStatus}，未放档时段不返回记录。
     */
    @GetMapping("/photographers/{id}/slots")
    public JsonResult<List<FeSlotVO>> calendar(
            @PathVariable Long id,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return JsonResult.success("查询成功", toFlat(slotService.getCalendar(id, startDate, endDate)));
    }

    /** 工作台：我的档期（未来区间扁平结构） */
    @GetMapping("/studio/slots")
    @PreAuthorize("hasRole('PHOTOGRAPHER')")
    public JsonResult<List<FeSlotVO>> mySlots() {
        PhotographerDetailVO profile = photographerService.getMyProfile();
        return JsonResult.success("查询成功",
                toFlat(slotService.getCalendar(profile.getId(), LocalDate.now(), LocalDate.now().plusDays(30))));
    }

    /** 工作台：单格开放/自留（前端 BLOCK/OPEN 映射后端 BLOCKED/AVAILABLE） */
    @PostMapping("/studio/slots")
    @PreAuthorize("hasRole('PHOTOGRAPHER')")
    public JsonResult<Void> slotAction(@Valid @RequestBody FeSlotActionRequest request) {
        SlotBatchDTO dto = new SlotBatchDTO();
        dto.setDates(List.of(LocalDate.parse(request.shootDate())));
        dto.setTimeSlots(List.of(request.timeSlot()));
        dto.setSlotStatus("BLOCK".equals(request.action()) ? "BLOCKED" : "AVAILABLE");
        slotService.batchSlots(dto);
        return JsonResult.success("档期已更新");
    }

    /** 工作台：批量放档（前端 startDate/endDate 展开为逐日双时段开放） */
    @PostMapping("/studio/slots/batch")
    @PreAuthorize("hasRole('PHOTOGRAPHER')")
    public JsonResult<Void> batch(@Valid @RequestBody FeSlotBatchRequest request) {
        LocalDate start = LocalDate.parse(request.startDate());
        LocalDate end = LocalDate.parse(request.endDate());
        if (end.isBefore(start)) {
            return JsonResult.failed("结束日期不能早于开始日期");
        }
        List<LocalDate> dates = new ArrayList<>();
        for (LocalDate date = start; !date.isAfter(end); date = date.plusDays(1)) {
            dates.add(date);
        }
        SlotBatchDTO dto = new SlotBatchDTO();
        dto.setDates(dates);
        dto.setTimeSlots(List.of("MORNING", "AFTERNOON"));
        dto.setSlotStatus("AVAILABLE");
        slotService.batchSlots(dto);
        return JsonResult.success("批量放档完成");
    }

    /** 嵌套日历结构 → 前端扁平结构 */
    private List<FeSlotVO> toFlat(List<SlotCalendarVO> calendar) {
        List<FeSlotVO> result = new ArrayList<>();
        for (SlotCalendarVO day : calendar) {
            if (day.getMorning() != null) {
                result.add(new FeSlotVO(day.getDate().toString(), "MORNING", day.getMorning().getStatus()));
            }
            if (day.getAfternoon() != null) {
                result.add(new FeSlotVO(day.getDate().toString(), "AFTERNOON", day.getAfternoon().getStatus()));
            }
        }
        return result;
    }
}
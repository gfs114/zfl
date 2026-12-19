package com.example.shiguang.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.shiguang.dto.SlotBatchDTO;
import com.example.shiguang.entity.BookingSlot;
import com.example.shiguang.entity.PhotographerProfile;
import com.example.shiguang.entity.SysUser;
import com.example.shiguang.exception.BusinessException;
import com.example.shiguang.exception.ResourceNotFoundException;
import com.example.shiguang.mapper.BookingSlotMapper;
import com.example.shiguang.mapper.PhotographerProfileMapper;
import com.example.shiguang.mapper.SysUserMapper;
import com.example.shiguang.security.SecurityUtil;
import com.example.shiguang.service.SlotService;
import com.example.shiguang.vo.SlotCalendarVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 档期服务实现：日历查询与批量放档/屏蔽。 */
@Service
@RequiredArgsConstructor
public class SlotServiceImpl implements SlotService {

    private final BookingSlotMapper slotMapper;
    private final PhotographerProfileMapper profileMapper;
    private final SysUserMapper sysUserMapper;

    @Override
    public List<SlotCalendarVO> getCalendar(Long photographerId, LocalDate startDate, LocalDate endDate) {
        if (startDate == null) {
            startDate = LocalDate.now();
        }
        if (endDate == null) {
            endDate = startDate.plusDays(30);
        }
        // 一次查出区间内全部档期，按 日期+时段 建索引
        List<BookingSlot> slots = slotMapper.selectList(new LambdaQueryWrapper<BookingSlot>()
                .eq(BookingSlot::getPhotographerId, photographerId)
                .between(BookingSlot::getShootDate, startDate, endDate));
        Map<String, BookingSlot> index = new HashMap<>();
        for (BookingSlot s : slots) {
            index.put(s.getShootDate() + "#" + s.getTimeSlot(), s);
        }
        // 逐日组装，未放档的时段为 null
        List<SlotCalendarVO> result = new ArrayList<>();
        for (LocalDate d = startDate; !d.isAfter(endDate); d = d.plusDays(1)) {
            SlotCalendarVO day = new SlotCalendarVO();
            day.setDate(d);
            day.setMorning(toItem(index.get(d + "#MORNING")));
            day.setAfternoon(toItem(index.get(d + "#AFTERNOON")));
            result.add(day);
        }
        return result;
    }

    @Override
    @Transactional
    public void batchSlots(SlotBatchDTO dto) {
        PhotographerProfile profile = currentProfile();
        for (LocalDate date : dto.getDates()) {
            for (String timeSlot : dto.getTimeSlots()) {
                BookingSlot existing = slotMapper.selectOne(new LambdaQueryWrapper<BookingSlot>()
                        .eq(BookingSlot::getPhotographerId, profile.getId())
                        .eq(BookingSlot::getShootDate, date)
                        .eq(BookingSlot::getTimeSlot, timeSlot));
                if (existing != null) {
                    // 已被订单锁定的档期禁止覆盖，避免破坏在约订单
                    if ("LOCKED".equals(existing.getSlotStatus())) {
                        continue;
                    }
                    existing.setSlotStatus(dto.getSlotStatus());
                    slotMapper.updateById(existing);
                } else {
                    BookingSlot slot = new BookingSlot();
                    slot.setPhotographerId(profile.getId());
                    slot.setShootDate(date);
                    slot.setTimeSlot(timeSlot);
                    slot.setSlotStatus(dto.getSlotStatus());
                    slotMapper.insert(slot);
                }
            }
        }
    }

    private SlotCalendarVO.SlotItem toItem(BookingSlot slot) {
        if (slot == null) {
            return null;
        }
        SlotCalendarVO.SlotItem item = new SlotCalendarVO.SlotItem();
        item.setSlotId(slot.getId());
        item.setStatus(slot.getSlotStatus());
        return item;
    }

    private PhotographerProfile currentProfile() {
        String username = SecurityUtil.getCurrentUsername();
        if (username == null) {
            throw new BusinessException(401, "未登录或登录已过期");
        }
        SysUser user = sysUserMapper.selectOne(new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, username));
        if (user == null) {
            throw new ResourceNotFoundException("用户不存在");
        }
        PhotographerProfile profile = profileMapper.selectOne(
                new LambdaQueryWrapper<PhotographerProfile>().eq(PhotographerProfile::getUserId, user.getId()));
        if (profile == null) {
            throw new BusinessException(403, "当前账号不是摄影师");
        }
        return profile;
    }
}
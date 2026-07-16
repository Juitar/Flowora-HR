package com.flowora.hr.modules.attendance.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.attendance.dto.WorkCalendarCommand;
import com.flowora.hr.modules.attendance.entity.WorkCalendar;
import com.flowora.hr.modules.attendance.mapper.WorkCalendarMapper;
import com.flowora.hr.modules.attendance.service.WorkCalendarService;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class WorkCalendarServiceImpl implements WorkCalendarService {
    private static final Set<String> DAY_TYPES = Set.of("WORKDAY", "ADJUSTED_WORKDAY", "REST_DAY", "HOLIDAY");
    private final WorkCalendarMapper mapper;

    public WorkCalendarServiceImpl(WorkCalendarMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public List<WorkCalendar> listMonth(String month) {
        YearMonth value = parseMonth(month);
        return mapper.selectList(new LambdaQueryWrapper<WorkCalendar>()
                .ge(WorkCalendar::getCalendarDate, value.atDay(1))
                .lt(WorkCalendar::getCalendarDate, value.plusMonths(1).atDay(1))
                .orderByAsc(WorkCalendar::getCalendarDate));
    }

    @Override
    @Transactional
    public List<WorkCalendar> saveAll(List<WorkCalendarCommand> commands, Long operatorId) {
        if (commands == null || commands.isEmpty() || commands.size() > 366 || operatorId == null) {
            throw invalid("工作日历批量保存参数不合法");
        }
        if (new HashSet<>(commands.stream().map(WorkCalendarCommand::calendarDate).toList()).size()
                != commands.size()) throw invalid("工作日历日期不能重复");
        List<WorkCalendar> records = commands.stream().map(command -> createRecord(command, operatorId)).toList();
        try {
            records.forEach(mapper::insert);
        } catch (DuplicateKeyException exception) {
            throw invalid("工作日历日期已存在");
        }
        return records;
    }

    @Override
    @Transactional
    public WorkCalendar update(Long id, WorkCalendarCommand command, Long operatorId) {
        WorkCalendar record = mapper.selectById(id);
        if (record == null || operatorId == null) throw invalid("工作日历不存在");
        validate(command);
        record.setCalendarDate(command.calendarDate());
        record.setDayType(command.dayType());
        record.setHolidayName(blankToNull(command.holidayName()));
        record.setRemark(blankToNull(command.remark()));
        record.setUpdaterId(operatorId);
        record.setUpdateTime(LocalDateTime.now());
        try {
            mapper.updateById(record);
        } catch (DuplicateKeyException exception) {
            throw invalid("工作日历日期已存在");
        }
        return record;
    }

    private WorkCalendar createRecord(WorkCalendarCommand command, Long operatorId) {
        validate(command);
        WorkCalendar record = new WorkCalendar();
        record.setCalendarDate(command.calendarDate());
        record.setDayType(command.dayType());
        record.setHolidayName(blankToNull(command.holidayName()));
        record.setRemark(blankToNull(command.remark()));
        record.setCreatorId(operatorId);
        record.setUpdaterId(operatorId);
        record.setCreateTime(LocalDateTime.now());
        record.setUpdateTime(LocalDateTime.now());
        return record;
    }

    private void validate(WorkCalendarCommand command) {
        if (command == null || command.calendarDate() == null || !DAY_TYPES.contains(command.dayType())
                || command.holidayName() != null && command.holidayName().length() > 100
                || command.remark() != null && command.remark().length() > 500
                || "HOLIDAY".equals(command.dayType()) && blankToNull(command.holidayName()) == null) {
            throw invalid("工作日历配置不合法");
        }
    }

    private YearMonth parseMonth(String month) {
        try {
            return YearMonth.parse(month);
        } catch (RuntimeException exception) {
            throw invalid("工作日历月份格式不合法");
        }
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private BusinessException invalid(String message) {
        return new BusinessException(2_07_002, message);
    }
}

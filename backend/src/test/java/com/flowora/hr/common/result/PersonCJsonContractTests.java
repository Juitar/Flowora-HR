package com.flowora.hr.common.result;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.flowora.hr.modules.attendance.vo.WorkCalendarView;
import com.flowora.hr.modules.notification.controller.NotificationApiModels.MessageView;
import com.flowora.hr.modules.report.vo.ReportExportTaskView;
import com.flowora.hr.modules.salary.vo.SalaryBatchView;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PersonCJsonContractTests {
    private static final long SNOWFLAKE_ID = 9_007_199_254_740_993L;
    private final ObjectMapper mapper = new ObjectMapper().findAndRegisterModules();

    @Test
    void serializesPersonCIdsAsStringsForBrowserSafety() {
        JsonNode attendance = mapper.valueToTree(new WorkCalendarView(SNOWFLAKE_ID,
                LocalDate.of(2026, 7, 15), "WORKDAY", null, null));
        JsonNode salary = mapper.valueToTree(new SalaryBatchView(SNOWFLAKE_ID, "2026-07", "7月薪资",
                "SAL-202607", "ALL", "DRAFT", null, null, null, null,
                0, null, null, null, null, null, null, null, 0));
        JsonNode report = mapper.valueToTree(new ReportExportTaskView(SNOWFLAKE_ID, "COST_ANALYSIS",
                "PENDING", SNOWFLAKE_ID, null, null, null, null, null, null));
        JsonNode notification = mapper.valueToTree(new MessageView(SNOWFLAKE_ID, "SYSTEM", SNOWFLAKE_ID,
                null, "测试通知", "内容", null, "NORMAL", "UNREAD", null));

        assertEquals(Long.toString(SNOWFLAKE_ID), attendance.get("id").textValue());
        assertEquals(Long.toString(SNOWFLAKE_ID), salary.get("id").textValue());
        assertEquals(Long.toString(SNOWFLAKE_ID), report.get("id").textValue());
        assertEquals(Long.toString(SNOWFLAKE_ID), report.get("fileId").textValue());
        assertEquals(Long.toString(SNOWFLAKE_ID), notification.get("id").textValue());
        assertEquals(Long.toString(SNOWFLAKE_ID), notification.get("businessId").textValue());
    }
}

package com.flowora.hr.modules.transfer.vo;import java.time.YearMonth;
public record EffectiveDepartureCountResult(YearMonth statMonth,long effectiveDepartureCount,Long dataVersion,String requestId){}

package com.flowora.hr.modules.report.service;
public interface AiReportReadFacade { Object metricSummary(String month); Object trendSummary(String month); Object exportStatus(Long taskId); }

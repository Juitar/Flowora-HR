package com.flowora.hr.modules.transfer.vo;import java.time.LocalDateTime;
public record ApprovalTimelineItem(String nodeName,String approverName,String status,String comment,LocalDateTime actionTime){}

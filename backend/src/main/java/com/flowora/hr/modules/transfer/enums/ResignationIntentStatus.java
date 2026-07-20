package com.flowora.hr.modules.transfer.enums;
public enum ResignationIntentStatus {
 PENDING_HR(0,"待HR处理"),ACCEPTED(1,"已受理"),REJECTED(2,"已驳回"),CONVERTED(3,"已转正式流程"),CANCELLED(4,"已撤销"),FORMAL_REJECTED(5,"正式离职已驳回");
 private final int code;private final String description;ResignationIntentStatus(int code,String description){this.code=code;this.description=description;}public int code(){return code;}public String description(){return description;}
}

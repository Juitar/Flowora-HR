package com.flowora.hr.modules.transfer.enums;
public enum TransferStatus {
 DRAFT(0,"草稿"),PENDING_APPROVAL(1,"审批中"),APPROVED(2,"已通过"),REJECTED(3,"已拒绝"),WITHDRAWN(4,"已撤回"),EFFECTIVE(5,"已生效"),ABANDONED(6,"已放弃"),EXPIRED(7,"已过期");
 private final int code; private final String description; TransferStatus(int code,String description){this.code=code;this.description=description;} public int code(){return code;} public String description(){return description;}
 public static TransferStatus of(int code){for(var v:values())if(v.code==code)return v;throw new IllegalArgumentException("Unsupported transfer status");}
}

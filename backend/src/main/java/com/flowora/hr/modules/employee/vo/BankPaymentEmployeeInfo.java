package com.flowora.hr.modules.employee.vo;

import lombok.Getter;

@Getter
public final class BankPaymentEmployeeInfo {
    private final Long employeeId;
    private final String employeeNo;
    private final String name;
    private final String bankAccount;
    private final String bankName;

    public BankPaymentEmployeeInfo(Long employeeId, String employeeNo, String name,
                                   String bankAccount, String bankName) {
        this.employeeId = employeeId;
        this.employeeNo = employeeNo;
        this.name = name;
        this.bankAccount = bankAccount;
        this.bankName = bankName;
    }

    @Override
    public String toString() {
        return "BankPaymentEmployeeInfo[employeeId=" + employeeId
                + ", employeeNo=" + employeeNo
                + ", name=" + name
                + ", bankAccount=***, bankName=" + bankName + "]";
    }
}

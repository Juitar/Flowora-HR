package com.flowora.hr.modules.transfer.service;

public interface TransferExportAccessQueryService {
    boolean isOwnedBy(Long taskPk, Long operatorUserId);
}

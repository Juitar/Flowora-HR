package com.flowora.hr.modules.transfer.integration;public interface TransferAuditGateway {void record(String operation,Long processId,Long employeeId,Long operatorId,String summary);}

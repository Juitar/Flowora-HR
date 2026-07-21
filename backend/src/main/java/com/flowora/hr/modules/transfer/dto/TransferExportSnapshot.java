package com.flowora.hr.modules.transfer.dto;

import com.flowora.hr.modules.transfer.vo.TransferListItemVO;

import java.util.List;

public record TransferExportSnapshot(TransferListQuery query, List<TransferListItemVO> records, boolean frozen) {
}

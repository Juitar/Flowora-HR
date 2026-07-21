package com.flowora.hr.modules.permission.service;

import com.flowora.hr.modules.permission.dto.DataScopeResolveRequest;
import com.flowora.hr.modules.permission.model.DataScopeContext;

public interface DataScopeApplicationService {
    DataScopeContext resolve(DataScopeResolveRequest request);
}

package com.flowora.hr.modules.organization.service.impl;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.organization.constant.OrganizationErrorCode;
import com.flowora.hr.modules.organization.entity.OrganizationRevision;
import com.flowora.hr.modules.organization.mapper.OrganizationRevisionMapper;
import com.flowora.hr.modules.organization.service.OrganizationVersionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class OrganizationVersionServiceImpl implements OrganizationVersionService {
    private static final String PREFIX = "org-";
    private final OrganizationRevisionMapper revisionMapper;

    @Override
    public String currentVersion() {
        OrganizationRevision revision = revisionMapper.selectById(1L);
        if (revision == null) {
            throw new IllegalStateException("organization_revision singleton is missing");
        }
        return encode(revision.getRevision());
    }

    @Override
    public long lockAndVerify(String expectedVersion) {
        OrganizationRevision revision = locked();
        if (!encode(revision.getRevision()).equals(expectedVersion)) {
            throw new BusinessException(OrganizationErrorCode.ORGANIZATION_VERSION_CONFLICT, "组织架构已变更，请刷新后重试");
        }
        return revision.getRevision();
    }

    @Override
    public long lockAndIncrement(long operatorId) {
        return increment(locked(), operatorId);
    }

    @Override
    public long incrementLocked(long operatorId) {
        return increment(locked(), operatorId);
    }

    private long increment(OrganizationRevision revision, long operatorId) {
        revision.setRevision(revision.getRevision() + 1);
        revision.setUpdaterId(operatorId);
        if (revisionMapper.updateById(revision) != 1) {
            throw new BusinessException(OrganizationErrorCode.ORGANIZATION_VERSION_CONFLICT, "组织架构版本更新冲突");
        }
        return revision.getRevision();
    }

    @Override
    public String encode(long revision) {
        return PREFIX + revision;
    }

    private OrganizationRevision locked() {
        OrganizationRevision revision = revisionMapper.selectSingletonForUpdate();
        if (revision == null) {
            throw new IllegalStateException("organization_revision singleton is missing");
        }
        return revision;
    }
}

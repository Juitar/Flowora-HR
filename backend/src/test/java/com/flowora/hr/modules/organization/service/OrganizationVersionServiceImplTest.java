package com.flowora.hr.modules.organization.service;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.organization.constant.OrganizationErrorCode;
import com.flowora.hr.modules.organization.entity.OrganizationRevision;
import com.flowora.hr.modules.organization.mapper.OrganizationRevisionMapper;
import com.flowora.hr.modules.organization.service.impl.OrganizationVersionServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrganizationVersionServiceImplTest {
    @Mock
    private OrganizationRevisionMapper mapper;
    private OrganizationVersionServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new OrganizationVersionServiceImpl(mapper);
    }

    @Test
    void returnsOpaqueCurrentVersion() {
        OrganizationRevision revision = revision(42);
        when(mapper.selectById(1L)).thenReturn(revision);
        assertEquals("org-42", service.currentVersion());
    }

    @Test
    void rejectsStaleExpectedVersionWithoutUpdating() {
        when(mapper.selectSingletonForUpdate()).thenReturn(revision(42));
        BusinessException exception = assertThrows(BusinessException.class,
                () -> service.lockAndVerify("org-41"));
        assertEquals(OrganizationErrorCode.ORGANIZATION_VERSION_CONFLICT, exception.getCode());
    }

    @Test
    void incrementsLockedSingletonOnce() {
        OrganizationRevision revision = revision(42);
        when(mapper.selectSingletonForUpdate()).thenReturn(revision);
        when(mapper.updateById(revision)).thenReturn(1);
        assertEquals(43, service.lockAndIncrement(9001));
        assertEquals(43, revision.getRevision());
        assertEquals(9001, revision.getUpdaterId());
        verify(mapper).updateById(revision);
    }

    private OrganizationRevision revision(long value) {
        OrganizationRevision revision = new OrganizationRevision();
        revision.setId(1L);
        revision.setRevision(value);
        revision.setUpdaterId(0L);
        return revision;
    }
}

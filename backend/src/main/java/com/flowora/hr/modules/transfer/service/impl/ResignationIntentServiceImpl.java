package com.flowora.hr.modules.transfer.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.common.result.PageResult;
import com.flowora.hr.modules.employee.service.EmployeeQueryService;
import com.flowora.hr.modules.transfer.constant.TransferErrorCode;
import com.flowora.hr.modules.transfer.dto.*;
import com.flowora.hr.modules.transfer.entity.*;
import com.flowora.hr.modules.transfer.enums.*;
import com.flowora.hr.modules.transfer.integration.TransferActorProvider;
import com.flowora.hr.modules.transfer.integration.TransferAuditGateway;
import com.flowora.hr.modules.transfer.mapper.*;
import com.flowora.hr.modules.transfer.service.*;
import com.flowora.hr.modules.transfer.vo.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;

@Service
@RequiredArgsConstructor
public class ResignationIntentServiceImpl implements ResignationIntentService {
    private final EmployeeResignationIntentMapper mapper;
    private final TransferProcessMapper processMapper;
    private final TransferOperationRecordMapper operationMapper;
    private final TransferNumberService numberService;
    private final TransferApplicationService transferService;
    private final EmployeeQueryService employeeQuery;
    private final TransferActorProvider actor;
    private final TransferAuditGateway audit;
    private final ObjectMapper objectMapper;

    @Transactional
    public ResignationIntentResult create(CreateResignationIntentRequest r) {
        ResignationIntentResult old = replay(r.requestId());
        if (old != null) return replayed(old);
        Long employee = actor.employeeId();
        var e = employeeQuery.lifecycleSnapshot(employee);
        if (e.status() != 1 && e.status() != 2) throw error(TransferErrorCode.EMPLOYEE_STATUS_INVALID, "当前状态不可提交离职意向");
        if (r.expectedResignDate() != null && r.expectedResignDate().isBefore(java.time.LocalDate.now())) throw error(TransferErrorCode.RESIGN_DATE_INVALID, "期望离职日期不能早于今天");
        if (mapper.selectCount(new LambdaQueryWrapper<EmployeeResignationIntent>()
                .eq(EmployeeResignationIntent::getEmployeeId, employee).eq(EmployeeResignationIntent::getStatus, 0)) > 0)
            throw error(TransferErrorCode.INTENT_EXISTS, "已存在待HR处理的离职意向单");
        EmployeeResignationIntent i = new EmployeeResignationIntent();
        i.setIntentNo(numberService.nextIntentNo()); i.setEmployeeId(employee); i.setExpectedResignDate(r.expectedResignDate());
        i.setReasonType(r.reasonType()); i.setReasonDetail(r.reasonDetail()); i.setContactPhone(r.contactPhone() == null ? e.phone() : r.contactPhone());
        i.setStatus(0); i.setVersion(0); mapper.insert(i);
        ResignationIntentResult result = view(i, false); save(r.requestId(), "CREATE_INTENT", i.getId(), result);
        audit.record("CREATE_RESIGNATION_INTENT", null, employee, actor.userId(), "提交离职意向");
        return result;
    }

    public PageResult<ResignationIntentResult> my(long page, long size) {
        validPage(page, size);
        Page<EmployeeResignationIntent> p = mapper.selectPage(new Page<>(page, size), new LambdaQueryWrapper<EmployeeResignationIntent>()
                .eq(EmployeeResignationIntent::getEmployeeId, actor.employeeId()).orderByDesc(EmployeeResignationIntent::getCreateTime));
        return new PageResult<>(p.getTotal(), page, size, p.getRecords().stream().map(v -> view(v, false)).toList());
    }

    @Transactional
    public ResignationIntentResult cancel(Long id, TransferActionRequest r) {
        ResignationIntentResult old = replay(r.requestId()); if (old != null) return replayed(old);
        EmployeeResignationIntent i = required(id);
        if (!Objects.equals(i.getEmployeeId(), actor.employeeId()) || i.getStatus() != 0) throw error(TransferErrorCode.INTENT_STATE_INVALID, "当前意向单状态不可撤销");
        check(i, r.version()); i.setStatus(4); mapper.updateById(i);
        ResignationIntentResult result = view(i, false); save(r.requestId(), "CANCEL_INTENT", id, result);
        audit.record("CANCEL_RESIGNATION_INTENT", null, i.getEmployeeId(), actor.userId(), "撤销离职意向"); return result;
    }

    public PageResult<ResignationIntentResult> pending(long page, long size) {
        validPage(page, size); Page<EmployeeResignationIntent> p = mapper.selectPage(new Page<>(page, size), new LambdaQueryWrapper<EmployeeResignationIntent>()
                .eq(EmployeeResignationIntent::getStatus, 0).orderByAsc(EmployeeResignationIntent::getCreateTime));
        return new PageResult<>(p.getTotal(), page, size, p.getRecords().stream().map(v -> view(v, false)).toList());
    }

    @Transactional
    public TransferCreateResult convert(Long id, ConvertResignationIntentRequest r) {
        EmployeeResignationIntent i = required(id);
        if (i.getStatus() == 3 && i.getRelatedProcessId() != null) { TransferProcess p = processMapper.selectById(i.getRelatedProcessId()); return new TransferCreateResult(p.getId(), p.getProcessNo(), p.getStatus(), TransferStatus.of(p.getStatus()).description(), p.getProcessInstanceId(), p.getVersion(), true); }
        if (i.getStatus() != 0) throw error(TransferErrorCode.INTENT_CONVERTED, "该意向单不可转换");
        check(i, r.version());
        TransferCreateResult result = transferService.createResignation(new CreateResignationRequest(i.getEmployeeId(), r.resignDate(), r.resignReason(), r.resignType(), r.detailReason() == null ? i.getReasonDetail() : r.detailReason(), r.handoverPersonId(), r.handoverNote(), List.of(), r.requestId()));
        i.setStatus(3); i.setRelatedProcessId(result.processId()); i.setHrHandlerId(actor.userId()); i.setHrRemark(r.hrRemark()); mapper.updateById(i);
        audit.record("CONVERT_RESIGNATION_INTENT", result.processId(), i.getEmployeeId(), actor.userId(), "转换正式离职"); return result;
    }

    @Transactional
    public ResignationIntentResult reject(Long id, RejectIntentRequest r) {
        ResignationIntentResult old = replay(r.requestId()); if (old != null) return replayed(old);
        EmployeeResignationIntent i = required(id); if (i.getStatus() != 0) throw error(TransferErrorCode.INTENT_STATE_INVALID, "当前意向单不可驳回");
        check(i, r.version()); i.setStatus(2); i.setHrHandlerId(actor.userId()); i.setHrRemark(r.hrRemark()); mapper.updateById(i);
        ResignationIntentResult result = view(i, false); save(r.requestId(), "REJECT_INTENT", id, result);
        audit.record("REJECT_RESIGNATION_INTENT", null, i.getEmployeeId(), actor.userId(), "驳回离职意向"); return result;
    }

    private EmployeeResignationIntent required(Long id) { EmployeeResignationIntent i = mapper.selectById(id); if (i == null) throw error(TransferErrorCode.NOT_FOUND, "离职意向单不存在"); return i; }
    private void check(EmployeeResignationIntent i, Integer version) { if (!Objects.equals(i.getVersion(), version)) throw error(TransferErrorCode.VERSION_CONFLICT, "数据已被他人修改，请刷新后重试"); }
    private void validPage(long p, long s) { if (p < 1 || s < 1 || s > 200) throw error(TransferErrorCode.STATE_INVALID, "分页参数无效"); }
    private ResignationIntentResult view(EmployeeResignationIntent i, boolean replay) { return new ResignationIntentResult(i.getId(), i.getIntentNo(), i.getEmployeeId(), i.getExpectedResignDate(), i.getReasonType(), i.getReasonDetail(), i.getStatus(), Arrays.stream(ResignationIntentStatus.values()).filter(v -> v.code() == i.getStatus()).findFirst().orElseThrow().description(), i.getRelatedProcessId(), i.getVersion(), replay); }
    private BusinessException error(int c, String m) { return new BusinessException(c, m); }
    private void save(String request, String type, Long id, Object result) { TransferOperationRecord o = new TransferOperationRecord(); o.setRequestId(request); o.setOperationType(type); o.setAggregateId(id); o.setStatus("SUCCESS"); try { o.setResultJson(objectMapper.writeValueAsString(result)); } catch (Exception e) { throw new IllegalStateException(e); } operationMapper.insert(o); }
    private ResignationIntentResult replay(String request) { TransferOperationRecord o = operationMapper.selectOne(new LambdaQueryWrapper<TransferOperationRecord>().eq(TransferOperationRecord::getRequestId, request)); if (o == null) return null; try { return objectMapper.readValue(o.getResultJson(), ResignationIntentResult.class); } catch (Exception e) { return null; } }
    private ResignationIntentResult replayed(ResignationIntentResult r) { return new ResignationIntentResult(r.intentId(), r.intentNo(), r.employeeId(), r.expectedResignDate(), r.reasonType(), r.reasonDetail(), r.status(), r.statusDesc(), r.relatedProcessId(), r.version(), true); }
}

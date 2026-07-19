package com.flowora.hr.modules.employee.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.common.result.PageResult;
import com.flowora.hr.common.security.CurrentUser;
import com.flowora.hr.common.security.CurrentUserProvider;
import com.flowora.hr.modules.employee.constant.EmployeeErrorCode;
import com.flowora.hr.modules.employee.crypto.EmployeeCryptoService;
import com.flowora.hr.modules.employee.crypto.SensitiveMasker;
import com.flowora.hr.modules.employee.dto.*;
import com.flowora.hr.modules.employee.entity.*;
import com.flowora.hr.modules.employee.integration.EmployeeAccessContext;
import com.flowora.hr.modules.employee.integration.EmployeeAccessGateway;
import com.flowora.hr.modules.employee.mapper.*;
import com.flowora.hr.modules.employee.service.EmployeeQueryService;
import com.flowora.hr.modules.employee.vo.*;
import com.flowora.hr.modules.organization.integration.EmployeeSummary;
import com.flowora.hr.modules.organization.service.OrganizationEmployeeRelationQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.*;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class EmployeeQueryServiceImpl implements EmployeeQueryService {
    private static final Set<String> SORTS = Set.of("hireDate", "employeeNo", "name");
    private static final Set<String> FLOW = Set.of("departmentId", "positionId", "jobLevel", "directReportId", "phone", "workLocation");
    private final EmployeeMapper employeeMapper;
    private final EmployeePersonalInfoMapper personalMapper;
    private final EmployeeWorkInfoMapper workMapper;
    private final EmployeeSalaryInfoMapper salaryMapper;
    private final EmployeeChangeLogMapper changeMapper;
    private final EmployeeWorkHistoryMapper workHistoryMapper;
    private final EmployeeAccessGateway accessGateway;
    private final EmployeeCryptoService crypto;
    private final OrganizationEmployeeRelationQueryService relationQueryService;
    private final CurrentUserProvider currentUsers;

    public EmployeePageVO page(EmployeeListQuery q) {
        if (q.page() < 1 || q.pageSize() < 1 || q.pageSize() > 200 || !SORTS.contains(q.sortField()) || !Set.of("ASC", "DESC").contains(q.sortOrder())) throw new BusinessException(EmployeeErrorCode.ENUM_INVALID, "Invalid paging or sorting parameters");
        EmployeeAccessContext access = accessGateway.resolve("emp:detail:view", null); require(access);
        List<Long> depts = scopeDepartments(q.departmentIds(), access); Page<EmployeeListItemVO> page = new Page<>(q.page(), q.pageSize());
        var result = employeeMapper.selectEmployeePage(page, q.keyword(), depts, q.positionIds(), q.statuses(), q.jobLevels(), q.hireDateStart(), q.hireDateEnd(), q.sortField(), q.sortOrder(), access.selfEmployeeId());
        result.getRecords().forEach(v -> v.setPhone(access.sensitiveView() ? v.getPhone() : SensitiveMasker.phone(v.getPhone())));
        return new EmployeePageVO(result.getTotal(), q.page(), q.pageSize(), result.getRecords(), permissions(access));
    }

    public EmployeeDetailVO detail(Long id) {
        EmployeeAccessContext access = accessGateway.resolve("emp:detail:view", id); require(access); Employee e = required(id);
        EmployeePersonalInfo p = personalMapper.selectOne(new LambdaQueryWrapper<EmployeePersonalInfo>().eq(EmployeePersonalInfo::getEmployeeId, id));
        EmployeeWorkInfo w = workMapper.selectOne(new LambdaQueryWrapper<EmployeeWorkInfo>().eq(EmployeeWorkInfo::getEmployeeId, id));
        EmployeeSalaryInfo s = salaryMapper.selectOne(new LambdaQueryWrapper<EmployeeSalaryInfo>().eq(EmployeeSalaryInfo::getEmployeeId, id).le(EmployeeSalaryInfo::getEffectiveStartDate, LocalDate.now()).and(x -> x.isNull(EmployeeSalaryInfo::getEffectiveEndDate).or().ge(EmployeeSalaryInfo::getEffectiveEndDate, LocalDate.now())).last("LIMIT 1"));
        String idCard = p == null ? null : crypto.decrypt(p.getIdCard()); String bank = s == null ? null : crypto.decrypt(s.getBankAccount());
        var pv = p == null ? null : new EmployeeDetailVO.PersonalInfo(p.getName(), p.getGender(), access.sensitiveView() ? p.getPhone() : SensitiveMasker.phone(p.getPhone()), canView(access, "email") ? p.getEmail() : null, access.sensitiveView() ? idCard : SensitiveMasker.idCard(idCard), canView(access, "birthday") ? p.getBirthday() : null, canView(access, "registeredAddress") ? p.getRegisteredAddress() : null, canView(access, "currentAddress") ? p.getCurrentAddress() : null, canView(access, "emergencyContact") ? p.getEmergencyContact() : null, canView(access, "emergencyPhone") ? SensitiveMasker.phone(p.getEmergencyPhone()) : null);
        var wv = w == null ? null : new EmployeeDetailVO.WorkInfo(w.getDepartmentId(), w.getPositionId(), w.getJobLevel(), w.getDirectReportId(), w.getWorkLocation(), w.getEffectiveStartDate());
        var sv = s == null || !access.sensitiveView() ? null : new EmployeeDetailVO.SalaryInfo(s.getContractType(), s.getContractExpireDate(), s.getProbationRatio(), s.getSalaryAccountId(), s.getBaseSalary(), s.getPositionAllowance(), s.getPerformanceBase(), SensitiveMasker.bankCard(bank), s.getBankName());
        return new EmployeeDetailVO(e.getId(), e.getEmployeeNo(), e.getUserId(), e.getAccountStatus(), e.getStatus(), e.getHireDate(), e.getHireType(), e.getVersion(), pv, wv, sv);
    }

    /** Exported personal-center contract. It is intentionally separate from directory detail authorization. */
    public EmployeeDetailVO detailSelf(Long id) {
        CurrentUser current = currentUsers.currentUser();
        if (current == null || current.employeeId() == null || !Objects.equals(current.employeeId(), id)) {
            throw new BusinessException(EmployeeErrorCode.ACCESS_FORBIDDEN, "Only the current employee profile may be viewed");
        }
        Employee e = required(id);
        EmployeePersonalInfo p = personalMapper.selectOne(new LambdaQueryWrapper<EmployeePersonalInfo>()
                .eq(EmployeePersonalInfo::getEmployeeId, id));
        EmployeeWorkInfo w = workMapper.selectOne(new LambdaQueryWrapper<EmployeeWorkInfo>()
                .eq(EmployeeWorkInfo::getEmployeeId, id));
        var pv = p == null ? null : new EmployeeDetailVO.PersonalInfo(
                p.getName(), p.getGender(), p.getPhone(), p.getEmail(), null, p.getBirthday(),
                null, p.getCurrentAddress(), p.getEmergencyContact(), p.getEmergencyPhone());
        var wv = w == null ? null : new EmployeeDetailVO.WorkInfo(w.getDepartmentId(), w.getPositionId(),
                w.getJobLevel(), w.getDirectReportId(), w.getWorkLocation(), w.getEffectiveStartDate());
        return new EmployeeDetailVO(e.getId(), e.getEmployeeNo(), null, e.getAccountStatus(), e.getStatus(),
                e.getHireDate(), e.getHireType(), e.getVersion(), pv, wv, null);
    }

    public FieldPermissionsVO editableFields(Long id) { EmployeeAccessContext a = accessGateway.resolve("emp:detail:view", id); require(a); return permissions(a); }
    public PageResult<EmployeeChangeLogView> changeLogs(Long id, long page, long size) { EmployeeAccessContext a = accessGateway.resolve("emp:detail:view", id); require(a); required(id); Page<EmployeeChangeLog> p = changeMapper.selectPage(new Page<>(page, size), new LambdaQueryWrapper<EmployeeChangeLog>().eq(EmployeeChangeLog::getEmployeeId, id).orderByDesc(EmployeeChangeLog::getCreateTime)); return new PageResult<>(p.getTotal(), page, size, p.getRecords().stream().map(v -> new EmployeeChangeLogView(v.getId(), v.getFieldName(), v.getFieldDesc(), summarizeChangeValue(v.getOldValue()), summarizeChangeValue(v.getNewValue()), v.getChangeType(), v.getOperatorId(), v.getCreateTime())).toList()); }

    public Map<Long, EmployeeSummary> batchSummaries(Collection<Long> ids, LocalDateTime at) {
        if (ids.size() > 500) throw new BusinessException(EmployeeErrorCode.ENUM_INVALID, "A maximum of 500 employees can be queried at once");
        LocalDateTime snapshotTime = at == null ? LocalDateTime.now() : at;
        Map<Long, EmployeeSummary> result = new HashMap<>();
        for (Employee e : employeeMapper.selectBatchIds(ids)) {
            EmployeePersonalInfo p = personalMapper.selectOne(new LambdaQueryWrapper<EmployeePersonalInfo>().eq(EmployeePersonalInfo::getEmployeeId, e.getId()));
            EmployeeWorkInfo w = workMapper.selectOne(new LambdaQueryWrapper<EmployeeWorkInfo>().eq(EmployeeWorkInfo::getEmployeeId, e.getId()));
            if (p != null && w != null) {
                WorkSnapshot work = workAt(e.getId(), w, snapshotTime.toLocalDate());
                result.put(e.getId(), new EmployeeSummary(e.getId(), e.getEmployeeNo(), p.getName(), work.departmentId(), work.positionId(), null, work.jobLevel(), statusAt(e, snapshotTime), e.getHireDate(), e.getVersion() == null ? null : e.getVersion().longValue()));
            }
        }
        return result;
    }

    public EmployeeLifecycleSnapshot lifecycleSnapshot(Long id) { Employee e = required(id); EmployeePersonalInfo p = personalMapper.selectOne(new LambdaQueryWrapper<EmployeePersonalInfo>().eq(EmployeePersonalInfo::getEmployeeId, id)); EmployeeWorkInfo w = workMapper.selectOne(new LambdaQueryWrapper<EmployeeWorkInfo>().eq(EmployeeWorkInfo::getEmployeeId, id)); EmployeeSalaryInfo s = salaryMapper.selectOne(new LambdaQueryWrapper<EmployeeSalaryInfo>().eq(EmployeeSalaryInfo::getEmployeeId, id).isNull(EmployeeSalaryInfo::getEffectiveEndDate).orderByDesc(EmployeeSalaryInfo::getEffectiveStartDate).last("LIMIT 1")); var relation = relationQueryService.current(id); return new EmployeeLifecycleSnapshot(id, e.getEmployeeNo(), e.getStatus(), e.getVersion(), w.getDepartmentId(), w.getPositionId(), w.getJobLevel(), w.getDirectReportId(), w.getWorkLocation(), w.getVersion(), relation.relationVersion(), e.getHireDate(), s == null ? null : s.getBaseSalary(), p == null ? null : p.getPhone(), p == null ? null : p.getEmail()); }
    public List<ProbationEmployeeCandidateVO> probationCandidates() { return employeeMapper.selectList(new LambdaQueryWrapper<Employee>().eq(Employee::getStatus, 1).orderByAsc(Employee::getEmployeeNo)).stream().map(employee -> { EmployeePersonalInfo personal = personalMapper.selectOne(new LambdaQueryWrapper<EmployeePersonalInfo>().eq(EmployeePersonalInfo::getEmployeeId, employee.getId())); EmployeeWorkInfo work = workMapper.selectOne(new LambdaQueryWrapper<EmployeeWorkInfo>().eq(EmployeeWorkInfo::getEmployeeId, employee.getId())); return personal == null || work == null ? null : new ProbationEmployeeCandidateVO(employee.getId(), employee.getEmployeeNo(), personal.getName(), work.getDepartmentId(), work.getPositionId(), work.getJobLevel(), employee.getHireDate()); }).filter(Objects::nonNull).toList(); }
    public List<AttendanceEmployeeCandidateVO> activeEmployeeCandidates(String keyword, long limit) { if (limit < 1 || limit > 200) throw new BusinessException(EmployeeErrorCode.ENUM_INVALID, "Candidate limit must be between 1 and 200"); String normalized = keyword == null ? "" : keyword.trim().toLowerCase(); return employeeMapper.selectList(new LambdaQueryWrapper<Employee>().in(Employee::getStatus, List.of(1, 2)).orderByAsc(Employee::getEmployeeNo)).stream().map(employee -> { EmployeePersonalInfo personal = personalMapper.selectOne(new LambdaQueryWrapper<EmployeePersonalInfo>().eq(EmployeePersonalInfo::getEmployeeId, employee.getId())); EmployeeWorkInfo work = workMapper.selectOne(new LambdaQueryWrapper<EmployeeWorkInfo>().eq(EmployeeWorkInfo::getEmployeeId, employee.getId())); if (personal == null || work == null || (!normalized.isEmpty() && !employee.getEmployeeNo().toLowerCase().contains(normalized) && !personal.getName().toLowerCase().contains(normalized))) return null; return new AttendanceEmployeeCandidateVO(employee.getId(), employee.getEmployeeNo(), personal.getName(), work.getDepartmentId(), null, employee.getStatus()); }).filter(Objects::nonNull).limit(limit).toList(); }
    public boolean hasActiveEmployeeInDepartment(Long departmentId, Long excludedEmployeeId) { if (departmentId == null) return false; return workMapper.selectList(new LambdaQueryWrapper<EmployeeWorkInfo>().eq(EmployeeWorkInfo::getDepartmentId, departmentId)).stream().map(EmployeeWorkInfo::getEmployeeId).filter(id -> !Objects.equals(id, excludedEmployeeId)).map(employeeMapper::selectById).filter(Objects::nonNull).anyMatch(employee -> employee.getStatus() == 1 || employee.getStatus() == 2); }
    public boolean phoneExists(String phone) { return personalMapper.selectCount(new LambdaQueryWrapper<EmployeePersonalInfo>().eq(EmployeePersonalInfo::getPhone, phone)) > 0; }
    public PageResult<AttendanceEmployeeCandidateVO> attendanceCandidates(String keyword, List<Long> departmentIds, long page, long pageSize) { EmployeePageVO result = page(new EmployeeListQuery(keyword, departmentIds, null, List.of(1, 2, 3), null, null, null, page, pageSize, "name", "ASC")); return new PageResult<>(result.total(), result.page(), result.pageSize(), result.records().stream().map(item -> new AttendanceEmployeeCandidateVO(item.getId(), item.getEmployeeNo(), item.getName(), item.getDepartmentId(), item.getDepartmentName(), item.getStatus())).toList()); }
    public ManagedDepartmentScopeVO managedDepartmentScope() { EmployeeAccessContext access = accessGateway.resolve("emp:detail:view", null); require(access); return new ManagedDepartmentScopeVO(access.all(), access.departmentIds() == null ? Set.of() : Set.copyOf(access.departmentIds())); }
    public List<SalaryProfileVO> batchSalaryProfiles(SalaryProfileBatchQuery q) { if (q.effectiveDate().isBefore(LocalDate.now())) throw new BusinessException(EmployeeErrorCode.EFFECTIVE_DATE_INVALID, "Only current and future salary profiles can be queried"); List<EmployeeSalaryInfo> rows = salaryMapper.selectList(new LambdaQueryWrapper<EmployeeSalaryInfo>().in(EmployeeSalaryInfo::getEmployeeId, q.employeeIds()).le(EmployeeSalaryInfo::getEffectiveStartDate, q.effectiveDate()).and(x -> x.isNull(EmployeeSalaryInfo::getEffectiveEndDate).or().ge(EmployeeSalaryInfo::getEffectiveEndDate, q.effectiveDate()))); Map<Long, EmployeeSalaryInfo> map = rows.stream().collect(Collectors.toMap(EmployeeSalaryInfo::getEmployeeId, v -> v, (a, b) -> a)); return q.employeeIds().stream().map(id -> { var s = map.get(id); return s == null ? new SalaryProfileVO(id, false, "No active salary profile exists at the specified date", null, null, null, null, null, null, null, null, null, null, null) : new SalaryProfileVO(id, true, null, s.getSalaryAccountId(), s.getBaseSalary(), s.getPositionAllowance(), s.getPerformanceBase(), s.getProbationRatio(), s.getSocialSecurityBase(), s.getSocialSecurityRate(), s.getHousingFundBase(), s.getHousingFundRate(), s.getEffectiveStartDate(), s.getEffectiveEndDate()); }).toList(); }

    private Employee required(Long id) { Employee e = employeeMapper.selectById(id); if (e == null) throw new BusinessException(EmployeeErrorCode.NOT_FOUND, "Employee does not exist"); return e; }
    private WorkSnapshot workAt(Long employeeId, EmployeeWorkInfo current, LocalDate at) { List<EmployeeWorkHistory> future = workHistoryMapper.selectList(new LambdaQueryWrapper<EmployeeWorkHistory>().eq(EmployeeWorkHistory::getEmployeeId, employeeId).gt(EmployeeWorkHistory::getEffectiveDate, at).orderByAsc(EmployeeWorkHistory::getEffectiveDate, EmployeeWorkHistory::getCreateTime)); if (future.isEmpty()) return new WorkSnapshot(current.getDepartmentId(), current.getPositionId(), current.getJobLevel()); EmployeeWorkHistory next = future.getFirst(); return new WorkSnapshot(next.getOldDeptId(), next.getOldPositionId(), next.getOldJobLevel()); }
    private String statusAt(Employee current, LocalDateTime at) { EmployeeChangeLog next = changeMapper.selectOne(new LambdaQueryWrapper<EmployeeChangeLog>().eq(EmployeeChangeLog::getEmployeeId, current.getId()).eq(EmployeeChangeLog::getFieldName, "status").gt(EmployeeChangeLog::getCreateTime, at).orderByAsc(EmployeeChangeLog::getCreateTime).last("LIMIT 1")); int status = next == null ? current.getStatus() : Integer.parseInt(next.getOldValue()); return com.flowora.hr.modules.employee.enums.EmployeeStatus.of(status).name(); }
    private void require(EmployeeAccessContext a) { if (a == null || !a.allowed()) throw new BusinessException(EmployeeErrorCode.ACCESS_FORBIDDEN, "Access to employee records is denied"); }
    private String summarizeChangeValue(String value) { return value == null ? null : "[REDACTED]"; }
    private boolean canView(EmployeeAccessContext access, String field) { return access.sensitiveView() || (access.viewableFields() != null && access.viewableFields().contains(field)); }
    private List<Long> scopeDepartments(List<Long> requested, EmployeeAccessContext a) { if (a.all() || a.selfEmployeeId() != null) return requested; Set<Long> s = new HashSet<>(a.departmentIds() == null ? Set.of() : a.departmentIds()); if (requested != null && !requested.isEmpty()) s.retainAll(requested); return s.isEmpty() ? List.of(-1L) : new ArrayList<>(s); }
    private FieldPermissionsVO permissions(EmployeeAccessContext a) { Set<String> view = a.viewableFields() == null ? Set.of() : a.viewableFields(); Set<String> edit = a.editableFields() == null ? Set.of() : a.editableFields(); Set<String> flow = new HashSet<>(FLOW); flow.retainAll(view); Set<String> read = new HashSet<>(view); read.removeAll(edit); return new FieldPermissionsVO(view, edit, read, flow); }
    private record WorkSnapshot(Long departmentId, Long positionId, String jobLevel) { }
}

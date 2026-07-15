package com.flowora.hr.modules.salary.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.attendance.dto.ConfirmedMonthlySummary;
import com.flowora.hr.modules.attendance.dto.ConfirmedMonthlySummaryQuery;
import com.flowora.hr.modules.attendance.service.AttendanceMonthlyLockService;
import com.flowora.hr.modules.attendance.service.AttendanceMonthlySummaryQueryService;
import com.flowora.hr.modules.salary.dto.SalaryCalculationCommand;
import com.flowora.hr.modules.salary.dto.SalaryEmployeeCalculationResult;
import com.flowora.hr.modules.salary.entity.Payslip;
import com.flowora.hr.modules.salary.entity.SalaryAdjustment;
import com.flowora.hr.modules.salary.entity.SalaryBatch;
import com.flowora.hr.modules.salary.entity.SalaryBatchMember;
import com.flowora.hr.modules.salary.entity.SalaryCalculationAttempt;
import com.flowora.hr.modules.salary.entity.SalaryDetail;
import com.flowora.hr.modules.salary.entity.SalaryItem;
import com.flowora.hr.modules.salary.entity.SalaryProfileSnapshot;
import com.flowora.hr.modules.salary.entity.SalaryTaxAccumulationContribution;
import com.flowora.hr.modules.salary.entity.TaxAccumulation;
import com.flowora.hr.modules.salary.integration.EmployeeSalaryProfileQuery;
import com.flowora.hr.modules.salary.integration.EmployeeSalaryProfileQueryService;
import com.flowora.hr.modules.salary.integration.EmployeeSalaryProfileSource;
import com.flowora.hr.modules.salary.integration.SalaryNotificationGateway;
import com.flowora.hr.modules.salary.mapper.PayslipMapper;
import com.flowora.hr.modules.salary.mapper.SalaryAdjustmentMapper;
import com.flowora.hr.modules.salary.mapper.SalaryBatchMapper;
import com.flowora.hr.modules.salary.mapper.SalaryBatchMemberMapper;
import com.flowora.hr.modules.salary.mapper.SalaryCalculationAttemptMapper;
import com.flowora.hr.modules.salary.mapper.SalaryDetailMapper;
import com.flowora.hr.modules.salary.mapper.SalaryItemMapper;
import com.flowora.hr.modules.salary.mapper.SalaryProfileSnapshotMapper;
import com.flowora.hr.modules.salary.mapper.SalaryTaxAccumulationContributionMapper;
import com.flowora.hr.modules.salary.mapper.TaxAccumulationMapper;
import com.flowora.hr.modules.salary.service.SalaryBatchCalculationLock;
import com.flowora.hr.modules.salary.service.SalaryBatchStateMachine;
import com.flowora.hr.modules.salary.service.SalaryCalculationRetryPolicy;
import com.flowora.hr.modules.salary.service.SalaryCalculationService;
import com.flowora.hr.modules.salary.service.SalaryEmployeeCalculator;
import com.flowora.hr.modules.salary.service.SalaryProfileSnapshotService;
import com.flowora.hr.modules.salary.service.SalaryTechnicalException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class SalaryCalculationServiceImpl implements SalaryCalculationService {
    private static final Logger LOG = LoggerFactory.getLogger(SalaryCalculationServiceImpl.class);
    private static final Set<String> TRIGGERS = Set.of("MANUAL", "AUTO");
    private static final int PROFILE_QUERY_CHUNK_SIZE = 500;

    private final SalaryBatchMapper batchMapper;
    private final SalaryBatchMemberMapper memberMapper;
    private final SalaryCalculationAttemptMapper attemptMapper;
    private final SalaryProfileSnapshotMapper snapshotMapper;
    private final SalaryItemMapper itemMapper;
    private final SalaryAdjustmentMapper adjustmentMapper;
    private final SalaryDetailMapper detailMapper;
    private final PayslipMapper payslipMapper;
    private final TaxAccumulationMapper taxMapper;
    private final SalaryTaxAccumulationContributionMapper contributionMapper;
    private final ObjectProvider<EmployeeSalaryProfileQueryService> profileQueryProvider;
    private final ObjectProvider<SalaryNotificationGateway> notificationGatewayProvider;
    private final SalaryProfileSnapshotService snapshotService;
    private final AttendanceMonthlySummaryQueryService attendanceQueryService;
    private final AttendanceMonthlyLockService attendanceLockService;
    private final SalaryEmployeeCalculator employeeCalculator;
    private final SalaryBatchStateMachine stateMachine;
    private final SalaryCalculationRetryPolicy retryPolicy;
    private final SalaryBatchCalculationLock calculationLock;
    private final TransactionTemplate transactionTemplate;

    public SalaryCalculationServiceImpl(SalaryBatchMapper batchMapper,
                                        SalaryBatchMemberMapper memberMapper,
                                        SalaryCalculationAttemptMapper attemptMapper,
                                        SalaryProfileSnapshotMapper snapshotMapper,
                                        SalaryItemMapper itemMapper,
                                        SalaryAdjustmentMapper adjustmentMapper,
                                        SalaryDetailMapper detailMapper,
                                        PayslipMapper payslipMapper,
                                        TaxAccumulationMapper taxMapper,
                                        SalaryTaxAccumulationContributionMapper contributionMapper,
                                        ObjectProvider<EmployeeSalaryProfileQueryService> profileQueryProvider,
                                        ObjectProvider<SalaryNotificationGateway> notificationGatewayProvider,
                                        SalaryProfileSnapshotService snapshotService,
                                        AttendanceMonthlySummaryQueryService attendanceQueryService,
                                        AttendanceMonthlyLockService attendanceLockService,
                                        SalaryEmployeeCalculator employeeCalculator,
                                        SalaryBatchStateMachine stateMachine,
                                        SalaryCalculationRetryPolicy retryPolicy,
                                        SalaryBatchCalculationLock calculationLock,
                                        PlatformTransactionManager transactionManager) {
        this.batchMapper = batchMapper;
        this.memberMapper = memberMapper;
        this.attemptMapper = attemptMapper;
        this.snapshotMapper = snapshotMapper;
        this.itemMapper = itemMapper;
        this.adjustmentMapper = adjustmentMapper;
        this.detailMapper = detailMapper;
        this.payslipMapper = payslipMapper;
        this.taxMapper = taxMapper;
        this.contributionMapper = contributionMapper;
        this.profileQueryProvider = profileQueryProvider;
        this.notificationGatewayProvider = notificationGatewayProvider;
        this.snapshotService = snapshotService;
        this.attendanceQueryService = attendanceQueryService;
        this.attendanceLockService = attendanceLockService;
        this.employeeCalculator = employeeCalculator;
        this.stateMachine = stateMachine;
        this.retryPolicy = retryPolicy;
        this.calculationLock = calculationLock;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    @Override
    public SalaryBatch calculate(SalaryCalculationCommand command) {
        validateCommand(command);
        String token = calculationLock.acquire(command.batchId());
        CalculationContext context = null;
        List<Long> attendanceLocks = new ArrayList<>();
        try {
            context = transactionTemplate.execute(status -> startAttempt(command));
            CalculationData data = prepareData(context, command);
            for (Long employeeId : context.employeeIds()) {
                attendanceLockService.lock(employeeId, context.month().toString(), context.batch().getId(),
                        operationRequestId(command.requestId(), "LOCK", employeeId));
                attendanceLocks.add(employeeId);
            }
            List<SalaryEmployeeCalculationResult> results = calculateEmployees(context, data);
            CalculationContext completedContext = context;
            CalculationData completedData = data;
            return transactionTemplate.execute(status -> persistSuccess(completedContext, completedData, results));
        } catch (RuntimeException exception) {
            if (context != null) {
                if (exception instanceof BusinessException) {
                    releaseAttendanceLocks(context, attendanceLocks, command.requestId(), exception);
                }
                CalculationContext failedContext = context;
                try {
                    Boolean blocked = transactionTemplate.execute(
                            status -> persistFailure(failedContext, command, exception));
                    if (Boolean.TRUE.equals(blocked)) notifyBlocked(failedContext.batch(), command.requestId());
                } catch (RuntimeException failurePersistenceException) {
                    exception.addSuppressed(failurePersistenceException);
                }
            }
            throw exception;
        } finally {
            try {
                calculationLock.release(command.batchId(), token);
            } catch (RuntimeException unlockException) {
                LOG.warn("薪资批次分布式锁释放失败，等待 TTL 自动释放，batchId={}, failureType={}",
                        command.batchId(), unlockException.getClass().getSimpleName());
            }
        }
    }

    private CalculationContext startAttempt(SalaryCalculationCommand command) {
        SalaryBatch batch = batchMapper.selectById(command.batchId());
        if (batch == null) throw business("薪资批次不存在");
        if ("MANUAL".equals(command.triggerType()) && !Objects.equals(batch.getVersion(), command.expectedVersion())) {
            throw new BusinessException(2_08_004, "薪资批次版本冲突");
        }
        String event;
        if ("DRAFT".equals(batch.getStatus())) {
            event = "START_CALCULATION";
        } else if (Set.of("FAILED", "BLOCKED", "REJECTED").contains(batch.getStatus())
                && "MANUAL".equals(command.triggerType())) {
            if (Set.of("FAILED", "BLOCKED").contains(batch.getStatus())
                    && (command.handlingRemark() == null || command.handlingRemark().isBlank())) {
                throw business("失败或阻断批次手动恢复时必须填写处理说明");
            }
            event = "MANUAL_RECOVER";
            if (Set.of("FAILED", "BLOCKED").contains(batch.getStatus())) batch.setRetryCount(0);
        } else if ("RETRYING".equals(batch.getStatus()) && "AUTO".equals(command.triggerType())) {
            event = "RETRY_DUE";
        } else {
            throw business("当前薪资批次状态或触发方式不允许计算");
        }
        batch.setStatus(stateMachine.transition(batch.getStatus(), event));
        batch.setLastFailureType(null);
        batch.setLastFailureMessage(null);
        batch.setNextRetryTime(null);
        batch.setBlockedTime(null);
        if (batchMapper.updateById(batch) != 1) {
            throw new BusinessException(2_08_004, "薪资批次版本冲突");
        }

        List<Long> employeeIds = memberMapper.selectList(new LambdaQueryWrapper<SalaryBatchMember>()
                        .eq(SalaryBatchMember::getBatchId, batch.getId())
                        .orderByAsc(SalaryBatchMember::getEmployeeId))
                .stream().map(SalaryBatchMember::getEmployeeId).toList();
        if (employeeIds.isEmpty() || new HashSet<>(employeeIds).size() != employeeIds.size()) {
            throw business("薪资批次员工范围为空或重复");
        }
        int attemptNo = attemptMapper.selectList(new LambdaQueryWrapper<SalaryCalculationAttempt>()
                        .eq(SalaryCalculationAttempt::getBatchId, batch.getId()))
                .stream().map(SalaryCalculationAttempt::getAttemptNo).filter(Objects::nonNull)
                .max(Integer::compareTo).orElse(0) + 1;
        SalaryCalculationAttempt attempt = new SalaryCalculationAttempt();
        attempt.setBatchId(batch.getId());
        attempt.setAttemptNo(attemptNo);
        attempt.setTriggerType(command.triggerType());
        attempt.setStatus("RUNNING");
        attempt.setHandlingRemark(blankToNull(command.handlingRemark()));
        attempt.setStartedTime(LocalDateTime.now());
        attempt.setOperatorId(command.operatorId());
        attempt.setCreateTime(LocalDateTime.now());
        attemptMapper.insert(attempt);
        return new CalculationContext(batch, attempt, YearMonth.parse(batch.getSalaryMonth()), employeeIds);
    }

    private CalculationData prepareData(CalculationContext context, SalaryCalculationCommand command) {
        EmployeeSalaryProfileQueryService profileQueryService = profileQueryProvider.getIfAvailable();
        if (profileQueryService == null) {
            throw new SalaryTechnicalException("员工档案模块的薪资档案查询契约尚未装配");
        }
        ensurePriorPayrollFinalized(context);
        List<SalaryProfileSnapshot> oldSnapshots = snapshotMapper.selectList(
                new LambdaQueryWrapper<SalaryProfileSnapshot>().eq(SalaryProfileSnapshot::getBatchId,
                        context.batch().getId()));
        Map<Long, SalaryProfileSnapshot> oldSnapshotByEmployee = uniqueIndex(oldSnapshots,
                SalaryProfileSnapshot::getEmployeeId, "历史薪资档案快照重复");
        List<Payslip> existingPayslips = payslipMapper.selectList(new LambdaQueryWrapper<Payslip>()
                .in(Payslip::getEmployeeId, context.employeeIds())
                .eq(Payslip::getSalaryMonth, context.month().toString()));
        Map<Long, Payslip> payslipByEmployee = uniqueIndex(existingPayslips, Payslip::getEmployeeId,
                "同一员工薪资月份存在重复工资条");
        if (existingPayslips.stream().anyMatch(item -> !Objects.equals(item.getBatchId(), context.batch().getId()))) {
            throw business("批次员工在该薪资月份已存在其他批次工资条");
        }
        Map<Long, BigDecimal> previousNetByEmployee = previousFormalNet(context);
        List<TaxAccumulation> accumulations = taxMapper.selectList(new LambdaQueryWrapper<TaxAccumulation>()
                .in(TaxAccumulation::getEmployeeId, context.employeeIds())
                .eq(TaxAccumulation::getTaxYear, context.month().getYear()));
        Map<Long, TaxAccumulation> accumulationByEmployee = uniqueIndex(accumulations,
                TaxAccumulation::getEmployeeId, "员工年度个税累计记录重复");
        Map<Long, SalaryTaxAccumulationContribution> existingContributionByEmployee = uniqueIndex(
                contributionMapper.selectList(new LambdaQueryWrapper<SalaryTaxAccumulationContribution>()
                        .eq(SalaryTaxAccumulationContribution::getBatchId, context.batch().getId())),
                SalaryTaxAccumulationContribution::getEmployeeId, "薪资批次个税贡献记录重复");

        List<EmployeeSalaryProfileSource> sources = querySalaryProfiles(
                profileQueryService, context, command.requestId());
        List<SalaryProfileSnapshot> snapshots = snapshotService.build(context.batch().getId(),
                context.employeeIds(), context.month(), sources);
        Map<Long, SalaryProfileSnapshot> snapshotByEmployee = uniqueIndex(snapshots,
                SalaryProfileSnapshot::getEmployeeId, "员工薪资档案快照重复");

        ConfirmedMonthlySummaryQuery attendanceQuery = new ConfirmedMonthlySummaryQuery();
        attendanceQuery.setEmployeeIds(context.employeeIds());
        attendanceQuery.setSummaryMonth(context.month().toString());
        List<ConfirmedMonthlySummary> attendanceSources = attendanceQueryService.queryConfirmed(attendanceQuery);
        Map<Long, ConfirmedMonthlySummary> attendanceByEmployee = uniqueIndex(attendanceSources,
                ConfirmedMonthlySummary::getEmployeeId, "员工考勤月报查询结果重复");
        if (!attendanceByEmployee.keySet().containsAll(context.employeeIds())) {
            throw business("批次员工缺少已确认考勤月报");
        }

        Set<Long> accountIds = snapshots.stream().map(SalaryProfileSnapshot::getAccountId)
                .collect(Collectors.toSet());
        List<SalaryItem> items = itemMapper.selectList(new LambdaQueryWrapper<SalaryItem>()
                .in(SalaryItem::getAccountId, accountIds)
                .eq(SalaryItem::getStatus, "ENABLED")
                .orderByAsc(SalaryItem::getAccountId, SalaryItem::getSortOrder));
        Map<Long, List<SalaryItem>> itemsByAccount = items.stream()
                .collect(Collectors.groupingBy(SalaryItem::getAccountId));
        List<SalaryAdjustment> adjustments = adjustmentMapper.selectList(new LambdaQueryWrapper<SalaryAdjustment>()
                .eq(SalaryAdjustment::getBatchId, context.batch().getId())
                .orderByAsc(SalaryAdjustment::getCreateTime, SalaryAdjustment::getId));
        Map<Long, List<SalaryAdjustment>> adjustmentsByEmployee = adjustments.stream()
                .collect(Collectors.groupingBy(SalaryAdjustment::getEmployeeId));

        Map<Long, TaxAccumulation> baselines = new HashMap<>();
        for (Long employeeId : context.employeeIds()) {
            baselines.put(employeeId, baseline(employeeId, context.month(), accumulationByEmployee.get(employeeId),
                    payslipByEmployee.get(employeeId), oldSnapshotByEmployee.get(employeeId),
                    existingContributionByEmployee.get(employeeId)));
        }
        return new CalculationData(snapshotByEmployee, attendanceByEmployee, itemsByAccount,
                adjustmentsByEmployee, baselines, previousNetByEmployee);
    }

    private List<EmployeeSalaryProfileSource> querySalaryProfiles(
            EmployeeSalaryProfileQueryService service, CalculationContext context, String requestId) {
        List<EmployeeSalaryProfileSource> result = new ArrayList<>();
        try {
            for (int start = 0; start < context.employeeIds().size(); start += PROFILE_QUERY_CHUNK_SIZE) {
                int chunkIndex = start / PROFILE_QUERY_CHUNK_SIZE;
                List<Long> chunk = context.employeeIds().subList(
                        start, Math.min(start + PROFILE_QUERY_CHUNK_SIZE, context.employeeIds().size()));
                String chunkRequestId = UUID.nameUUIDFromBytes((requestId + ":PROFILE:" + chunkIndex)
                        .getBytes(StandardCharsets.UTF_8)).toString();
                List<EmployeeSalaryProfileSource> sources = service.query(new EmployeeSalaryProfileQuery(
                        chunk, context.month().toString(), context.month().atEndOfMonth(), chunkRequestId));
                if (sources != null) result.addAll(sources);
            }
            return result;
        } catch (BusinessException exception) {
            throw exception;
        } catch (RuntimeException exception) {
            throw new SalaryTechnicalException("员工薪资档案查询失败", exception);
        }
    }

    private void ensurePriorPayrollFinalized(CalculationContext context) {
        List<Payslip> priorPayslips = payslipMapper.selectList(new LambdaQueryWrapper<Payslip>()
                .in(Payslip::getEmployeeId, context.employeeIds())
                .ge(Payslip::getSalaryMonth, context.month().getYear() + "-01")
                .lt(Payslip::getSalaryMonth, context.month().toString()));
        if (priorPayslips.isEmpty()) return;
        Set<Long> batchIds = priorPayslips.stream().map(Payslip::getBatchId).collect(Collectors.toSet());
        Map<Long, String> statuses = batchMapper.selectList(new LambdaQueryWrapper<SalaryBatch>()
                        .in(SalaryBatch::getId, batchIds))
                .stream().collect(Collectors.toMap(SalaryBatch::getId, SalaryBatch::getStatus));
        Set<String> finalized = Set.of("APPROVED", "PUBLISHED", "PAID", "LOCKED");
        boolean unfinished = priorPayslips.stream().anyMatch(payslip ->
                !finalized.contains(statuses.get(payslip.getBatchId())));
        if (unfinished) {
            throw business("员工存在更早月份未完成的薪资批次，不能计算后续月份");
        }
    }

    private List<SalaryEmployeeCalculationResult> calculateEmployees(CalculationContext context,
                                                                      CalculationData data) {
        List<SalaryEmployeeCalculationResult> results = new ArrayList<>();
        for (Long employeeId : context.employeeIds()) {
            SalaryProfileSnapshot profile = data.snapshots().get(employeeId);
            SalaryEmployeeCalculationResult result = employeeCalculator.calculate(context.batch().getId(), context.month(), profile,
                    data.attendance().get(employeeId), data.itemsByAccount()
                            .getOrDefault(profile.getAccountId(), List.of()),
                    data.adjustments().getOrDefault(employeeId, List.of()), data.taxBaselines().get(employeeId));
            applyNetChangeWarning(result.payslip(), data.previousNetByEmployee().get(employeeId));
            results.add(result);
        }
        return results;
    }

    private SalaryBatch persistSuccess(CalculationContext context, CalculationData data,
                                       List<SalaryEmployeeCalculationResult> results) {
        snapshotMapper.delete(new LambdaQueryWrapper<SalaryProfileSnapshot>()
                .eq(SalaryProfileSnapshot::getBatchId, context.batch().getId()));
        context.employeeIds().stream().map(data.snapshots()::get).forEach(snapshotMapper::insert);
        detailMapper.delete(new LambdaQueryWrapper<SalaryDetail>()
                .eq(SalaryDetail::getBatchId, context.batch().getId()));
        contributionMapper.delete(new LambdaQueryWrapper<SalaryTaxAccumulationContribution>()
                .eq(SalaryTaxAccumulationContribution::getBatchId, context.batch().getId()));
        BigDecimal gross = BigDecimal.ZERO;
        BigDecimal deduction = BigDecimal.ZERO;
        BigDecimal tax = BigDecimal.ZERO;
        BigDecimal net = BigDecimal.ZERO;
        for (SalaryEmployeeCalculationResult result : results) {
            result.details().forEach(detailMapper::insert);
            upsertPayslip(result.payslip());
            contributionMapper.insert(taxContribution(context.batch().getId(),
                    data.taxBaselines().get(result.payslip().getEmployeeId()), result.taxAccumulation()));
            upsertTax(result.taxAccumulation());
            gross = gross.add(result.payslip().getGrossSalary());
            deduction = deduction.add(result.payslip().getDeductionAmount());
            tax = tax.add(result.payslip().getTaxAmount());
            net = net.add(result.payslip().getNetSalary());
        }
        SalaryBatch current = batchMapper.selectById(context.batch().getId());
        if (current == null || !"CALCULATING".equals(current.getStatus())) {
            throw new BusinessException(2_08_004, "薪资批次计算状态已变化");
        }
        current.setStatus(stateMachine.transition(current.getStatus(), "CALCULATION_SUCCESS"));
        current.setTotalGrossSalary(money(gross));
        current.setTotalDeduction(money(deduction));
        current.setTotalTax(money(tax));
        current.setTotalNetSalary(money(net));
        current.setCalculateTime(LocalDateTime.now());
        current.setLastFailureType(null);
        current.setLastFailureMessage(null);
        current.setNextRetryTime(null);
        current.setBlockedTime(null);
        if (batchMapper.updateById(current) != 1) {
            throw new BusinessException(2_08_004, "薪资批次版本冲突");
        }
        SalaryCalculationAttempt attempt = attemptMapper.selectById(context.attempt().getId());
        attempt.setStatus("SUCCEEDED");
        attempt.setFinishedTime(LocalDateTime.now());
        attemptMapper.updateById(attempt);
        return current;
    }

    private void upsertPayslip(Payslip calculated) {
        Payslip existing = payslipMapper.selectOne(new LambdaQueryWrapper<Payslip>()
                .eq(Payslip::getEmployeeId, calculated.getEmployeeId())
                .eq(Payslip::getSalaryMonth, calculated.getSalaryMonth()));
        if (existing == null) {
            try {
                payslipMapper.insert(calculated);
            } catch (DuplicateKeyException exception) {
                throw business("同一员工薪资月份工资条并发冲突");
            }
            return;
        }
        if (!Objects.equals(existing.getBatchId(), calculated.getBatchId())) {
            throw business("同一员工薪资月份已存在其他批次工资条");
        }
        existing.setGrossSalary(calculated.getGrossSalary());
        existing.setDeductionAmount(calculated.getDeductionAmount());
        existing.setTaxAmount(calculated.getTaxAmount());
        existing.setNetSalary(calculated.getNetSalary());
        existing.setCalculationStatus(calculated.getCalculationStatus());
        existing.setAnomalyMessage(calculated.getAnomalyMessage());
        existing.setPublishStatus("DRAFT");
        existing.setFirstReadTime(null);
        payslipMapper.updateById(existing);
    }

    private void upsertTax(TaxAccumulation calculated) {
        if (calculated.getId() == null) {
            try {
                taxMapper.insert(calculated);
            } catch (DuplicateKeyException exception) {
                throw new SalaryTechnicalException("员工个税累计记录并发创建，请重试", exception);
            }
        } else if (taxMapper.updateById(calculated) != 1) {
            throw new SalaryTechnicalException("员工个税累计记录版本冲突，请重试");
        }
    }

    private SalaryTaxAccumulationContribution taxContribution(Long batchId, TaxAccumulation before,
                                                               TaxAccumulation after) {
        if (before == null || after == null || !Objects.equals(before.getEmployeeId(), after.getEmployeeId())
                || !Objects.equals(before.getTaxYear(), after.getTaxYear())) {
            throw business("薪资批次个税贡献快照不完整");
        }
        SalaryTaxAccumulationContribution value = new SalaryTaxAccumulationContribution();
        value.setBatchId(batchId);
        value.setEmployeeId(after.getEmployeeId());
        value.setTaxYear(after.getTaxYear());
        value.setBeforeAccumulatedIncome(this.value(before.getAccumulatedIncome()));
        value.setBeforeAccumulatedDeduction(this.value(before.getAccumulatedDeduction()));
        value.setBeforeAccumulatedSpecialDeduction(this.value(before.getAccumulatedSpecialDeduction()));
        value.setBeforeAccumulatedTaxableIncome(this.value(before.getAccumulatedTaxableIncome()));
        value.setBeforeAccumulatedTax(this.value(before.getAccumulatedTax()));
        value.setBeforeAccumulatedPaidTax(this.value(before.getAccumulatedPaidTax()));
        value.setAfterAccumulatedIncome(this.value(after.getAccumulatedIncome()));
        value.setAfterAccumulatedDeduction(this.value(after.getAccumulatedDeduction()));
        value.setAfterAccumulatedSpecialDeduction(this.value(after.getAccumulatedSpecialDeduction()));
        value.setAfterAccumulatedTaxableIncome(this.value(after.getAccumulatedTaxableIncome()));
        value.setAfterAccumulatedTax(this.value(after.getAccumulatedTax()));
        value.setAfterAccumulatedPaidTax(this.value(after.getAccumulatedPaidTax()));
        value.setCreateTime(LocalDateTime.now());
        value.setUpdateTime(value.getCreateTime());
        return value;
    }

    private boolean persistFailure(CalculationContext context, SalaryCalculationCommand command,
                                   RuntimeException exception) {
        SalaryBatch batch = batchMapper.selectById(context.batch().getId());
        if (batch == null || !"CALCULATING".equals(batch.getStatus())) return false;
        boolean businessFailure = exception instanceof BusinessException;
        SalaryCalculationRetryPolicy.RetryDecision decision = businessFailure
                ? retryPolicy.businessFailure(orZero(batch.getRetryCount()))
                : retryPolicy.technicalFailure(orZero(batch.getRetryCount()),
                "AUTO".equals(command.triggerType()), LocalDateTime.now());
        batch.setStatus(decision.status());
        batch.setRetryCount(decision.retryCount());
        batch.setNextRetryTime(decision.nextRetryTime());
        batch.setLastFailureType(businessFailure ? "BUSINESS" : "TECHNICAL");
        batch.setLastFailureMessage(truncate(exception.getMessage(), 500));
        batch.setBlockedTime("BLOCKED".equals(decision.status()) ? LocalDateTime.now() : null);
        batchMapper.updateById(batch);
        SalaryCalculationAttempt attempt = attemptMapper.selectById(context.attempt().getId());
        if (attempt != null) {
            attempt.setStatus("FAILED");
            attempt.setFailureType(businessFailure ? "BUSINESS" : "TECHNICAL");
            attempt.setErrorCode(exception instanceof BusinessException business
                    ? String.valueOf(business.getCode()) : exception.getClass().getSimpleName());
            attempt.setErrorMessage(truncate(exception.getMessage(), 500));
            attempt.setFinishedTime(LocalDateTime.now());
            attemptMapper.updateById(attempt);
        }
        return "BLOCKED".equals(decision.status());
    }

    private void notifyBlocked(SalaryBatch batch, String calculationRequestId) {
        SalaryNotificationGateway gateway = notificationGatewayProvider.getIfAvailable();
        if (gateway == null) return;
        try {
            gateway.sendToCreatorAndPermissionHolders("SALARY_BATCH_FAILED", batch.getId(), batch.getCreatorId(),
                    "salary:batch:calculate", Map.of("batchId", batch.getId(), "status", "BLOCKED"),
                    operationRequestId(calculationRequestId, "NOTIFY_BLOCKED", batch.getId()));
        } catch (RuntimeException exception) {
            LOG.warn("薪资批次阻断通知失败，batchId={}, failureType={}",
                    batch.getId(), exception.getClass().getSimpleName());
        }
    }

    private TaxAccumulation baseline(Long employeeId, YearMonth month, TaxAccumulation source,
                                     Payslip currentPayslip, SalaryProfileSnapshot oldSnapshot,
                                     SalaryTaxAccumulationContribution existingContribution) {
        if (currentPayslip != null && existingContribution != null) {
            return contributionBaseline(employeeId, month, source, existingContribution);
        }
        TaxAccumulation result = new TaxAccumulation();
        result.setEmployeeId(employeeId);
        result.setTaxYear(month.getYear());
        result.setVersion(source == null || source.getVersion() == null ? 0 : source.getVersion());
        result.setId(source == null ? null : source.getId());
        result.setAccumulatedIncome(value(source == null ? null : source.getAccumulatedIncome()));
        result.setAccumulatedDeduction(value(source == null ? null : source.getAccumulatedDeduction()));
        result.setAccumulatedSpecialDeduction(value(source == null ? null : source.getAccumulatedSpecialDeduction()));
        result.setAccumulatedTaxableIncome(value(source == null ? null : source.getAccumulatedTaxableIncome()));
        result.setAccumulatedTax(value(source == null ? null : source.getAccumulatedTax()));
        result.setAccumulatedPaidTax(value(source == null ? null : source.getAccumulatedPaidTax()));
        BigDecimal currentStandard = new BigDecimal("5000.00").multiply(BigDecimal.valueOf(month.getMonthValue()));
        if (result.getAccumulatedDeduction().compareTo(currentStandard) > 0) {
            throw business("不能在已累计后续月份个税后回算较早薪资月份");
        }
        if (currentPayslip != null) {
            if (oldSnapshot == null) throw business("重算工资条缺少原薪资档案快照");
            BigDecimal oldSpecial = value(oldSnapshot.getSocialSecurityBase())
                    .multiply(value(oldSnapshot.getSocialSecurityRate()))
                    .add(value(oldSnapshot.getHousingFundBase())
                            .multiply(value(oldSnapshot.getHousingFundRate())));
            result.setAccumulatedIncome(nonNegative(result.getAccumulatedIncome()
                    .subtract(currentPayslip.getGrossSalary())));
            result.setAccumulatedSpecialDeduction(nonNegative(result.getAccumulatedSpecialDeduction()
                    .subtract(oldSpecial)));
            result.setAccumulatedPaidTax(nonNegative(result.getAccumulatedPaidTax()
                    .subtract(currentPayslip.getTaxAmount())));
        }
        return result;
    }

    private TaxAccumulation contributionBaseline(Long employeeId, YearMonth month, TaxAccumulation source,
                                                  SalaryTaxAccumulationContribution contribution) {
        if (source == null || !Objects.equals(employeeId, contribution.getEmployeeId())
                || !Objects.equals(month.getYear(), contribution.getTaxYear())
                || !same(source.getAccumulatedIncome(), contribution.getAfterAccumulatedIncome())
                || !same(source.getAccumulatedDeduction(), contribution.getAfterAccumulatedDeduction())
                || !same(source.getAccumulatedSpecialDeduction(),
                contribution.getAfterAccumulatedSpecialDeduction())
                || !same(source.getAccumulatedTaxableIncome(), contribution.getAfterAccumulatedTaxableIncome())
                || !same(source.getAccumulatedTax(), contribution.getAfterAccumulatedTax())
                || !same(source.getAccumulatedPaidTax(), contribution.getAfterAccumulatedPaidTax())) {
            throw business("员工个税累计已被后续月份更新，不能重算较早薪资月份");
        }
        TaxAccumulation result = new TaxAccumulation();
        result.setId(source.getId());
        result.setEmployeeId(employeeId);
        result.setTaxYear(month.getYear());
        result.setAccumulatedIncome(value(contribution.getBeforeAccumulatedIncome()));
        result.setAccumulatedDeduction(value(contribution.getBeforeAccumulatedDeduction()));
        result.setAccumulatedSpecialDeduction(value(contribution.getBeforeAccumulatedSpecialDeduction()));
        result.setAccumulatedTaxableIncome(value(contribution.getBeforeAccumulatedTaxableIncome()));
        result.setAccumulatedTax(value(contribution.getBeforeAccumulatedTax()));
        result.setAccumulatedPaidTax(value(contribution.getBeforeAccumulatedPaidTax()));
        result.setVersion(source.getVersion() == null ? 0 : source.getVersion());
        return result;
    }

    private Map<Long, BigDecimal> previousFormalNet(CalculationContext context) {
        List<Payslip> payslips = payslipMapper.selectList(new LambdaQueryWrapper<Payslip>()
                .in(Payslip::getEmployeeId, context.employeeIds())
                .eq(Payslip::getSalaryMonth, context.month().minusMonths(1).toString()));
        if (payslips.isEmpty()) return Map.of();
        Set<Long> batchIds = payslips.stream().map(Payslip::getBatchId).collect(Collectors.toSet());
        Set<Long> formalBatchIds = batchMapper.selectList(new LambdaQueryWrapper<SalaryBatch>()
                        .in(SalaryBatch::getId, batchIds)
                        .in(SalaryBatch::getStatus, "APPROVED", "PUBLISHED", "PAID", "LOCKED"))
                .stream().map(SalaryBatch::getId).collect(Collectors.toSet());
        Map<Long, BigDecimal> result = new HashMap<>();
        for (Payslip payslip : payslips) {
            if (formalBatchIds.contains(payslip.getBatchId())
                    && result.putIfAbsent(payslip.getEmployeeId(), payslip.getNetSalary()) != null) {
                throw business("员工上月存在重复正式工资条");
            }
        }
        return result;
    }

    private void applyNetChangeWarning(Payslip payslip, BigDecimal previousNet) {
        if (previousNet == null || previousNet.signum() == 0) return;
        BigDecimal ratio = payslip.getNetSalary().subtract(previousNet).abs()
                .divide(previousNet.abs(), 6, RoundingMode.HALF_UP);
        if (ratio.compareTo(new BigDecimal("0.30")) <= 0) return;
        if ("NORMAL".equals(payslip.getCalculationStatus())) payslip.setCalculationStatus("WARN");
        String existing = payslip.getAnomalyMessage();
        payslip.setAnomalyMessage(existing == null || existing.isBlank()
                ? "NET_CHANGE_OVER_30_PERCENT" : existing + ",NET_CHANGE_OVER_30_PERCENT");
    }

    private void releaseAttendanceLocks(CalculationContext context, List<Long> employeeIds,
                                        String requestId, RuntimeException original) {
        for (Long employeeId : employeeIds.reversed()) {
            try {
                attendanceLockService.unlock(employeeId, context.month().toString(), context.batch().getId(),
                        operationRequestId(requestId, "UNLOCK", employeeId));
            } catch (RuntimeException unlockException) {
                original.addSuppressed(unlockException);
            }
        }
    }

    private <T> Map<Long, T> uniqueIndex(List<T> values, Function<T, Long> keyExtractor, String duplicateMessage) {
        Map<Long, T> result = new LinkedHashMap<>();
        for (T value : values == null ? List.<T>of() : values) {
            Long key = value == null ? null : keyExtractor.apply(value);
            if (key == null || result.putIfAbsent(key, value) != null) throw business(duplicateMessage);
        }
        return result;
    }

    private String operationRequestId(String requestId, String operation, Long employeeId) {
        return UUID.nameUUIDFromBytes((requestId + ':' + operation + ':' + employeeId)
                .getBytes(StandardCharsets.UTF_8)).toString();
    }

    private void validateCommand(SalaryCalculationCommand command) {
        if (command == null || command.batchId() == null || command.batchId() <= 0
                || command.requestId() == null || command.requestId().isBlank() || command.requestId().length() > 64
                || !TRIGGERS.contains(command.triggerType())
                || "MANUAL".equals(command.triggerType())
                && (command.operatorId() == null || command.expectedVersion() == null)
                || command.handlingRemark() != null && command.handlingRemark().length() > 500) {
            throw business("算薪请求参数不完整或不合法");
        }
    }

    private BigDecimal value(BigDecimal value) {
        return value == null ? BigDecimal.ZERO.setScale(2) : value;
    }

    private boolean same(BigDecimal left, BigDecimal right) {
        return value(left).compareTo(value(right)) == 0;
    }

    private BigDecimal nonNegative(BigDecimal value) {
        return value.max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal money(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    private int orZero(Integer value) {
        return value == null ? 0 : value;
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }

    private String truncate(String value, int max) {
        if (value == null) return null;
        return value.length() <= max ? value : value.substring(0, max);
    }

    private BusinessException business(String message) {
        return new BusinessException(2_08_001, message);
    }

    private record CalculationContext(SalaryBatch batch, SalaryCalculationAttempt attempt,
                                      YearMonth month, List<Long> employeeIds) {
    }

    private record CalculationData(Map<Long, SalaryProfileSnapshot> snapshots,
                                   Map<Long, ConfirmedMonthlySummary> attendance,
                                   Map<Long, List<SalaryItem>> itemsByAccount,
                                   Map<Long, List<SalaryAdjustment>> adjustments,
                                   Map<Long, TaxAccumulation> taxBaselines,
                                   Map<Long, BigDecimal> previousNetByEmployee) {
    }
}

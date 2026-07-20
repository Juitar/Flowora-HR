package com.flowora.hr.modules.salary.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.common.result.PageResult;
import com.flowora.hr.modules.salary.vo.PayslipListView;
import com.flowora.hr.modules.salary.vo.SalaryBatchDetailsView;
import com.flowora.hr.modules.salary.vo.SalaryBatchView;
import com.flowora.hr.modules.salary.vo.SalaryCalculationAttemptView;
import com.flowora.hr.modules.salary.vo.SalaryDetailView;
import com.flowora.hr.modules.salary.vo.SalaryAccountView;
import com.flowora.hr.modules.salary.vo.SalaryItemView;
import com.flowora.hr.modules.salary.vo.SalaryAdjustmentView;
import com.flowora.hr.modules.salary.vo.SalaryOverviewView;
import com.flowora.hr.modules.salary.entity.Payslip;
import com.flowora.hr.modules.salary.entity.SalaryAccount;
import com.flowora.hr.modules.salary.entity.SalaryBatch;
import com.flowora.hr.modules.salary.entity.SalaryItem;
import com.flowora.hr.modules.salary.entity.SalaryAdjustment;
import com.flowora.hr.modules.salary.entity.SalaryBatchMember;
import com.flowora.hr.modules.salary.entity.SalaryCalculationAttempt;
import com.flowora.hr.modules.salary.entity.SalaryDetail;
import com.flowora.hr.modules.salary.entity.SalaryProfileSnapshot;
import com.flowora.hr.modules.salary.mapper.PayslipMapper;
import com.flowora.hr.modules.salary.mapper.SalaryAccountMapper;
import com.flowora.hr.modules.salary.mapper.SalaryBatchMapper;
import com.flowora.hr.modules.salary.mapper.SalaryItemMapper;
import com.flowora.hr.modules.salary.mapper.SalaryAdjustmentMapper;
import com.flowora.hr.modules.salary.mapper.SalaryBatchMemberMapper;
import com.flowora.hr.modules.salary.mapper.SalaryCalculationAttemptMapper;
import com.flowora.hr.modules.salary.mapper.SalaryDetailMapper;
import com.flowora.hr.modules.salary.mapper.SalaryProfileSnapshotMapper;
import com.flowora.hr.modules.salary.service.SalaryQueryService;
import org.springframework.stereotype.Service;

import java.time.YearMonth;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import static com.flowora.hr.modules.salary.support.SalaryAccountScopeCodec.decode;

@Service
public class SalaryQueryServiceImpl implements SalaryQueryService {
    private final SalaryAccountMapper accountMapper;
    private final SalaryBatchMapper batchMapper;
    private final SalaryItemMapper itemMapper;
    private final SalaryAdjustmentMapper adjustmentMapper;
    private final SalaryBatchMemberMapper memberMapper;
    private final SalaryDetailMapper detailMapper;
    private final SalaryCalculationAttemptMapper attemptMapper;
    private final PayslipMapper payslipMapper;
    private final SalaryProfileSnapshotMapper profileSnapshotMapper;

    public SalaryQueryServiceImpl(SalaryAccountMapper accountMapper, SalaryBatchMapper batchMapper,
                                  SalaryItemMapper itemMapper,
                                  SalaryAdjustmentMapper adjustmentMapper,
                                  SalaryBatchMemberMapper memberMapper, SalaryDetailMapper detailMapper,
                                  SalaryCalculationAttemptMapper attemptMapper, PayslipMapper payslipMapper,
                                  SalaryProfileSnapshotMapper profileSnapshotMapper) {
        this.accountMapper = accountMapper;
        this.batchMapper = batchMapper;
        this.itemMapper = itemMapper;
        this.adjustmentMapper = adjustmentMapper;
        this.memberMapper = memberMapper;
        this.detailMapper = detailMapper;
        this.attemptMapper = attemptMapper;
        this.payslipMapper = payslipMapper;
        this.profileSnapshotMapper = profileSnapshotMapper;
    }

    @Override
    public PageResult<SalaryItemView> items(Long accountId, long page, long size, String status, String keyword) {
        checkPage(page, size);
        if (accountId == null || accountId <= 0) throw invalid("薪资账套不合法");
        LambdaQueryWrapper<SalaryItem> query = new LambdaQueryWrapper<SalaryItem>()
                .eq(SalaryItem::getAccountId, accountId);
        if (status != null && !status.isBlank()) query.eq(SalaryItem::getStatus, status);
        if (keyword != null && !keyword.isBlank()) {
            String value = keyword.trim();
            query.and(wrapper -> wrapper.like(SalaryItem::getItemName, value)
                    .or().like(SalaryItem::getItemCode, value));
        }
        query.orderByAsc(SalaryItem::getSortOrder, SalaryItem::getId);
        Page<SalaryItem> result = itemMapper.selectPage(Page.of(page, size), query);
        return new PageResult<>(result.getTotal(), page, size, result.getRecords().stream().map(item ->
                new SalaryItemView(item.getId(), item.getAccountId(), item.getItemCode(), item.getItemName(),
                        item.getItemType(), item.getFormulaExpression(), item.getDefaultAmount(),
                        item.getIsEditable(), item.getSortOrder(), item.getStatus())).toList());
    }

    @Override
    public PageResult<SalaryAccountView> accounts(long page, long size, String status, String keyword) {
        checkPage(page, size);
        LambdaQueryWrapper<SalaryAccount> query = new LambdaQueryWrapper<>();
        if (status != null && !status.isBlank()) query.eq(SalaryAccount::getStatus, status);
        if (keyword != null && !keyword.isBlank()) query.like(SalaryAccount::getAccountName, keyword.trim());
        query.orderByDesc(SalaryAccount::getUpdateTime, SalaryAccount::getId);
        Page<SalaryAccount> result = accountMapper.selectPage(Page.of(page, size), query);
        return new PageResult<>(result.getTotal(), page, size, result.getRecords().stream().map(item ->
                new SalaryAccountView(item.getId(), item.getAccountName(), item.getDescription(), item.getScopeType(),
                        com.flowora.hr.modules.salary.support.SalaryAccountScopeCodec.decodeOrEmpty(item.getScopeValues()), item.getEffectiveDate(), item.getStatus(), item.getCreateTime(),
                        item.getUpdateTime())).toList());
    }

    @Override
    public PageResult<SalaryBatchView> batches(long page, long size, String month, String status,
                                               List<Long> employeeIds) {
        checkPage(page, size);
        LambdaQueryWrapper<SalaryBatch> query = new LambdaQueryWrapper<>();
        if (month != null && !month.isBlank()) {
            try { YearMonth.parse(month); } catch (RuntimeException exception) { throw invalid("薪资月份不合法"); }
            query.eq(SalaryBatch::getSalaryMonth, month);
        }
        if (status != null && !status.isBlank()) query.eq(SalaryBatch::getStatus, status);
        if (employeeIds != null && !employeeIds.isEmpty()) {
            List<Long> batchIds = memberMapper.selectList(new LambdaQueryWrapper<SalaryBatchMember>()
                            .in(SalaryBatchMember::getEmployeeId, employeeIds))
                    .stream().map(SalaryBatchMember::getBatchId).distinct().toList();
            if (batchIds.isEmpty()) return new PageResult<>(0, page, size, List.of());
            query.in(SalaryBatch::getId, batchIds);
        }
        query.orderByDesc(SalaryBatch::getSalaryMonth, SalaryBatch::getId);
        Page<SalaryBatch> result = batchMapper.selectPage(Page.of(page, size), query);
        return new PageResult<>(result.getTotal(), page, size, result.getRecords().stream().map(this::view).toList());
    }

    @Override
    public SalaryBatchDetailsView batchDetails(Long batchId) {
        SalaryBatch batch = batchMapper.selectById(batchId);
        if (batch == null) throw invalid("薪资批次不存在");
        List<SalaryDetailView> details = detailMapper.selectList(new LambdaQueryWrapper<SalaryDetail>()
                        .eq(SalaryDetail::getBatchId, batchId)
                        .orderByAsc(SalaryDetail::getEmployeeId, SalaryDetail::getId))
                .stream().map(item -> new SalaryDetailView(item.getId(), item.getEmployeeId(), item.getItemCode(),
                        item.getItemName(), item.getAmount(), item.getSourceType(), item.getRemark())).toList();
        List<SalaryCalculationAttemptView> attempts = attemptMapper.selectList(
                        new LambdaQueryWrapper<SalaryCalculationAttempt>().eq(SalaryCalculationAttempt::getBatchId, batchId)
                                .orderByDesc(SalaryCalculationAttempt::getAttemptNo))
                .stream().map(item -> new SalaryCalculationAttemptView(item.getId(), item.getAttemptNo(),
                        item.getTriggerType(), item.getStatus(), item.getFailureType(), item.getErrorCode(),
                        item.getErrorMessage(), item.getHandlingRemark(), item.getStartedTime(),
                        item.getFinishedTime(), item.getOperatorId())).toList();
        List<SalaryAdjustmentView> adjustments = adjustmentMapper.selectList(
                        new LambdaQueryWrapper<SalaryAdjustment>().eq(SalaryAdjustment::getBatchId, batchId)
                                .orderByDesc(SalaryAdjustment::getCreateTime, SalaryAdjustment::getId))
                .stream().map(item -> new SalaryAdjustmentView(item.getId(), item.getBatchId(), item.getEmployeeId(),
                        item.getItemCode(), item.getBeforeAmount(), item.getAfterAmount(), item.getReason(),
                        item.getOperatorId(), item.getCreateTime())).toList();
        return new SalaryBatchDetailsView(view(batch), details, attempts, adjustments);
    }

    @Override
    public List<PayslipListView> myPayslips(Long employeeId) {
        if (employeeId == null || employeeId <= 0) {
            throw invalid("缺少有效员工上下文");
        }
        return payslipMapper.selectList(new LambdaQueryWrapper<Payslip>()
                        .eq(Payslip::getEmployeeId, employeeId)
                        .in(Payslip::getPublishStatus, "PUBLISHED", "READ")
                        .orderByDesc(Payslip::getSalaryMonth))
                .stream().map(item -> new PayslipListView(item.getId(), item.getSalaryMonth(), item.getNetSalary(),
                        item.getPublishStatus(), item.getFirstReadTime())).toList();
    }

    @Override
    public SalaryOverviewView overview(String month, List<Long> employeeIds) {
        YearMonth selected;
        try {
            selected = YearMonth.parse(month);
        } catch (RuntimeException exception) {
            throw invalid("薪资月份不合法");
        }
        if (employeeIds == null || employeeIds.isEmpty()) {
            return emptyOverview(month);
        }
        Set<Long> allowedEmployees = new LinkedHashSet<>(employeeIds);
        List<SalaryBatchMember> members = memberMapper.selectList(new LambdaQueryWrapper<SalaryBatchMember>()
                .in(SalaryBatchMember::getEmployeeId, allowedEmployees));
        Set<Long> batchIds = members.stream().map(SalaryBatchMember::getBatchId)
                .collect(java.util.stream.Collectors.toCollection(LinkedHashSet::new));
        if (batchIds.isEmpty()) return emptyOverview(month);

        String trendStart = selected.minusMonths(5).toString();
        List<SalaryBatch> allBatches = batchMapper.selectList(new LambdaQueryWrapper<SalaryBatch>()
                .in(SalaryBatch::getId, batchIds)
                .between(SalaryBatch::getSalaryMonth, trendStart, month)
                .ne(SalaryBatch::getStatus, "CANCELED")
                .orderByAsc(SalaryBatch::getSalaryMonth, SalaryBatch::getId));
        Map<Long, SalaryBatch> batchesById = allBatches.stream()
                .collect(java.util.stream.Collectors.toMap(SalaryBatch::getId, item -> item));
        List<SalaryBatch> currentBatches = allBatches.stream()
                .filter(item -> month.equals(item.getSalaryMonth())).toList();
        Set<Long> currentBatchIds = currentBatches.stream().map(SalaryBatch::getId).collect(
                java.util.stream.Collectors.toCollection(LinkedHashSet::new));
        Set<Long> visibleBatchIds = batchesById.keySet();
        if (visibleBatchIds.isEmpty()) return emptyOverview(month);

        List<Payslip> payslips = payslipMapper.selectList(new LambdaQueryWrapper<Payslip>()
                .in(Payslip::getBatchId, visibleBatchIds)
                .in(Payslip::getEmployeeId, allowedEmployees));
        List<Payslip> currentPayslips = payslips.stream()
                .filter(item -> month.equals(item.getSalaryMonth())).toList();
        Map<String, Integer> statusCounts = new LinkedHashMap<>();
        currentBatches.forEach(item -> statusCounts.merge(item.getStatus(), 1, Integer::sum));
        List<SalaryOverviewView.StatusValue> statuses = statusCounts.entrySet().stream()
                .map(entry -> new SalaryOverviewView.StatusValue(entry.getKey(), entry.getValue())).toList();

        Map<String, BigDecimal> trend = new LinkedHashMap<>();
        for (int offset = 5; offset >= 0; offset--) {
            trend.put(selected.minusMonths(offset).toString(), BigDecimal.ZERO.setScale(2));
        }
        payslips.forEach(item -> trend.computeIfPresent(item.getSalaryMonth(),
                (key, value) -> value.add(value(item.getNetSalary()))));
        List<SalaryOverviewView.TrendValue> values = trend.entrySet().stream()
                .map(entry -> new SalaryOverviewView.TrendValue(entry.getKey(), entry.getValue())).toList();
        List<SalaryDetail> currentDetails = currentBatchIds.isEmpty() ? List.of() : detailMapper.selectList(
                new LambdaQueryWrapper<SalaryDetail>().in(SalaryDetail::getBatchId, currentBatchIds)
                        .in(SalaryDetail::getEmployeeId, allowedEmployees));
        Map<String, String> itemTypes = itemTypes(currentDetails, currentBatchIds, allowedEmployees);
        return new SalaryOverviewView(month, currentBatches.size(),
                Math.toIntExact(currentPayslips.stream().map(Payslip::getEmployeeId).distinct().count()),
                sum(currentPayslips, Payslip::getGrossSalary),
                sum(currentPayslips, Payslip::getDeductionAmount),
                sum(currentPayslips, Payslip::getTaxAmount),
                sum(currentPayslips, Payslip::getNetSalary), statuses, values,
                costTrend(payslips, selected), itemComposition(currentDetails, itemTypes),
                salaryChangeDistribution(payslips, selected));
    }

    private SalaryOverviewView emptyOverview(String month) {
        return new SalaryOverviewView(month, 0, 0, zero(), zero(), zero(), zero(), List.of(), List.of(),
                List.of(), List.of(), List.of());
    }

    private List<SalaryOverviewView.CostTrendValue> costTrend(List<Payslip> payslips, YearMonth selected) {
        Map<String, BigDecimal> gross = new LinkedHashMap<>();
        Map<String, BigDecimal> net = new LinkedHashMap<>();
        for (int offset = 5; offset >= 0; offset--) {
            String month = selected.minusMonths(offset).toString();
            gross.put(month, zero());
            net.put(month, zero());
        }
        payslips.forEach(item -> {
            if (gross.containsKey(item.getSalaryMonth())) {
                gross.compute(item.getSalaryMonth(), (key, currentTotal) -> currentTotal.add(value(item.getGrossSalary())));
                net.compute(item.getSalaryMonth(), (key, currentTotal) -> currentTotal.add(value(item.getNetSalary())));
            }
        });
        return gross.keySet().stream().map(month -> new SalaryOverviewView.CostTrendValue(month,
                gross.get(month), net.get(month))).toList();
    }

    private Map<String, String> itemTypes(List<SalaryDetail> details, Set<Long> batchIds, Set<Long> employeeIds) {
        if (details.isEmpty()) return Map.of();
        List<SalaryProfileSnapshot> snapshots = profileSnapshotMapper.selectList(
                new LambdaQueryWrapper<SalaryProfileSnapshot>().in(SalaryProfileSnapshot::getBatchId, batchIds)
                        .in(SalaryProfileSnapshot::getEmployeeId, employeeIds));
        Map<String, Long> accountByDetail = snapshots.stream().collect(java.util.stream.Collectors.toMap(
                item -> detailKey(item.getBatchId(), item.getEmployeeId()), SalaryProfileSnapshot::getAccountId,
                (left, right) -> left));
        Set<Long> accountIds = new LinkedHashSet<>(accountByDetail.values());
        if (accountIds.isEmpty()) return Map.of();
        Map<String, String> typeByAccountAndCode = itemMapper.selectList(new LambdaQueryWrapper<SalaryItem>()
                        .in(SalaryItem::getAccountId, accountIds)).stream()
                .collect(java.util.stream.Collectors.toMap(
                        item -> itemKey(item.getAccountId(), item.getItemCode()), SalaryItem::getItemType,
                        (left, right) -> left));
        Map<String, String> result = new LinkedHashMap<>();
        details.forEach(item -> {
            Long accountId = accountByDetail.get(detailKey(item.getBatchId(), item.getEmployeeId()));
            if (accountId != null) result.put(detailKey(item.getBatchId(), item.getEmployeeId(), item.getItemCode()),
                    typeByAccountAndCode.get(itemKey(accountId, item.getItemCode())));
        });
        return result;
    }

    private List<SalaryOverviewView.ItemCompositionValue> itemComposition(List<SalaryDetail> details,
                                                                            Map<String, String> itemTypes) {
        Map<String, BigDecimal> totals = new LinkedHashMap<>();
        details.stream().filter(item -> "EARNING".equals(itemTypes.get(
                        detailKey(item.getBatchId(), item.getEmployeeId(), item.getItemCode()))))
                .forEach(item -> totals.merge(item.getItemName() == null ? item.getItemCode() : item.getItemName(),
                        value(item.getAmount()), BigDecimal::add));
        return totals.entrySet().stream().sorted(Map.Entry.<String, BigDecimal>comparingByValue().reversed())
                .limit(8).map(entry -> new SalaryOverviewView.ItemCompositionValue(entry.getKey(), entry.getValue())).toList();
    }

    private String detailKey(Long batchId, Long employeeId) {
        return batchId + ":" + employeeId;
    }

    private String detailKey(Long batchId, Long employeeId, String itemCode) {
        return detailKey(batchId, employeeId) + ":" + itemCode;
    }

    private String itemKey(Long accountId, String itemCode) {
        return accountId + ":" + itemCode;
    }

    private List<SalaryOverviewView.SalaryChangeValue> salaryChangeDistribution(List<Payslip> payslips,
                                                                                   YearMonth selected) {
        String current = selected.toString();
        String previous = selected.minusMonths(1).toString();
        Map<Long, BigDecimal> currentByEmployee = new LinkedHashMap<>();
        Map<Long, BigDecimal> previousByEmployee = new LinkedHashMap<>();
        payslips.forEach(item -> {
            if (current.equals(item.getSalaryMonth())) currentByEmployee.merge(item.getEmployeeId(), value(item.getNetSalary()), BigDecimal::add);
            if (previous.equals(item.getSalaryMonth())) previousByEmployee.merge(item.getEmployeeId(), value(item.getNetSalary()), BigDecimal::add);
        });
        Map<String, Integer> ranges = new LinkedHashMap<>();
        List.of("下降超过30%", "下降0-30%", "基本持平", "上升0-30%", "上升超过30%").forEach(key -> ranges.put(key, 0));
        currentByEmployee.forEach((employeeId, currentNet) -> {
            BigDecimal previousNet = previousByEmployee.get(employeeId);
            if (previousNet == null || previousNet.signum() == 0) return;
            BigDecimal ratio = currentNet.subtract(previousNet).divide(previousNet.abs(), 6, java.math.RoundingMode.HALF_UP);
            String range = ratio.compareTo(new BigDecimal("-0.30")) < 0 ? "下降超过30%"
                    : ratio.signum() < 0 ? "下降0-30%" : ratio.compareTo(new BigDecimal("0.30")) > 0 ? "上升超过30%"
                    : ratio.signum() > 0 ? "上升0-30%" : "基本持平";
            ranges.compute(range, (key, value) -> value + 1);
        });
        return ranges.entrySet().stream().map(entry -> new SalaryOverviewView.SalaryChangeValue(
                entry.getKey(), entry.getValue())).toList();
    }

    private BigDecimal sum(List<Payslip> values,
                           java.util.function.Function<Payslip, BigDecimal> extractor) {
        return values.stream().map(extractor).map(this::value).reduce(zero(), BigDecimal::add);
    }

    private BigDecimal value(BigDecimal value) {
        return value == null ? zero() : value;
    }

    private BigDecimal zero() {
        return BigDecimal.ZERO.setScale(2);
    }

    private SalaryBatchView view(SalaryBatch item) {
        return new SalaryBatchView(item.getId(), item.getSalaryMonth(), item.getBatchName(), item.getBusinessCode(),
                item.getEmployeeScope(), item.getStatus(), item.getTotalGrossSalary(), item.getTotalDeduction(),
                item.getTotalTax(), item.getTotalNetSalary(), item.getRetryCount(), item.getLastFailureType(),
                item.getLastFailureMessage(), item.getCalculateTime(), item.getSubmitTime(), item.getApproveTime(),
                item.getPublishTime(), item.getPaidTime(), item.getVersion());
    }

    private void checkPage(long page, long size) {
        if (page < 1 || size < 1 || size > 200) throw invalid("薪资分页参数不合法");
    }

    private BusinessException invalid(String message) {
        return new BusinessException(2_08_001, message);
    }
}

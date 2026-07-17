package com.flowora.hr.modules.attendance.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.common.result.PageResult;
import com.flowora.hr.modules.attendance.dto.AttendanceGroupCommand;
import com.flowora.hr.modules.attendance.vo.AttendanceGroupView;
import com.flowora.hr.modules.attendance.entity.AttendanceGroup;
import com.flowora.hr.modules.attendance.entity.AttendanceGroupPoint;
import com.flowora.hr.modules.attendance.entity.AttendanceGroupScope;
import com.flowora.hr.modules.attendance.entity.AttendanceGroupMember;
import com.flowora.hr.modules.attendance.integration.AttendanceGroupMemberResolver;
import com.flowora.hr.modules.attendance.integration.ResolvedAttendanceGroupMember;
import com.flowora.hr.modules.attendance.mapper.AttendanceGroupMapper;
import com.flowora.hr.modules.attendance.mapper.AttendanceGroupMemberMapper;
import com.flowora.hr.modules.attendance.mapper.AttendanceGroupPointMapper;
import com.flowora.hr.modules.attendance.mapper.AttendanceGroupScopeMapper;
import com.flowora.hr.modules.attendance.service.AttendanceGroupRuleValidator;
import com.flowora.hr.modules.attendance.service.AttendanceGroupService;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class AttendanceGroupServiceImpl implements AttendanceGroupService {
    private static final Set<String> SORT_FIELDS = Set.of("groupName", "createTime", "updateTime");
    private final AttendanceGroupMapper groupMapper;
    private final AttendanceGroupScopeMapper scopeMapper;
    private final AttendanceGroupPointMapper pointMapper;
    private final AttendanceGroupMemberMapper memberMapper;
    private final AttendanceGroupRuleValidator validator;
    private final ObjectProvider<AttendanceGroupMemberResolver> memberResolverProvider;

    public AttendanceGroupServiceImpl(AttendanceGroupMapper groupMapper,
                                      AttendanceGroupScopeMapper scopeMapper,
                                      AttendanceGroupPointMapper pointMapper,
                                      AttendanceGroupMemberMapper memberMapper,
                                      AttendanceGroupRuleValidator validator,
                                      ObjectProvider<AttendanceGroupMemberResolver> memberResolverProvider) {
        this.groupMapper = groupMapper;
        this.scopeMapper = scopeMapper;
        this.pointMapper = pointMapper;
        this.memberMapper = memberMapper;
        this.validator = validator;
        this.memberResolverProvider = memberResolverProvider;
    }

    @Override
    @Transactional
    public AttendanceGroupView create(AttendanceGroupCommand command, Long operatorId) {
        requireOperator(operatorId);
        validator.validate(command);
        validateNoScopeConflict(null, command.getScopes(), command.getStatus());
        AttendanceGroup group = new AttendanceGroup();
        apply(group, command, operatorId);
        group.setCreatorId(operatorId);
        group.setCreateTime(LocalDateTime.now());
        group.setIsDeleted(0);
        groupMapper.insert(group);
        replaceChildren(group.getId(), command, operatorId);
        return toView(group, scopes(group.getId()), points(group.getId()));
    }

    @Override
    @Transactional
    public AttendanceGroupView update(Long id, AttendanceGroupCommand command, Long operatorId) {
        requireOperator(operatorId);
        AttendanceGroup group = groupMapper.selectById(id);
        if (group == null) throw notFound();
        validator.validate(command);
        validateNoScopeConflict(id, command.getScopes(), command.getStatus());
        apply(group, command, operatorId);
        if (groupMapper.updateById(group) != 1) throw notFound();
        replaceChildren(id, command, operatorId);
        return toView(group, scopes(id), points(id));
    }

    @Override
    public AttendanceGroupView get(Long id) {
        AttendanceGroup group = groupMapper.selectById(id);
        if (group == null) throw notFound();
        return toView(group, scopes(id), points(id));
    }

    @Override
    @Transactional
    public void refreshMembers(Long id, Long operatorId) {
        requireOperator(operatorId);
        AttendanceGroup group = groupMapper.selectById(id);
        if (group == null || !"ENABLED".equals(group.getStatus())) throw notFound();
        replaceMembers(id, scopes(id).stream().map(source -> {
            AttendanceGroupCommand.Scope target = new AttendanceGroupCommand.Scope();
            target.setScopeType(source.getScopeType());
            target.setScopeId(source.getScopeId());
            target.setEffectiveStartDate(source.getEffectiveStartDate());
            target.setEffectiveEndDate(source.getEffectiveEndDate());
            return target;
        }).toList(), "ENABLED", operatorId);
    }

    @Override
    public PageResult<AttendanceGroupView> page(long page, long size, String status, String keyword,
                                                String sortBy, boolean ascending) {
        if (page < 1 || size < 1 || size > 200 || sortBy == null || !SORT_FIELDS.contains(sortBy)) {
            throw new BusinessException(2_07_002, "考勤组分页或排序参数不合法");
        }
        LambdaQueryWrapper<AttendanceGroup> query = new LambdaQueryWrapper<>();
        if (status != null && !status.isBlank()) query.eq(AttendanceGroup::getStatus, status);
        if (keyword != null && !keyword.isBlank()) query.like(AttendanceGroup::getGroupName, keyword.trim());
        query.orderBy(true, ascending, switch (sortBy) {
            case "groupName" -> AttendanceGroup::getGroupName;
            case "updateTime" -> AttendanceGroup::getUpdateTime;
            default -> AttendanceGroup::getCreateTime;
        });
        Page<AttendanceGroup> result = groupMapper.selectPage(Page.of(page, size), query);
        List<Long> ids = result.getRecords().stream().map(AttendanceGroup::getId).toList();
        Map<Long, List<AttendanceGroupScope>> scopes = ids.isEmpty() ? Map.of() : scopeMapper.selectList(
                        new LambdaQueryWrapper<AttendanceGroupScope>().in(AttendanceGroupScope::getGroupId, ids))
                .stream().collect(Collectors.groupingBy(AttendanceGroupScope::getGroupId));
        Map<Long, List<AttendanceGroupPoint>> points = ids.isEmpty() ? Map.of() : pointMapper.selectList(
                        new LambdaQueryWrapper<AttendanceGroupPoint>().in(AttendanceGroupPoint::getGroupId, ids))
                .stream().collect(Collectors.groupingBy(AttendanceGroupPoint::getGroupId));
        List<AttendanceGroupView> records = result.getRecords().stream().map(group -> toView(group,
                scopes.getOrDefault(group.getId(), List.of()), points.getOrDefault(group.getId(), List.of()))).toList();
        return new PageResult<>(result.getTotal(), page, size, records);
    }

    private void apply(AttendanceGroup group, AttendanceGroupCommand command, Long operatorId) {
        group.setGroupName(command.getGroupName().trim());
        group.setWorkType(command.getWorkType());
        group.setWorkStartTime(command.getWorkStartTime());
        group.setWorkEndTime(command.getWorkEndTime());
        group.setCheckinStartTime(command.getCheckinStartTime());
        group.setCheckoutEndTime(command.getCheckoutEndTime());
        group.setFlexibleMinutes(command.getFlexibleMinutes());
        group.setLateThresholdMinutes(command.getLateThresholdMinutes() == null ? 15 : command.getLateThresholdMinutes());
        group.setEarlyLeaveThresholdMinutes(command.getEarlyLeaveThresholdMinutes() == null ? 15 : command.getEarlyLeaveThresholdMinutes());
        group.setNeedGps(command.getNeedGps());
        group.setStatus(command.getStatus());
        group.setUpdaterId(operatorId);
        group.setUpdateTime(LocalDateTime.now());
    }

    private void replaceChildren(Long groupId, AttendanceGroupCommand command, Long operatorId) {
        scopeMapper.delete(new LambdaQueryWrapper<AttendanceGroupScope>().eq(AttendanceGroupScope::getGroupId, groupId));
        pointMapper.delete(new LambdaQueryWrapper<AttendanceGroupPoint>().eq(AttendanceGroupPoint::getGroupId, groupId));
        for (AttendanceGroupCommand.Scope input : command.getScopes()) {
            AttendanceGroupScope scope = new AttendanceGroupScope();
            scope.setGroupId(groupId);
            scope.setScopeType(input.getScopeType());
            scope.setScopeId(input.getScopeId());
            scope.setEffectiveStartDate(input.getEffectiveStartDate());
            scope.setEffectiveEndDate(input.getEffectiveEndDate());
            scope.setCreatorId(operatorId);
            scope.setUpdaterId(operatorId);
            scope.setCreateTime(LocalDateTime.now());
            scope.setUpdateTime(LocalDateTime.now());
            scope.setIsDeleted(0);
            scopeMapper.insert(scope);
        }
        for (AttendanceGroupCommand.Point input : command.getPoints() == null
                ? List.<AttendanceGroupCommand.Point>of() : command.getPoints()) {
            AttendanceGroupPoint point = new AttendanceGroupPoint();
            point.setGroupId(groupId);
            point.setPointName(input.getPointName().trim());
            point.setLongitude(input.getLongitude());
            point.setLatitude(input.getLatitude());
            point.setRadiusMeters(input.getRadiusMeters());
            point.setStatus(input.getStatus());
            point.setIsDeleted(0);
            pointMapper.insert(point);
        }
        replaceMembers(groupId, command.getScopes(), command.getStatus(), operatorId);
    }

    private void replaceMembers(Long groupId, List<AttendanceGroupCommand.Scope> scopes,
                                String groupStatus, Long operatorId) {
        if (!"ENABLED".equals(groupStatus)) {
            memberMapper.delete(new LambdaQueryWrapper<AttendanceGroupMember>()
                    .eq(AttendanceGroupMember::getGroupId, groupId));
            return;
        }
        AttendanceGroupMemberResolver resolver = memberResolverProvider.getIfAvailable();
        if (resolver == null) throw new BusinessException(2_07_003, "考勤组成员范围解析契约尚未装配");
        List<ResolvedAttendanceGroupMember> resolved = resolver.resolve(scopes, operatorId);
        if (resolved == null || resolved.stream().anyMatch(item -> item == null || item.employeeId() == null
                || item.effectiveStartDate() == null || item.effectiveEndDate() != null
                && item.effectiveEndDate().isBefore(item.effectiveStartDate()))) {
            throw new BusinessException(2_07_003, "考勤组成员范围解析结果不合法");
        }
        for (int i = 0; i < resolved.size(); i++) {
            ResolvedAttendanceGroupMember left = resolved.get(i);
            for (int j = i + 1; j < resolved.size(); j++) {
                ResolvedAttendanceGroupMember right = resolved.get(j);
                if (left.employeeId().equals(right.employeeId()) && overlaps(left.effectiveStartDate(),
                        left.effectiveEndDate(), right.effectiveStartDate(), right.effectiveEndDate())) {
                    throw new BusinessException(2_07_003, "同一员工在考勤组解析结果中存在重叠归属");
                }
            }
        }
        List<AttendanceGroupMember> existingOtherGroups = resolved.isEmpty() ? List.of()
                : memberMapper.selectList(new LambdaQueryWrapper<AttendanceGroupMember>()
                .in(AttendanceGroupMember::getEmployeeId,
                        resolved.stream().map(ResolvedAttendanceGroupMember::employeeId).distinct().toList())
                .ne(AttendanceGroupMember::getGroupId, groupId));
        Set<Long> enabledOtherGroupIds = enabledGroupIds(existingOtherGroups.stream()
                .map(AttendanceGroupMember::getGroupId).collect(Collectors.toSet()));
        Set<Long> disabledOtherGroupIds = existingOtherGroups.stream()
                .map(AttendanceGroupMember::getGroupId)
                .filter(id -> !enabledOtherGroupIds.contains(id))
                .collect(Collectors.toSet());
        if (!disabledOtherGroupIds.isEmpty()) {
            memberMapper.delete(new LambdaQueryWrapper<AttendanceGroupMember>()
                    .in(AttendanceGroupMember::getGroupId, disabledOtherGroupIds)
                    .in(AttendanceGroupMember::getEmployeeId,
                            resolved.stream().map(ResolvedAttendanceGroupMember::employeeId).distinct().toList()));
        }
        for (ResolvedAttendanceGroupMember item : resolved) {
            if (existingOtherGroups.stream().anyMatch(existing -> enabledOtherGroupIds.contains(existing.getGroupId())
                    && existing.getEmployeeId().equals(item.employeeId())
                    && overlaps(existing.getEffectiveStartDate(), existing.getEffectiveEndDate(),
                    item.effectiveStartDate(), item.effectiveEndDate()))) {
                throw new BusinessException(2_07_003, "员工在生效时间内已归属其他考勤组");
            }
        }
        memberMapper.delete(new LambdaQueryWrapper<AttendanceGroupMember>()
                .eq(AttendanceGroupMember::getGroupId, groupId));
        for (ResolvedAttendanceGroupMember item : resolved) {
            AttendanceGroupMember member = new AttendanceGroupMember();
            member.setGroupId(groupId);
            member.setEmployeeId(item.employeeId());
            member.setEffectiveStartDate(item.effectiveStartDate());
            member.setEffectiveEndDate(item.effectiveEndDate());
            member.setIsDeleted(0);
            member.setCreateTime(LocalDateTime.now());
            member.setUpdateTime(LocalDateTime.now());
            memberMapper.insert(member);
        }
    }

    private void validateNoScopeConflict(Long currentGroupId, List<AttendanceGroupCommand.Scope> inputs,
                                         String groupStatus) {
        if (!"ENABLED".equals(groupStatus)) return;
        List<AttendanceGroupScope> existing = scopeMapper.selectList(new LambdaQueryWrapper<AttendanceGroupScope>()
                .in(AttendanceGroupScope::getScopeType, inputs.stream().map(AttendanceGroupCommand.Scope::getScopeType).toList())
                .in(AttendanceGroupScope::getScopeId, inputs.stream().map(AttendanceGroupCommand.Scope::getScopeId).toList()));
        Set<Long> enabledGroupIds = enabledGroupIds(existing.stream().map(AttendanceGroupScope::getGroupId)
                .filter(id -> !id.equals(currentGroupId)).collect(Collectors.toSet()));
        for (AttendanceGroupCommand.Scope input : inputs) {
            boolean conflict = existing.stream().anyMatch(scope -> enabledGroupIds.contains(scope.getGroupId())
                    && scope.getScopeType().equals(input.getScopeType()) && scope.getScopeId().equals(input.getScopeId())
                    && overlaps(scope.getEffectiveStartDate(), scope.getEffectiveEndDate(),
                    input.getEffectiveStartDate(), input.getEffectiveEndDate()));
            if (conflict) throw new BusinessException(2_07_003, "考勤组适用范围在生效时间内冲突");
        }
    }

    private Set<Long> enabledGroupIds(Set<Long> groupIds) {
        if (groupIds.isEmpty()) return Set.of();
        return groupMapper.selectBatchIds(groupIds).stream()
                .filter(group -> "ENABLED".equals(group.getStatus()))
                .map(AttendanceGroup::getId).collect(Collectors.toSet());
    }

    private boolean overlaps(LocalDate firstStart, LocalDate firstEnd, LocalDate secondStart, LocalDate secondEnd) {
        return (firstEnd == null || !firstEnd.isBefore(secondStart))
                && (secondEnd == null || !secondEnd.isBefore(firstStart));
    }

    private List<AttendanceGroupScope> scopes(Long groupId) {
        return scopeMapper.selectList(new LambdaQueryWrapper<AttendanceGroupScope>()
                .eq(AttendanceGroupScope::getGroupId, groupId));
    }

    private List<AttendanceGroupPoint> points(Long groupId) {
        return pointMapper.selectList(new LambdaQueryWrapper<AttendanceGroupPoint>()
                .eq(AttendanceGroupPoint::getGroupId, groupId));
    }

    private AttendanceGroupView toView(AttendanceGroup group, List<AttendanceGroupScope> scopes,
                                       List<AttendanceGroupPoint> points) {
        List<AttendanceGroupCommand.Scope> scopeViews = scopes.stream().map(source -> {
            AttendanceGroupCommand.Scope target = new AttendanceGroupCommand.Scope();
            target.setScopeType(source.getScopeType()); target.setScopeId(source.getScopeId());
            target.setEffectiveStartDate(source.getEffectiveStartDate()); target.setEffectiveEndDate(source.getEffectiveEndDate());
            return target;
        }).toList();
        List<AttendanceGroupCommand.Point> pointViews = points.stream().map(source -> {
            AttendanceGroupCommand.Point target = new AttendanceGroupCommand.Point();
            target.setPointName(source.getPointName()); target.setLongitude(source.getLongitude());
            target.setLatitude(source.getLatitude()); target.setRadiusMeters(source.getRadiusMeters());
            target.setStatus(source.getStatus()); return target;
        }).toList();
        return new AttendanceGroupView(group.getId(), group.getGroupName(), group.getWorkType(),
                group.getWorkStartTime(), group.getWorkEndTime(), group.getCheckinStartTime(),
                group.getCheckoutEndTime(), group.getFlexibleMinutes(), group.getLateThresholdMinutes(),
                group.getEarlyLeaveThresholdMinutes(), group.getNeedGps(), group.getStatus(),
                group.getCreateTime(), group.getUpdateTime(), scopeViews, pointViews);
    }

    private void requireOperator(Long operatorId) {
        if (operatorId == null) throw new BusinessException(2_07_002, "操作人不能为空");
    }

    private BusinessException notFound() {
        return new BusinessException(2_07_001, "考勤组不存在");
    }
}

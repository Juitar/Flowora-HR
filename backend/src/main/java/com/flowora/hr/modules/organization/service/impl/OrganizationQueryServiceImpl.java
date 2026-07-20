package com.flowora.hr.modules.organization.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.common.result.PageResult;
import com.flowora.hr.modules.organization.constant.OrganizationErrorCode;
import com.flowora.hr.modules.organization.dto.ValidateOrganizationRequest;
import com.flowora.hr.modules.organization.entity.Department;
import com.flowora.hr.modules.organization.entity.OrganizationNode;
import com.flowora.hr.modules.organization.entity.OrganizationNodeRelation;
import com.flowora.hr.modules.organization.entity.Position;
import com.flowora.hr.modules.organization.enums.OrganizationNodeType;
import com.flowora.hr.modules.organization.enums.OrganizationLoadMode;
import com.flowora.hr.modules.organization.enums.OrganizationNodeStatus;
import com.flowora.hr.modules.organization.integration.EmployeeOrganizationGateway;
import com.flowora.hr.modules.organization.integration.EmployeeSummary;
import com.flowora.hr.modules.organization.integration.OrganizationDataScopeGateway;
import com.flowora.hr.modules.organization.integration.ResolvedDataScope;
import com.flowora.hr.modules.organization.mapper.DepartmentMapper;
import com.flowora.hr.modules.organization.mapper.OrganizationNodeMapper;
import com.flowora.hr.modules.organization.mapper.OrganizationNodeRelationMapper;
import com.flowora.hr.modules.organization.mapper.PositionMapper;
import com.flowora.hr.modules.organization.service.OrganizationQueryService;
import com.flowora.hr.modules.organization.service.OrganizationCacheService;
import com.flowora.hr.modules.organization.service.OrganizationVersionService;
import com.flowora.hr.modules.organization.vo.DepartmentDescendantsVO;
import com.flowora.hr.modules.organization.vo.AttendanceDepartmentCandidateVO;
import com.flowora.hr.modules.organization.vo.DepartmentVO;
import com.flowora.hr.modules.organization.vo.DepartmentValidationItem;
import com.flowora.hr.modules.organization.vo.OrganizationChildrenVO;
import com.flowora.hr.modules.organization.vo.OrganizationNodeVO;
import com.flowora.hr.modules.organization.vo.OrganizationSearchResultVO;
import com.flowora.hr.modules.organization.vo.OrganizationTreeVO;
import com.flowora.hr.modules.organization.vo.OrganizationValidationVO;
import com.flowora.hr.modules.organization.vo.PositionValidationItem;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class OrganizationQueryServiceImpl implements OrganizationQueryService {
    private static final Set<String> DEFAULT_EMPLOYEE_STATUSES = Set.of("PROBATION", "REGULAR", "PENDING_LEAVE");
    private static final Set<String> ALLOWED_EMPLOYEE_STATUSES = Set.of("PROBATION", "REGULAR", "PENDING_LEAVE", "RESIGNED");
    private final DepartmentMapper departmentMapper;
    private final PositionMapper positionMapper;
    private final OrganizationNodeMapper nodeMapper;
    private final OrganizationNodeRelationMapper relationMapper;
    private final OrganizationVersionService versionService;
    private final EmployeeOrganizationGateway employeeGateway;
    private final OrganizationDataScopeGateway dataScopeGateway;
    private final OrganizationCacheService cacheService;

    @Override
    @Transactional(readOnly = true)
    public OrganizationTreeVO tree(Long rootNodeId, int depth, boolean includeEmployees,
                                   Set<String> employeeStatuses, LocalDateTime effectiveTime,
                                   OrganizationLoadMode loadMode) {
        ensureHistoricalAccess(effectiveTime);
        if (loadMode == OrganizationLoadMode.FULL && rootNodeId == null) {
            throw new BusinessException(OrganizationErrorCode.ORGANIZATION_DATA_INCONSISTENT,
                    "FULL模式必须指定根部门节点");
        }
        Set<String> statuses = normalizeEmployeeStatuses(employeeStatuses);
        LocalDateTime at = effectiveTime == null ? LocalDateTime.now() : effectiveTime;
        int safeDepth = loadMode == OrganizationLoadMode.FULL ? 5 : Math.max(1, Math.min(depth, 5));
        ResolvedDataScope scope = dataScopeGateway.resolve("org:tree:view");
        String version = versionService.currentVersion();
        String timeKey = effectiveTime == null ? "current" : at.toString();
        String cacheKey = "org:tree:children:root:" + scopeHash(scope) + ":" + safeDepth + ":"
                + includeEmployees + ":" + timeKey + ":" + version;
        if (rootNodeId == null && !includeEmployees && effectiveTime == null) {
            var cached = cacheService.get(cacheKey, OrganizationTreeVO.class);
            if (cached.isPresent()) return cached.get();
        }
        Snapshot snapshot = snapshot(at, scope, effectiveTime != null);
        Map<Long, OrganizationNodeVO> visible = nodeViews(snapshot, includeEmployees, statuses, at);
        List<OrganizationNodeRelation> relations = snapshot.relations().stream()
                .filter(relation -> visible.containsKey(relation.getChildNodeId())).toList();
        Map<Long, List<OrganizationNodeRelation>> children = new LinkedHashMap<>();
        for (OrganizationNodeRelation relation : relations) {
            children.computeIfAbsent(relation.getParentNodeId(), ignored -> new ArrayList<>()).add(relation);
        }

        List<OrganizationNodeRelation> roots;
        if (rootNodeId != null) {
            OrganizationNode rootNode = snapshot.nodes().get(rootNodeId);
            if (rootNode == null || !OrganizationNodeType.DEPARTMENT.name().equals(rootNode.getNodeType())) {
                throw new BusinessException(OrganizationErrorCode.DEPARTMENT_NOT_FOUND, "根部门节点不存在");
            }
            roots = relations.stream().filter(relation -> Objects.equals(relation.getChildNodeId(), rootNodeId)).toList();
        } else {
            roots = relations.stream().filter(relation -> relation.getParentNodeId() == null
                    || !visible.containsKey(relation.getParentNodeId())).toList();
        }
        List<OrganizationNodeVO> result = roots.stream()
                .map(root -> buildNode(root, visible, children, safeDepth, new HashSet<>()))
                .filter(Objects::nonNull).toList();
        OrganizationTreeVO response = new OrganizationTreeVO(result, version);
        if (rootNodeId == null && !includeEmployees && effectiveTime == null) {
            cacheService.put(cacheKey, response, Duration.ofHours(1));
        }
        return response;
    }

    @Override
    @Transactional(readOnly = true)
    public OrganizationChildrenVO children(Long departmentNodeId, String cursor, int size, LocalDateTime effectiveTime) {
        ensureHistoricalAccess(effectiveTime);
        LocalDateTime at = effectiveTime == null ? LocalDateTime.now() : effectiveTime;
        ResolvedDataScope scope = dataScopeGateway.resolve("org:tree:view");
        String version = versionService.currentVersion();
        String timeKey = effectiveTime == null ? "current" : at.toString();
        String cacheKey = "org:tree:children:" + departmentNodeId + ":" + scopeHash(scope) + ":"
                + (cursor == null ? "first" : cursor) + ":" + size + ":" + timeKey + ":" + version;
        if (effectiveTime == null) {
            var cached = cacheService.get(cacheKey, OrganizationChildrenVO.class);
            if (cached.isPresent()) return cached.get();
        }
        Snapshot snapshot = snapshot(at, scope, effectiveTime != null);
        OrganizationNode parent = snapshot.nodes().get(departmentNodeId);
        if (parent == null || !OrganizationNodeType.DEPARTMENT.name().equals(parent.getNodeType())) {
            throw new BusinessException(OrganizationErrorCode.EMPLOYEE_NODE_NOT_PARENT, "员工节点不能包含下级节点");
        }
        Map<Long, OrganizationNodeVO> visible = nodeViews(snapshot, true, DEFAULT_EMPLOYEE_STATUSES, at);
        Cursor after = decodeCursor(cursor);
        List<OrganizationNodeRelation> ordered = snapshot.relations().stream()
                .filter(relation -> Objects.equals(relation.getParentNodeId(), departmentNodeId))
                .filter(relation -> visible.containsKey(relation.getChildNodeId()))
                .filter(relation -> after == null || compare(relation, after) > 0)
                .sorted(relationComparator()).toList();
        int safeSize = Math.max(1, Math.min(size, 200));
        boolean hasMore = ordered.size() > safeSize;
        List<OrganizationNodeRelation> page = ordered.stream().limit(safeSize).toList();
        List<OrganizationNodeVO> records = page.stream().map(relation -> visible.get(relation.getChildNodeId())).toList();
        String nextCursor = hasMore && !page.isEmpty() ? encodeCursor(page.getLast()) : null;
        OrganizationChildrenVO response = new OrganizationChildrenVO(records, nextCursor, hasMore, version);
        if (effectiveTime == null) cacheService.put(cacheKey, response, Duration.ofMinutes(30));
        return response;
    }

    @Override
    @Transactional(readOnly = true)
    public List<OrganizationSearchResultVO> search(String keyword, int size) {
        if (keyword == null || keyword.isBlank()) return List.of();
        LocalDateTime now = LocalDateTime.now();
        Snapshot snapshot = snapshot(now, "org:tree:view", false);
        Map<Long, OrganizationNodeVO> visible = nodeViews(snapshot, true, DEFAULT_EMPLOYEE_STATUSES, now);
        String normalized = keyword.trim().toLowerCase(Locale.ROOT);
        Map<Long, OrganizationNodeRelation> relationByChild = snapshot.relations().stream()
                .collect(Collectors.toMap(OrganizationNodeRelation::getChildNodeId, Function.identity(), (left, right) -> left));
        int safeSize = Math.max(1, Math.min(size, 100));
        return visible.values().stream()
                .filter(node -> contains(node.name(), normalized) || contains(node.departmentCode(), normalized)
                        || contains(node.employeeNo(), normalized) || contains(node.positionName(), normalized))
                .limit(safeSize)
                .map(node -> new OrganizationSearchResultVO(node.nodeId(), node.nodeType(), node.businessId(),
                        node.parentNodeId(), node.name(), node.employeeNo(), node.positionName(),
                        ancestorIds(relationByChild.get(node.nodeId()))))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<DepartmentVO> departmentTree(LocalDateTime effectiveTime) {
        ensureHistoricalAccess(effectiveTime);
        LocalDateTime at = effectiveTime == null ? LocalDateTime.now() : effectiveTime;
        ResolvedDataScope scope = dataScopeGateway.resolve("org:dept:view");
        String version = versionService.currentVersion();
        String cacheKey = "dept:tree:projection:" + scopeHash(scope) + ":"
                + (effectiveTime == null ? "current" : at) + ":" + version;
        if (effectiveTime == null) {
            var cached = cacheService.get(cacheKey, DepartmentTreeCache.class);
            if (cached.isPresent()) return cached.get().records();
        }
        Snapshot snapshot = snapshot(at, scope, effectiveTime != null);
        List<DepartmentVO> result = buildDepartmentTree(snapshot);
        if (effectiveTime == null) {
            cacheService.put(cacheKey, new DepartmentTreeCache(result), Duration.ofHours(1));
        }
        return result;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<AttendanceDepartmentCandidateVO> attendanceDepartmentCandidates(
            String keyword, List<Long> departmentIds, long page, long pageSize) {
        if (page < 1 || pageSize < 1 || pageSize > 200) {
            throw new BusinessException(OrganizationErrorCode.ORGANIZATION_DATA_INCONSISTENT, "分页参数无效");
        }
        Set<Long> requested = departmentIds == null ? Set.of() : new LinkedHashSet<>(departmentIds);
        String normalized = keyword == null ? "" : keyword.trim().toLowerCase(Locale.ROOT);
        List<AttendanceDepartmentCandidateVO> candidates = flattenDepartmentCandidates(departmentTree(null)).stream()
                .filter(item -> requested.isEmpty() || requested.contains(item.departmentId()))
                .filter(item -> normalized.isEmpty() || item.departmentName().toLowerCase(Locale.ROOT).contains(normalized))
                .sorted(Comparator.comparing(AttendanceDepartmentCandidateVO::departmentName)
                        .thenComparing(AttendanceDepartmentCandidateVO::departmentId))
                .toList();
        int from = Math.toIntExact(Math.min((page - 1) * pageSize, candidates.size()));
        int to = Math.toIntExact(Math.min(from + pageSize, candidates.size()));
        return new PageResult<>(candidates.size(), page, pageSize, candidates.subList(from, to));
    }

    @Override
    @Transactional(readOnly = true)
    public List<AttendanceDepartmentCandidateVO> activeDepartmentCandidates() {
        Snapshot snapshot = snapshot(LocalDateTime.now(), new ResolvedDataScope(true, false, Set.of()), false);
        return flattenDepartmentCandidates(buildDepartmentTree(snapshot));
    }

    @Override
    @Transactional(readOnly = true)
    public Map<Long, String> reportDepartmentNames(Set<Long> departmentIds, LocalDateTime effectiveTime) {
        if (departmentIds == null || departmentIds.stream().anyMatch(id -> id == null || id <= 0)) {
            throw new BusinessException(OrganizationErrorCode.ORGANIZATION_DATA_INCONSISTENT,
                    "报表部门 ID 集合不合法");
        }
        if (departmentIds.isEmpty()) return Map.of();
        List<Long> requested = departmentIds.stream().sorted().toList();
        LocalDateTime at = effectiveTime == null ? LocalDateTime.now() : effectiveTime;
        Snapshot snapshot = snapshot(at, new ResolvedDataScope(true, false, Set.of()), effectiveTime != null);
        Map<Long, String> names = snapshot.nodes().values().stream()
                .filter(node -> OrganizationNodeType.DEPARTMENT.name().equals(node.getNodeType()))
                .filter(node -> snapshot.historical() || OrganizationNodeStatus.ACTIVE.name().equals(node.getStatus()))
                .map(OrganizationNode::getBusinessId)
                .filter(departmentIds::contains)
                .map(snapshot.departments()::get)
                .filter(Objects::nonNull)
                .collect(Collectors.toMap(Department::getId, Department::getName));
        if (names.size() != requested.size()) {
            throw new BusinessException(OrganizationErrorCode.DEPARTMENT_NOT_FOUND,
                    "报表部门不存在或已删除");
        }
        Map<Long, String> result = new LinkedHashMap<>();
        requested.forEach(id -> result.put(id, names.get(id)));
        return Map.copyOf(result);
    }

    @Override
    @Transactional(readOnly = true)
    public OrganizationValidationVO validate(ValidateOrganizationRequest request) {
        LocalDateTime at = request.effectiveTime() == null ? LocalDateTime.now() : request.effectiveTime();
        Snapshot snapshot = snapshot(at, new ResolvedDataScope(true, false, Set.of()), request.effectiveTime() != null);
        Set<Long> activeDepartmentIds = snapshot.nodes().values().stream()
                .filter(node -> OrganizationNodeType.DEPARTMENT.name().equals(node.getNodeType()))
                .filter(node -> snapshot.historical() || OrganizationNodeStatus.ACTIVE.name().equals(node.getStatus()))
                .map(OrganizationNode::getBusinessId).collect(Collectors.toSet());
        Map<Long, Department> departmentMap = snapshot.departments();
        List<DepartmentValidationItem> departmentItems = request.departmentIds().stream().distinct().map(id -> {
            Department department = departmentMap.get(id);
            boolean active = department != null && activeDepartmentIds.contains(id);
            return new DepartmentValidationItem(id, department == null ? null : department.getCode(), active,
                    active ? null : "部门不存在或已停用");
        }).toList();

        List<Long> positionIds = request.positionIds() == null ? List.of() : request.positionIds();
        Map<Long, Position> positionMap = positionIds.isEmpty() ? Map.of()
                : positionMapper.selectBatchIds(positionIds).stream().collect(Collectors.toMap(Position::getId, Function.identity()));
        Set<Long> requestedDepartments = new HashSet<>(request.departmentIds());
        List<PositionValidationItem> positionItems = positionIds.stream().distinct().map(id -> {
            Position position = positionMap.get(id);
            boolean departmentCompatible = position != null
                    && (position.getDepartmentId() == null || requestedDepartments.contains(position.getDepartmentId()));
            boolean valid = position != null && departmentCompatible;
            String reason = position == null ? "职位不存在或已停用" : departmentCompatible ? null : "职位不属于目标部门";
            return new PositionValidationItem(id, valid, position == null ? null : position.getDepartmentId(), reason);
        }).toList();
        boolean valid = departmentItems.stream().allMatch(DepartmentValidationItem::valid)
                && positionItems.stream().allMatch(PositionValidationItem::valid);
        return new OrganizationValidationVO(valid, departmentItems, positionItems, versionService.currentVersion());
    }

    @Override
    @Transactional(readOnly = true)
    public DepartmentDescendantsVO descendants(Long departmentId, boolean includeSelf, LocalDateTime effectiveTime) {
        ensureHistoricalAccess(effectiveTime);
        LocalDateTime at = effectiveTime == null ? LocalDateTime.now() : effectiveTime;
        Snapshot snapshot = snapshot(at, "org:dept:view", effectiveTime != null);
        OrganizationNode root = snapshot.nodes().values().stream()
                .filter(node -> OrganizationNodeType.DEPARTMENT.name().equals(node.getNodeType()))
                .filter(node -> snapshot.historical() || OrganizationNodeStatus.ACTIVE.name().equals(node.getStatus()))
                .filter(node -> Objects.equals(node.getBusinessId(), departmentId)).findFirst()
                .orElseThrow(() -> new BusinessException(OrganizationErrorCode.PARENT_DEPARTMENT_NOT_FOUND, "部门不存在"));
        if (!allowed(snapshot.scope(), departmentId)) {
            throw new BusinessException(202002, "无权访问该部门范围");
        }
        OrganizationNodeRelation rootRelation = snapshot.relations().stream()
                .filter(relation -> Objects.equals(relation.getChildNodeId(), root.getId())).findFirst()
                .orElseThrow(() -> new BusinessException(OrganizationErrorCode.ORGANIZATION_DATA_INCONSISTENT, "部门缺少有效组织关系"));
        List<Long> ids = snapshot.relations().stream()
                .filter(relation -> relation.getNodePath().startsWith(rootRelation.getNodePath()))
                .map(relation -> snapshot.nodes().get(relation.getChildNodeId()))
                .filter(Objects::nonNull)
                .filter(node -> OrganizationNodeType.DEPARTMENT.name().equals(node.getNodeType()))
                .filter(node -> snapshot.historical() || OrganizationNodeStatus.ACTIVE.name().equals(node.getStatus()))
                .map(OrganizationNode::getBusinessId)
                .filter(id -> allowed(snapshot.scope(), id))
                .filter(id -> includeSelf || !Objects.equals(id, departmentId))
                .toList();
        return new DepartmentDescendantsVO(departmentId, ids, at, versionService.currentVersion());
    }

    private Snapshot snapshot(LocalDateTime at, String permission, boolean historical) {
        return snapshot(at, dataScopeGateway.resolve(permission), historical);
    }

    private Snapshot snapshot(LocalDateTime at, ResolvedDataScope scope, boolean historical) {
        List<OrganizationNodeRelation> relations = relationMapper.selectEffectiveAt(at);
        Set<Long> nodeIds = relations.stream().map(OrganizationNodeRelation::getChildNodeId).collect(Collectors.toSet());
        nodeIds.addAll(relations.stream().map(OrganizationNodeRelation::getParentNodeId).filter(Objects::nonNull).toList());
        Map<Long, OrganizationNode> nodes = nodeIds.isEmpty() ? Map.of()
                : nodeMapper.selectIncludingDeletedByIds(nodeIds).stream().collect(Collectors.toMap(OrganizationNode::getId, Function.identity()));
        Map<Long, Department> departments = departmentMapper.selectAllIncludingDeleted().stream()
                .collect(Collectors.toMap(Department::getId, Function.identity()));
        return new Snapshot(relations, nodes, departments, scope, historical);
    }

    private Map<Long, OrganizationNodeVO> nodeViews(Snapshot snapshot, boolean includeEmployees, Set<String> statuses,
                                                     LocalDateTime effectiveTime) {
        List<Long> employeeIds = snapshot.nodes().values().stream()
                .filter(node -> OrganizationNodeType.EMPLOYEE.name().equals(node.getNodeType()))
                .map(OrganizationNode::getBusinessId).toList();
        List<Long> managerIds = snapshot.departments().values().stream().map(Department::getManagerId)
                .filter(Objects::nonNull).toList();
        Set<Long> summaryIds = new LinkedHashSet<>(employeeIds);
        summaryIds.addAll(managerIds);
        Map<Long, EmployeeSummary> employees = employeeGateway.batchSummaries(summaryIds, effectiveTime);
        Map<Long, OrganizationNodeRelation> relations = snapshot.relations().stream()
                .collect(Collectors.toMap(OrganizationNodeRelation::getChildNodeId, Function.identity(), (left, right) -> left));
        Map<Long, List<OrganizationNodeRelation>> relationsByParent = snapshot.relations().stream()
                .filter(relation -> relation.getParentNodeId() != null)
                .collect(Collectors.groupingBy(OrganizationNodeRelation::getParentNodeId));
        Map<Long, OrganizationNodeVO> result = new LinkedHashMap<>();
        for (OrganizationNode node : snapshot.nodes().values()) {
            if (!snapshot.historical() && !OrganizationNodeStatus.ACTIVE.name().equals(node.getStatus())) continue;
            OrganizationNodeRelation relation = relations.get(node.getId());
            if (relation == null) continue;
            if (OrganizationNodeType.DEPARTMENT.name().equals(node.getNodeType())) {
                Department department = snapshot.departments().get(node.getBusinessId());
                if (department == null || !allowed(snapshot.scope(), department.getId())) continue;
                EmployeeSummary manager = department.getManagerId() == null ? null : employees.get(department.getManagerId());
                List<OrganizationNodeRelation> directRelations = relationsByParent.getOrDefault(node.getId(), List.of());
                int childDepartments = (int) directRelations.stream().map(item -> snapshot.nodes().get(item.getChildNodeId()))
                        .filter(Objects::nonNull).filter(item -> OrganizationNodeType.DEPARTMENT.name().equals(item.getNodeType())).count();
                int directEmployees = (int) directRelations.stream().map(item -> snapshot.nodes().get(item.getChildNodeId()))
                        .filter(Objects::nonNull).filter(item -> OrganizationNodeType.EMPLOYEE.name().equals(item.getNodeType()))
                        .map(item -> employees.get(item.getBusinessId())).filter(Objects::nonNull)
                        .filter(item -> statuses.contains(item.employmentStatus())).count();
                int totalEmployees = (int) snapshot.relations().stream()
                        .filter(item -> item.getNodePath().startsWith(relation.getNodePath()))
                        .map(item -> snapshot.nodes().get(item.getChildNodeId())).filter(Objects::nonNull)
                        .filter(item -> OrganizationNodeType.EMPLOYEE.name().equals(item.getNodeType()))
                        .map(item -> employees.get(item.getBusinessId())).filter(Objects::nonNull)
                        .filter(item -> statuses.contains(item.employmentStatus())).count();
                result.put(node.getId(), new OrganizationNodeVO(node.getId(), node.getNodeType(), node.getBusinessId(),
                        relation.getParentNodeId(), department.getName(), department.getCode(), department.getManagerId(),
                        manager == null ? null : manager.name(), null, null, null, null, false,
                        relation.getSortOrder(), relation.getNodeLevel(), relation.getDepartmentLevel(), !directRelations.isEmpty(),
                        childDepartments, directEmployees, totalEmployees,
                        OrganizationNodeVO.emptyChildren()));
            } else if (includeEmployees) {
                EmployeeSummary employee = employees.get(node.getBusinessId());
                if (employee == null || !statuses.contains(employee.employmentStatus())
                        || !allowed(snapshot.scope(), employee.departmentId())) continue;
                OrganizationNode parentNode = relation.getParentNodeId() == null
                        ? null : snapshot.nodes().get(relation.getParentNodeId());
                Department parentDepartment = parentNode == null ? null : snapshot.departments().get(parentNode.getBusinessId());
                if (parentDepartment == null || !Objects.equals(parentDepartment.getId(), employee.departmentId())) {
                    throw new BusinessException(OrganizationErrorCode.ORGANIZATION_DATA_INCONSISTENT,
                            "员工档案部门归属与当前组织关系不一致");
                }
                boolean manager = parentDepartment != null && Objects.equals(parentDepartment.getManagerId(), employee.employeeId());
                result.put(node.getId(), new OrganizationNodeVO(node.getId(), node.getNodeType(), node.getBusinessId(),
                        relation.getParentNodeId(), employee.name(), null, null, null, employee.employeeNo(), employee.positionName(),
                        employee.jobLevel(), employee.employmentStatus(), manager, relation.getSortOrder(), relation.getNodeLevel(), null,
                        false, 0, 0, 0,
                        OrganizationNodeVO.emptyChildren()));
            }
        }
        return result;
    }

    private OrganizationNodeVO buildNode(OrganizationNodeRelation relation, Map<Long, OrganizationNodeVO> visible,
                                         Map<Long, List<OrganizationNodeRelation>> children, int remainingDepth,
                                         Set<Long> visited) {
        OrganizationNodeVO node = visible.get(relation.getChildNodeId());
        if (node == null || !visited.add(node.nodeId())) return null;
        if (remainingDepth <= 1 || OrganizationNodeType.EMPLOYEE.name().equals(node.nodeType())) return node;
        List<OrganizationNodeVO> childViews = children.getOrDefault(node.nodeId(), List.of()).stream()
                .sorted(relationComparator())
                .map(child -> buildNode(child, visible, children, remainingDepth - 1, new HashSet<>(visited)))
                .filter(Objects::nonNull).toList();
        return node.withChildren(childViews);
    }

    private List<DepartmentVO> buildDepartmentTree(Snapshot snapshot) {
        Map<Long, OrganizationNodeRelation> relationByChild = snapshot.relations().stream()
                .collect(Collectors.toMap(OrganizationNodeRelation::getChildNodeId, Function.identity(), (left, right) -> left));
        Set<Long> visibleNodeIds = snapshot.nodes().values().stream()
                .filter(node -> OrganizationNodeType.DEPARTMENT.name().equals(node.getNodeType()))
                .filter(node -> snapshot.historical() || OrganizationNodeStatus.ACTIVE.name().equals(node.getStatus()))
                .filter(node -> snapshot.departments().containsKey(node.getBusinessId()))
                .filter(node -> allowed(snapshot.scope(), node.getBusinessId()))
                .map(OrganizationNode::getId).collect(Collectors.toSet());
        Map<Long, List<OrganizationNodeRelation>> children = new LinkedHashMap<>();
        snapshot.relations().stream().filter(relation -> visibleNodeIds.contains(relation.getChildNodeId()))
                .forEach(relation -> children.computeIfAbsent(relation.getParentNodeId(), ignored -> new ArrayList<>())
                        .add(relation));
        return snapshot.relations().stream()
                .filter(relation -> visibleNodeIds.contains(relation.getChildNodeId()))
                .filter(relation -> relation.getParentNodeId() == null || !visibleNodeIds.contains(relation.getParentNodeId()))
                .sorted(relationComparator())
                .map(relation -> buildDepartment(relation, snapshot, children, new HashSet<>()))
                .filter(Objects::nonNull).toList();
    }

    private List<AttendanceDepartmentCandidateVO> flattenDepartmentCandidates(List<DepartmentVO> roots) {
        List<AttendanceDepartmentCandidateVO> result = new ArrayList<>();
        for (DepartmentVO department : roots) {
            result.add(new AttendanceDepartmentCandidateVO(department.id(), department.name(), "ACTIVE"));
            result.addAll(flattenDepartmentCandidates(department.children()));
        }
        return result;
    }

    private DepartmentVO buildDepartment(OrganizationNodeRelation relation, Snapshot snapshot,
                                          Map<Long, List<OrganizationNodeRelation>> children,
                                          Set<Long> visited) {
        if (!visited.add(relation.getChildNodeId())) return null;
        OrganizationNode node = snapshot.nodes().get(relation.getChildNodeId());
        if (node == null) return null;
        Department department = snapshot.departments().get(node.getBusinessId());
        if (department == null) return null;
        OrganizationNode parentNode = relation.getParentNodeId() == null
                ? null : snapshot.nodes().get(relation.getParentNodeId());
        Department parent = parentNode == null ? null : snapshot.departments().get(parentNode.getBusinessId());
        List<DepartmentVO> childViews = children.getOrDefault(node.getId(), List.of()).stream()
                .sorted(relationComparator())
                .map(child -> buildDepartment(child, snapshot, children, new HashSet<>(visited)))
                .filter(Objects::nonNull).toList();
        return new DepartmentVO(department.getId(), department.getName(), department.getCode(),
                parent == null ? null : parent.getId(), parent == null ? null : parent.getName(),
                departmentPath(relation, snapshot.nodes()), relation.getDepartmentLevel(), department.getManagerId(), null,
                relation.getSortOrder(), department.getDescription(), 0, department.getCreateTime(),
                department.getUpdateTime(), childViews);
    }

    private String departmentPath(OrganizationNodeRelation relation, Map<Long, OrganizationNode> nodes) {
        StringBuilder path = new StringBuilder("/");
        for (String part : relation.getNodePath().split("/")) {
            if (part.isBlank()) continue;
            OrganizationNode node = nodes.get(Long.parseLong(part));
            if (node != null && OrganizationNodeType.DEPARTMENT.name().equals(node.getNodeType())) {
                path.append(node.getBusinessId()).append('/');
            }
        }
        return path.toString();
    }

    private Set<String> normalizeEmployeeStatuses(Set<String> statuses) {
        if (statuses == null || statuses.isEmpty()) return DEFAULT_EMPLOYEE_STATUSES;
        Set<String> normalized = statuses.stream().filter(Objects::nonNull)
                .map(value -> value.trim().toUpperCase(Locale.ROOT)).collect(Collectors.toCollection(LinkedHashSet::new));
        if (normalized.isEmpty() || !ALLOWED_EMPLOYEE_STATUSES.containsAll(normalized)) {
            throw new BusinessException(OrganizationErrorCode.ORGANIZATION_DATA_INCONSISTENT, "员工状态筛选值无效");
        }
        return normalized;
    }

    private void ensureHistoricalAccess(LocalDateTime effectiveTime) {
        if (effectiveTime != null) {
            dataScopeGateway.resolve("org:tree:history:view");
        }
    }

    private boolean allowed(ResolvedDataScope scope, Long departmentId) {
        return scope.all() || (departmentId != null && scope.departmentIds().contains(departmentId));
    }

    private String scopeHash(ResolvedDataScope scope) {
        String raw = scope.all() + ":" + scope.self() + ":" + scope.departmentIds().stream().sorted().toList();
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(raw.getBytes(StandardCharsets.UTF_8));
            return java.util.HexFormat.of().formatHex(digest, 0, 12);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }

    private boolean contains(String value, String normalized) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(normalized);
    }

    private List<Long> ancestorIds(OrganizationNodeRelation relation) {
        if (relation == null) return List.of();
        String[] parts = relation.getNodePath().split("/");
        List<Long> ids = new ArrayList<>();
        for (String part : parts) {
            if (!part.isBlank()) ids.add(Long.parseLong(part));
        }
        if (!ids.isEmpty()) ids.removeLast();
        return ids;
    }

    private Comparator<OrganizationNodeRelation> relationComparator() {
        return Comparator.comparing(OrganizationNodeRelation::getSortOrder).thenComparing(OrganizationNodeRelation::getId);
    }

    private int compare(OrganizationNodeRelation relation, Cursor cursor) {
        int order = Integer.compare(relation.getSortOrder(), cursor.sortOrder());
        return order != 0 ? order : Long.compare(relation.getId(), cursor.id());
    }

    private String encodeCursor(OrganizationNodeRelation relation) {
        String raw = relation.getSortOrder() + ":" + relation.getId();
        return Base64.getUrlEncoder().withoutPadding().encodeToString(raw.getBytes(StandardCharsets.UTF_8));
    }

    private Cursor decodeCursor(String cursor) {
        if (cursor == null || cursor.isBlank()) return null;
        try {
            String raw = new String(Base64.getUrlDecoder().decode(cursor), StandardCharsets.UTF_8);
            String[] parts = raw.split(":", 2);
            return new Cursor(Integer.parseInt(parts[0]), Long.parseLong(parts[1]));
        } catch (RuntimeException exception) {
            throw new BusinessException(OrganizationErrorCode.ORGANIZATION_DATA_INCONSISTENT, "分页游标无效");
        }
    }

    private record Cursor(int sortOrder, long id) {
    }

    private record Snapshot(List<OrganizationNodeRelation> relations, Map<Long, OrganizationNode> nodes,
                            Map<Long, Department> departments, ResolvedDataScope scope, boolean historical) {
    }

    public record DepartmentTreeCache(List<DepartmentVO> records) {
    }
}

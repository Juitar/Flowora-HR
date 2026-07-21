package com.flowora.hr.modules.organization.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.organization.constant.OrganizationErrorCode;
import com.flowora.hr.modules.organization.dto.CreatePositionRequest;
import com.flowora.hr.modules.organization.dto.UpdatePositionRequest;
import com.flowora.hr.modules.organization.entity.Department;
import com.flowora.hr.modules.organization.entity.Position;
import com.flowora.hr.modules.organization.enums.PositionSequence;
import com.flowora.hr.modules.organization.integration.CurrentOperatorProvider;
import com.flowora.hr.modules.organization.integration.EmployeeOrganizationGateway;
import com.flowora.hr.modules.organization.mapper.DepartmentMapper;
import com.flowora.hr.modules.organization.mapper.PositionMapper;
import com.flowora.hr.modules.organization.service.OrganizationOutboxService;
import com.flowora.hr.modules.organization.service.OrganizationCacheService;
import com.flowora.hr.modules.organization.service.OrganizationVersionService;
import com.flowora.hr.modules.organization.service.PositionService;
import com.flowora.hr.modules.organization.vo.PositionVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PositionServiceImpl implements PositionService {
    private final PositionMapper positionMapper;
    private final DepartmentMapper departmentMapper;
    private final OrganizationVersionService versionService;
    private final OrganizationOutboxService outboxService;
    private final EmployeeOrganizationGateway employeeGateway;
    private final CurrentOperatorProvider operatorProvider;
    private final OrganizationCacheService cacheService;

    @Override
    @Transactional
    public PositionVO create(CreatePositionRequest request) {
        long operatorId = operatorProvider.operatorId();
        long revision = versionService.lockAndIncrement(operatorId);
        PositionSequence sequence = PositionSequence.parse(request.sequence());
        sequence.validateLevelRange(request.levelRange());
        validateDepartment(request.departmentId());
        validateParent(null, request.parentPositionId());
        ensureNameUnique(null, request.name(), sequence.name(), request.departmentId());

        Position position = new Position();
        position.setId(IdWorker.getId());
        position.setName(request.name().trim());
        position.setSequence(sequence.name());
        position.setDepartmentId(request.departmentId());
        position.setParentPositionId(request.parentPositionId());
        position.setLevelRange(request.levelRange());
        position.setDefaultProbation(request.defaultProbation());
        position.setDescription(request.description());
        position.setIsDeleted(0);
        position.setCreatorId(operatorId);
        position.setUpdaterId(operatorId);
        positionMapper.insert(position);
        outboxService.recordChange("POSITION_CREATED", versionService.encode(revision), LocalDateTime.now(),
                request.departmentId() == null ? Set.of() : Set.of(request.departmentId()), Set.of(),
                "position-create-" + position.getId(), operatorId);
        return toVO(position, mapsFor(List.of(position)));
    }

    @Override
    @Transactional
    public void update(Long id, UpdatePositionRequest request) {
        long operatorId = operatorProvider.operatorId();
        long revision = versionService.lockAndIncrement(operatorId);
        Position position = requirePosition(id);
        String sequenceValue = request.sequence() == null ? position.getSequence() : request.sequence();
        String range = request.levelRange() == null ? position.getLevelRange() : request.levelRange();
        PositionSequence sequence = PositionSequence.parse(sequenceValue);
        sequence.validateLevelRange(range);
        Long departmentId = request.departmentId() == null ? position.getDepartmentId() : request.departmentId();
        Long parentId = request.parentPositionId() == null ? position.getParentPositionId() : request.parentPositionId();
        validateDepartment(departmentId);
        validateParent(id, parentId);
        ensureNameUnique(id, request.name() == null ? position.getName() : request.name(), sequence.name(), departmentId);

        if (request.name() != null) position.setName(request.name().trim());
        position.setSequence(sequence.name());
        position.setDepartmentId(departmentId);
        position.setParentPositionId(parentId);
        position.setLevelRange(range);
        if (request.defaultProbation() != null) position.setDefaultProbation(request.defaultProbation());
        if (request.description() != null) position.setDescription(request.description());
        position.setUpdaterId(operatorId);
        ensureUpdated(positionMapper.updateById(position));
        outboxService.recordChange("POSITION_UPDATED", versionService.encode(revision), LocalDateTime.now(),
                departmentId == null ? Set.of() : Set.of(departmentId), Set.of(),
                "position-update-" + id + "-" + revision, operatorId);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        long operatorId = operatorProvider.operatorId();
        long revision = versionService.lockAndIncrement(operatorId);
        Position position = requirePosition(id);
        long references = employeeGateway.countActivePositionReferences(id);
        if (references > 0) {
            throw new BusinessException(OrganizationErrorCode.POSITION_REFERENCED,
                    "该职位被" + references + "名员工引用，无法删除");
        }
        Long childCount = positionMapper.selectCount(new LambdaQueryWrapper<Position>()
                .eq(Position::getParentPositionId, id));
        if (childCount > 0) {
            throw new BusinessException(OrganizationErrorCode.POSITION_PARENT_INVALID, "该职位仍有下级职位，无法删除");
        }
        position.setUpdaterId(operatorId);
        ensureUpdated(positionMapper.updateById(position));
        ensureUpdated(positionMapper.deleteById(id));
        outboxService.recordChange("POSITION_DELETED", versionService.encode(revision), LocalDateTime.now(),
                position.getDepartmentId() == null ? Set.of() : Set.of(position.getDepartmentId()), Set.of(),
                "position-delete-" + id + "-" + revision, operatorId);
    }

    @Override
    @Transactional(readOnly = true)
    public PositionVO get(Long id) {
        Position position = requirePosition(id);
        return toVO(position, mapsFor(List.of(position)));
    }

    @Override
    @Transactional(readOnly = true)
    public List<PositionVO> list(String sequence, Long departmentId, String keyword) {
        String cacheKey = "pos:list:" + versionService.currentVersion() + ":"
                + Objects.toString(sequence, "all") + ":" + Objects.toString(departmentId, "all") + ":"
                + Objects.toString(keyword, "all");
        var cached = cacheService.get(cacheKey, PositionListCache.class);
        if (cached.isPresent()) return cached.get().records();
        LambdaQueryWrapper<Position> query = new LambdaQueryWrapper<Position>()
                .eq(StringUtils.hasText(sequence), Position::getSequence,
                        StringUtils.hasText(sequence) ? PositionSequence.parse(sequence).name() : null)
                .eq(departmentId != null, Position::getDepartmentId, departmentId)
                .like(StringUtils.hasText(keyword), Position::getName, keyword == null ? null : keyword.trim())
                .orderByAsc(Position::getSequence, Position::getName, Position::getId);
        List<Position> positions = positionMapper.selectList(query);
        LookupMaps maps = mapsFor(positions);
        List<PositionVO> result = positions.stream()
                .filter(position -> position.getDepartmentId() == null || maps.departments().containsKey(position.getDepartmentId()))
                .map(position -> toVO(position, maps)).toList();
        cacheService.put(cacheKey, new PositionListCache(result), Duration.ofHours(1));
        return result;
    }

    private LookupMaps mapsFor(List<Position> positions) {
        List<Long> departmentIds = positions.stream().map(Position::getDepartmentId).filter(Objects::nonNull).distinct().toList();
        List<Long> parentIds = positions.stream().map(Position::getParentPositionId).filter(Objects::nonNull).distinct().toList();
        Map<Long, Department> departments = departmentIds.isEmpty() ? Map.of()
                : departmentMapper.selectBatchIds(departmentIds).stream().collect(Collectors.toMap(Department::getId, Function.identity()));
        Map<Long, Position> parents = parentIds.isEmpty() ? Map.of()
                : positionMapper.selectBatchIds(parentIds).stream().collect(Collectors.toMap(Position::getId, Function.identity()));
        return new LookupMaps(departments, parents);
    }

    private PositionVO toVO(Position position, LookupMaps maps) {
        Department department = position.getDepartmentId() == null ? null
                : maps.departments().get(position.getDepartmentId());
        Position parent = position.getParentPositionId() == null ? null
                : maps.parents().get(position.getParentPositionId());
        return new PositionVO(position.getId(), position.getName(), position.getSequence(), position.getDepartmentId(),
                department == null ? null : department.getName(), position.getParentPositionId(),
                parent == null ? null : parent.getName(), position.getLevelRange(), position.getDefaultProbation(),
                position.getDescription(), position.getCreateTime());
    }

    private void validateDepartment(Long departmentId) {
        if (departmentId != null && departmentMapper.selectById(departmentId) == null) {
            throw new BusinessException(OrganizationErrorCode.DEPARTMENT_NOT_FOUND, "部门不存在");
        }
    }

    private void validateParent(Long currentId, Long parentId) {
        if (parentId == null) return;
        Position parent = positionMapper.selectById(parentId);
        if (parent == null || Objects.equals(currentId, parentId)) throw invalidParent();
        Long cursor = parent.getParentPositionId();
        int guard = 0;
        while (cursor != null && guard++ < 100) {
            if (Objects.equals(cursor, currentId)) throw invalidParent();
            Position ancestor = positionMapper.selectById(cursor);
            if (ancestor == null) throw invalidParent();
            cursor = ancestor.getParentPositionId();
        }
        if (guard >= 100) throw invalidParent();
    }

    private void ensureNameUnique(Long id, String name, String sequence, Long departmentId) {
        LambdaQueryWrapper<Position> query = new LambdaQueryWrapper<Position>()
                .eq(Position::getName, name.trim())
                .eq(Position::getSequence, sequence)
                .eq(departmentId != null, Position::getDepartmentId, departmentId)
                .isNull(departmentId == null, Position::getDepartmentId)
                .ne(id != null, Position::getId, id);
        if (positionMapper.selectCount(query) > 0) {
            throw new BusinessException(OrganizationErrorCode.POSITION_NAME_EXISTS, "该部门和序列下已存在同名职位");
        }
    }

    private Position requirePosition(Long id) {
        Position position = positionMapper.selectById(id);
        if (position == null) {
            throw new BusinessException(OrganizationErrorCode.POSITION_NOT_FOUND, "职位不存在");
        }
        return position;
    }

    private BusinessException invalidParent() {
        return new BusinessException(OrganizationErrorCode.POSITION_PARENT_INVALID, "上级职位无效");
    }

    private void ensureUpdated(int rows) {
        if (rows != 1) {
            throw new BusinessException(OrganizationErrorCode.ORGANIZATION_VERSION_CONFLICT,
                    "职位数据已变更，请刷新后重试");
        }
    }

    private record LookupMaps(Map<Long, Department> departments, Map<Long, Position> parents) {
    }

    public record PositionListCache(List<PositionVO> records) {
    }
}

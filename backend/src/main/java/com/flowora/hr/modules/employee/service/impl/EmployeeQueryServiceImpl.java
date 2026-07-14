package com.flowora.hr.modules.employee.service.impl;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper; import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.flowora.hr.common.exception.BusinessException; import com.flowora.hr.common.result.PageResult;
import com.flowora.hr.modules.employee.constant.EmployeeErrorCode; import com.flowora.hr.modules.employee.crypto.*;
import com.flowora.hr.modules.employee.dto.*; import com.flowora.hr.modules.employee.entity.*; import com.flowora.hr.modules.employee.integration.*;
import com.flowora.hr.modules.employee.mapper.*; import com.flowora.hr.modules.employee.service.EmployeeQueryService; import com.flowora.hr.modules.employee.vo.*;
import com.flowora.hr.modules.organization.integration.EmployeeSummary; import lombok.RequiredArgsConstructor; import org.springframework.stereotype.Service;
import java.time.*; import java.util.*; import java.util.stream.Collectors;
@Service @RequiredArgsConstructor
public class EmployeeQueryServiceImpl implements EmployeeQueryService {
 private static final Set<String> SORTS=Set.of("hireDate","employeeNo","name");
 private static final Set<String> FLOW=Set.of("departmentId","positionId","jobLevel","directReportId","phone","workLocation");
 private final EmployeeMapper employeeMapper; private final EmployeePersonalInfoMapper personalMapper; private final EmployeeWorkInfoMapper workMapper;
 private final EmployeeSalaryInfoMapper salaryMapper; private final EmployeeChangeLogMapper changeMapper; private final EmployeeAccessGateway accessGateway;
 private final EmployeeCryptoService crypto;
 public EmployeePageVO page(EmployeeListQuery q){
  if(q.page()<1||q.pageSize()<1||q.pageSize()>200||!SORTS.contains(q.sortField())||!Set.of("ASC","DESC").contains(q.sortOrder())) throw new BusinessException(EmployeeErrorCode.ENUM_INVALID,"分页或排序参数无效");
  EmployeeAccessContext access=accessGateway.resolve("emp:detail:view",null); require(access);
  List<Long> depts=scopeDepartments(q.departmentIds(),access); Page<EmployeeListItemVO> page=new Page<>(q.page(),q.pageSize());
  var result=employeeMapper.selectEmployeePage(page,q.keyword(),depts,q.positionIds(),q.statuses(),q.jobLevels(),q.hireDateStart(),q.hireDateEnd(),q.sortField(),q.sortOrder(),access.selfEmployeeId());
  result.getRecords().forEach(v->v.setPhone(access.sensitiveView()?v.getPhone():SensitiveMasker.phone(v.getPhone())));
  return new EmployeePageVO(result.getTotal(),q.page(),q.pageSize(),result.getRecords(),permissions(access));
 }
 public EmployeeDetailVO detail(Long id){
  EmployeeAccessContext access=accessGateway.resolve("emp:detail:view",id); require(access); Employee e=required(id);
  EmployeePersonalInfo p=personalMapper.selectOne(new LambdaQueryWrapper<EmployeePersonalInfo>().eq(EmployeePersonalInfo::getEmployeeId,id));
  EmployeeWorkInfo w=workMapper.selectOne(new LambdaQueryWrapper<EmployeeWorkInfo>().eq(EmployeeWorkInfo::getEmployeeId,id));
  EmployeeSalaryInfo s=salaryMapper.selectOne(new LambdaQueryWrapper<EmployeeSalaryInfo>().eq(EmployeeSalaryInfo::getEmployeeId,id)
    .le(EmployeeSalaryInfo::getEffectiveStartDate,LocalDate.now()).and(x->x.isNull(EmployeeSalaryInfo::getEffectiveEndDate).or().ge(EmployeeSalaryInfo::getEffectiveEndDate,LocalDate.now())).last("LIMIT 1"));
  String idCard=p==null?null:crypto.decrypt(p.getIdCard()); String bank=s==null?null:crypto.decrypt(s.getBankAccount());
  var pv=p==null?null:new EmployeeDetailVO.PersonalInfo(p.getName(),p.getGender(),access.sensitiveView()?p.getPhone():SensitiveMasker.phone(p.getPhone()),p.getEmail(),access.sensitiveView()?idCard:SensitiveMasker.idCard(idCard),p.getBirthday(),p.getRegisteredAddress(),p.getCurrentAddress(),p.getEmergencyContact(),SensitiveMasker.phone(p.getEmergencyPhone()));
  var wv=w==null?null:new EmployeeDetailVO.WorkInfo(w.getDepartmentId(),w.getPositionId(),w.getJobLevel(),w.getDirectReportId(),w.getWorkLocation(),w.getEffectiveStartDate());
  var sv=s==null||!access.sensitiveView()?null:new EmployeeDetailVO.SalaryInfo(s.getContractType(),s.getContractExpireDate(),s.getProbationRatio(),s.getSalaryAccountId(),s.getBaseSalary(),s.getPositionAllowance(),s.getPerformanceBase(),SensitiveMasker.bankCard(bank),s.getBankName());
  return new EmployeeDetailVO(e.getId(),e.getEmployeeNo(),e.getUserId(),e.getAccountStatus(),e.getStatus(),e.getHireDate(),e.getHireType(),e.getVersion(),pv,wv,sv);
 }
 public FieldPermissionsVO editableFields(Long id){EmployeeAccessContext a=accessGateway.resolve("emp:detail:view",id);require(a);return permissions(a);}
 public PageResult<EmployeeChangeLogView> changeLogs(Long id,long page,long size){EmployeeAccessContext a=accessGateway.resolve("emp:detail:view",id);require(a);required(id);Page<EmployeeChangeLog> p=changeMapper.selectPage(new Page<>(page,size),new LambdaQueryWrapper<EmployeeChangeLog>().eq(EmployeeChangeLog::getEmployeeId,id).orderByDesc(EmployeeChangeLog::getCreateTime));return new PageResult<>(p.getTotal(),page,size,p.getRecords().stream().map(v->new EmployeeChangeLogView(v.getId(),v.getFieldName(),v.getFieldDesc(),v.getOldValue(),v.getNewValue(),v.getChangeType(),v.getOperatorId(),v.getCreateTime())).toList());}
 public Map<Long,EmployeeSummary> batchSummaries(Collection<Long> ids,LocalDateTime at){if(ids.size()>500)throw new BusinessException(EmployeeErrorCode.ENUM_INVALID,"单次最多查询500名员工");Map<Long,EmployeeSummary> result=new HashMap<>();for(Employee e:employeeMapper.selectBatchIds(ids)){EmployeePersonalInfo p=personalMapper.selectOne(new LambdaQueryWrapper<EmployeePersonalInfo>().eq(EmployeePersonalInfo::getEmployeeId,e.getId()));EmployeeWorkInfo w=workMapper.selectOne(new LambdaQueryWrapper<EmployeeWorkInfo>().eq(EmployeeWorkInfo::getEmployeeId,e.getId()));if(p!=null&&w!=null)result.put(e.getId(),new EmployeeSummary(e.getId(),e.getEmployeeNo(),p.getName(),w.getDepartmentId(),w.getPositionId(),null,w.getJobLevel(),com.flowora.hr.modules.employee.enums.EmployeeStatus.of(e.getStatus()).name()));}return result;}
 public List<SalaryProfileVO> batchSalaryProfiles(SalaryProfileBatchQuery q){if(q.effectiveDate().isBefore(LocalDate.now()))throw new BusinessException(EmployeeErrorCode.EFFECTIVE_DATE_INVALID,"仅支持查询当前及未来薪资档案");List<EmployeeSalaryInfo> rows=salaryMapper.selectList(new LambdaQueryWrapper<EmployeeSalaryInfo>().in(EmployeeSalaryInfo::getEmployeeId,q.employeeIds()).le(EmployeeSalaryInfo::getEffectiveStartDate,q.effectiveDate()).and(x->x.isNull(EmployeeSalaryInfo::getEffectiveEndDate).or().ge(EmployeeSalaryInfo::getEffectiveEndDate,q.effectiveDate())));Map<Long,EmployeeSalaryInfo> map=rows.stream().collect(Collectors.toMap(EmployeeSalaryInfo::getEmployeeId,v->v,(a,b)->a));return q.employeeIds().stream().map(id->{var s=map.get(id);return s==null?new SalaryProfileVO(id,false,"指定日期无有效薪资档案",null,null,null,null,null,null,null,null,null,null,null):new SalaryProfileVO(id,true,null,s.getSalaryAccountId(),s.getBaseSalary(),s.getPositionAllowance(),s.getPerformanceBase(),s.getProbationRatio(),s.getSocialSecurityBase(),s.getSocialSecurityRate(),s.getHousingFundBase(),s.getHousingFundRate(),s.getEffectiveStartDate(),s.getEffectiveEndDate());}).toList();}
 private Employee required(Long id){Employee e=employeeMapper.selectById(id);if(e==null)throw new BusinessException(EmployeeErrorCode.NOT_FOUND,"员工不存在");return e;}
 private void require(EmployeeAccessContext a){if(a==null||!a.allowed())throw new BusinessException(EmployeeErrorCode.ACCESS_FORBIDDEN,"无权访问员工档案");}
 private List<Long> scopeDepartments(List<Long> requested,EmployeeAccessContext a){if(a.all()||a.selfEmployeeId()!=null)return requested;Set<Long>s=new HashSet<>(a.departmentIds()==null?Set.of():a.departmentIds());if(requested!=null&&!requested.isEmpty())s.retainAll(requested);return s.isEmpty()?List.of(-1L):new ArrayList<>(s);}
 private FieldPermissionsVO permissions(EmployeeAccessContext a){Set<String> view=a.viewableFields()==null?Set.of():a.viewableFields();Set<String> edit=a.editableFields()==null?Set.of():a.editableFields();Set<String> flow=new HashSet<>(FLOW);flow.retainAll(view);Set<String> read=new HashSet<>(view);read.removeAll(edit);return new FieldPermissionsVO(view,edit,read,flow);}
}

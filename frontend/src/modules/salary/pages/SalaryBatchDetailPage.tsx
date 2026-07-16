import { useMemo, useState } from 'react'
import { Alert, Button, Card, Descriptions, Input, message, Modal, Popconfirm, Space, Table, Tabs, Tag, Tooltip } from 'antd'
import { ArrowLeftOutlined, DeleteOutlined, PlusOutlined, ReloadOutlined } from '@ant-design/icons'
import dayjs from 'dayjs'
import { Link, useParams } from 'react-router-dom'
import { SalaryShell } from '../components/SalaryShell'
import { SalaryState } from '../components/SalaryState'
import { salaryApi, SalaryApiError } from '../api/salaryApi'
import { useSalaryQuery } from '../hooks/useSalaryQuery'
import type { SalaryAdjustment, SalaryAttempt, SalaryBatch, SalaryDetail } from '../types/salary'
import { batchStatusMeta, money } from './SalaryBatchesPage'
import { useAuthStore } from '../../auth/store'
import { hasAnySalaryPermission, salaryPermissions } from '../permissions'
import { SensitiveAmount } from '../components/AmountPrivacy'

type Operation = 'CALCULATE' | 'SUBMIT' | 'PUBLISH' | 'PAID' | 'ARCHIVE' | 'CANCEL'

const operationTitle: Record<Operation, string> = { CALCULATE: '计算/恢复批次', SUBMIT: '提交审批', PUBLISH: '发布工资条', PAID: '确认实发', ARCHIVE: '归档批次', CANCEL: '撤销批次' }
const operationPermissions: Record<Operation, readonly string[]> = {
  CALCULATE: salaryPermissions.batchCalculate,
  SUBMIT: salaryPermissions.batchSubmit,
  PUBLISH: salaryPermissions.batchPublish,
  PAID: salaryPermissions.batchPublish,
  ARCHIVE: salaryPermissions.batchPublish,
  CANCEL: salaryPermissions.batchCancel,
}

export default function SalaryBatchDetailPage() {
  const permissions = useAuthStore((state) => state.permissions)
  const canCalculate = hasAnySalaryPermission(permissions, salaryPermissions.batchCalculate)
  const canSubmit = hasAnySalaryPermission(permissions, salaryPermissions.batchSubmit)
  const canPublish = hasAnySalaryPermission(permissions, salaryPermissions.batchPublish)
  const canCancel = hasAnySalaryPermission(permissions, salaryPermissions.batchCancel)
  const { batchId = '' } = useParams()
  const [operation, setOperation] = useState<Operation>()
  const [operationText, setOperationText] = useState('')
  const [acting, setActing] = useState(false)
  const query = useSalaryQuery((signal) => salaryApi.batchDetails(batchId, signal), [batchId])
  const batch = query.state.data?.batch

  const execute = async () => {
    if (!batch || !operation) return
    if (!hasAnySalaryPermission(permissions, operationPermissions[operation])) {
      message.error('当前账号没有执行该操作的权限')
      setOperation(undefined)
      return
    }
    if ((operation === 'CANCEL' || operation === 'PAID' || (operation === 'CALCULATE' && ['FAILED', 'BLOCKED', 'REJECTED'].includes(batch.status))) && !operationText.trim()) {
      message.error(operation === 'PAID' ? '请填写支付流水参考号' : '请填写原因或处理说明'); return
    }
    setActing(true)
    try {
      if (operation === 'CALCULATE') await salaryApi.calculate(batch.id, batch.version, operationText.trim() || undefined)
      if (operation === 'SUBMIT') await salaryApi.submit(batch.id, batch.version)
      if (operation === 'PUBLISH') await salaryApi.publish(batch.id, batch.version)
      if (operation === 'PAID') await salaryApi.markPaid(batch.id, batch.version, operationText.trim())
      if (operation === 'ARCHIVE') await salaryApi.archive(batch.id, batch.version)
      if (operation === 'CANCEL') await salaryApi.cancel(batch.id, batch.version, operationText.trim())
      message.success(`${operationTitle[operation]}成功`); setOperation(undefined); setOperationText(''); query.retry()
    } catch (error) {
      const detail = error instanceof SalaryApiError ? error.message : '操作失败'
      message.error(error instanceof SalaryApiError && error.kind === 'conflict' ? `${detail}，页面已刷新` : detail)
      if (error instanceof SalaryApiError && error.kind === 'conflict') query.retry()
    } finally { setActing(false) }
  }

  const actionButtons = useMemo(() => {
    if (!batch) return null
    const buttons = []
    if (canCalculate && ['DRAFT', 'FAILED', 'BLOCKED', 'REJECTED'].includes(batch.status)) buttons.push(<Button key="calc" type="primary" onClick={() => setOperation('CALCULATE')}>{batch.status === 'DRAFT' ? '开始计算' : '人工恢复'}</Button>)
    if (canSubmit && batch.status === 'CALCULATED') buttons.push(<Button key="submit" type="primary" onClick={() => setOperation('SUBMIT')}>提交审批</Button>)
    if (canPublish && batch.status === 'APPROVED') buttons.push(<Button key="publish" type="primary" onClick={() => setOperation('PUBLISH')}>发布工资条</Button>)
    if (canPublish && batch.status === 'PUBLISHED') buttons.push(<Button key="paid" type="primary" onClick={() => setOperation('PAID')}>确认实发</Button>)
    if (canPublish && batch.status === 'PAID') buttons.push(<Button key="archive" type="primary" onClick={() => setOperation('ARCHIVE')}>归档</Button>)
    if (canCancel && ['DRAFT', 'FAILED', 'BLOCKED', 'CALCULATED', 'REJECTED'].includes(batch.status)) buttons.push(<Button key="cancel" danger onClick={() => setOperation('CANCEL')}>撤销批次</Button>)
    if (batch.status === 'APPROVING') buttons.push(<Tooltip key="approval" title="需先在审批中心取消流程，待回调进入驳回状态后再撤销。"><Button disabled>正在审批</Button></Tooltip>)
    return <Space wrap>{buttons}</Space>
  }, [batch, canCalculate, canCancel, canPublish, canSubmit])

  const deleteAdjustment = async (adjustment: SalaryAdjustment) => {
    if (!batch) return
    setActing(true)
    try { await salaryApi.deleteAdjustment(batch.id, adjustment.id, batch.version); message.success('调整项已删除，批次已返回草稿'); query.retry() }
    catch (error) { message.error(error instanceof SalaryApiError ? error.message : '删除失败') }
    finally { setActing(false) }
  }

  return <SalaryShell title={batch?.batchName ?? '薪资批次详情'} description="查看计算快照、薪资明细、计算尝试与人工调整；并发冲突由系统自动保护。" extra={<Space><Button icon={<ArrowLeftOutlined />}><Link to="/salary/batches">返回批次</Link></Button><Button icon={<ReloadOutlined />} onClick={query.retry} /></Space>}>
    <SalaryState status={query.state.status} message={query.state.message} onRetry={query.retry}>
      {batch && <>
        {batch.lastFailureMessage && <Alert className="salary-inline-notice" showIcon type={batch.status === 'BLOCKED' ? 'error' : 'warning'} message={batch.lastFailureType ?? '最近失败'} description={batch.lastFailureMessage} />}
        <section className="salary-batch-summary"><Card bordered={false}><span>应发合计</span><strong><SensitiveAmount value={batch.totalGrossSalary} formatter={money} /></strong></Card><Card bordered={false}><span>扣减与个税</span><strong><SensitiveAmount value={batch.totalDeduction == null && batch.totalTax == null ? null : Number(batch.totalDeduction ?? 0) + Number(batch.totalTax ?? 0)} formatter={money} /></strong></Card><Card bordered={false}><span>实发合计</span><strong><SensitiveAmount value={batch.totalNetSalary} formatter={money} /></strong></Card><Card bordered={false}><span>批次状态</span><Tag color={batchStatusMeta[batch.status]?.color}>{batchStatusMeta[batch.status]?.label ?? batch.status}</Tag></Card></section>
        <section className="salary-workspace-card"><div className="salary-detail-header"><Descriptions column={{ xs: 1, sm: 2, lg: 4 }} size="small" items={[{ key: 'month', label: '薪资月份', children: batch.salaryMonth }, { key: 'code', label: '业务编码', children: batch.businessCode }, { key: 'scope', label: '员工范围', children: batch.employeeScope }, { key: 'version', label: '当前版本', children: batch.version }]} />{actionButtons}</div><Tabs items={[
          { key: 'details', label: `薪资明细 ${query.state.data?.details.length ?? 0}`, children: <Table<SalaryDetail> rowKey={(row) => String(row.id)} dataSource={query.state.data?.details ?? []} columns={[{ title: '员工 ID', dataIndex: 'employeeId', render: (value) => String(value) }, { title: '薪资项', render: (_, row) => <div><strong>{row.itemName}</strong><small className="salary-cell-note">{row.itemCode}</small></div> }, { title: '金额', dataIndex: 'amount', align: 'right', render: (value) => <SensitiveAmount value={value} formatter={money} /> }, { title: '来源', dataIndex: 'sourceType', render: (value) => <Tag>{value}</Tag> }, { title: '备注', dataIndex: 'remark', render: (value) => value || '--' }]} pagination={{ pageSize: 20 }} scroll={{ x: 820 }} /> },
          { key: 'attempts', label: `计算尝试 ${query.state.data?.attempts.length ?? 0}`, children: <Table<SalaryAttempt> rowKey={(row) => String(row.id)} dataSource={query.state.data?.attempts ?? []} columns={[{ title: '轮次', dataIndex: 'attemptNo' }, { title: '触发方式', dataIndex: 'triggerType' }, { title: '状态', dataIndex: 'status', render: (value) => <Tag color={value === 'SUCCESS' ? 'success' : value === 'FAILED' ? 'error' : 'processing'}>{value}</Tag> }, { title: '失败类型', dataIndex: 'failureType', render: (value) => value || '--' }, { title: '处理说明', dataIndex: 'handlingRemark', render: (value) => value || '--' }, { title: '开始时间', dataIndex: 'startedTime', render: (value) => value ? dayjs(value).format('MM-DD HH:mm:ss') : '--' }, { title: '结束时间', dataIndex: 'finishedTime', render: (value) => value ? dayjs(value).format('MM-DD HH:mm:ss') : '--' }]} pagination={false} scroll={{ x: 940 }} /> },
          { key: 'adjustments', label: `人工调整 ${query.state.data?.adjustments.length ?? 0}`, children: <>{canCalculate && <div className="salary-tab-actions"><Tooltip title="需要员工账套与可编辑薪资项候选契约，当前不允许手填 ID。"><Button disabled icon={<PlusOutlined />}>新增调整</Button></Tooltip></div>}<Table<SalaryAdjustment> rowKey={(row) => String(row.id)} dataSource={query.state.data?.adjustments ?? []} columns={[{ title: '员工 ID', dataIndex: 'employeeId', render: (value) => String(value) }, { title: '薪资项', dataIndex: 'itemCode' }, { title: '调整前', dataIndex: 'beforeAmount', align: 'right', render: (value) => <SensitiveAmount value={value} formatter={money} /> }, { title: '调整后', dataIndex: 'afterAmount', align: 'right', render: (value) => <SensitiveAmount value={value} formatter={money} /> }, { title: '原因', dataIndex: 'reason' }, { title: '操作', render: (_, row) => canCalculate && ['CALCULATED', 'REJECTED'].includes(batch.status) ? <Popconfirm title="删除后批次将返回草稿，是否继续？" onConfirm={() => deleteAdjustment(row)}><Button danger type="link" icon={<DeleteOutlined />} loading={acting}>删除</Button></Popconfirm> : '--' }]} pagination={false} scroll={{ x: 900 }} /></> },
        ]} /></section>
      </>}
    </SalaryState>
    <Modal title={operation ? operationTitle[operation] : ''} open={Boolean(operation)} onCancel={() => { setOperation(undefined); setOperationText('') }} onOk={execute} confirmLoading={acting} okButtonProps={{ danger: operation === 'CANCEL' }} okText="确认执行">
      {operation === 'CALCULATE' && batch && ['FAILED', 'BLOCKED', 'REJECTED'].includes(batch.status) && <Input.TextArea rows={4} maxLength={500} showCount placeholder="请填写人工排障或重新计算说明" value={operationText} onChange={(event) => setOperationText(event.target.value)} />}
      {operation === 'PAID' && <Input maxLength={128} placeholder="请填写支付流水参考号" value={operationText} onChange={(event) => setOperationText(event.target.value)} />}
      {operation === 'CANCEL' && <><Alert showIcon type="warning" message="撤销将释放本批次考勤锁、回撤个税累计贡献并逻辑删除未发布工资条。" /><Input.TextArea className="salary-operation-text" rows={4} maxLength={500} showCount placeholder="请填写撤销原因" value={operationText} onChange={(event) => setOperationText(event.target.value)} /></>}
      {operation === 'ARCHIVE' && <Alert showIcon type="warning" message="归档后批次将最终锁定" description="确认已完成实际发薪后再归档。归档后不能继续调整、撤销或重新计算。" />}
      {operation && !['CALCULATE', 'PAID', 'CANCEL', 'ARCHIVE'].includes(operation) && <p>系统会在提交时再次校验批次状态，避免重复或冲突操作。</p>}
    </Modal>
  </SalaryShell>
}

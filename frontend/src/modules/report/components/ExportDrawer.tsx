import { useEffect, useState } from 'react'
import { Alert, Button, DatePicker, Descriptions, Drawer, message, Select, Space, Spin, Steps, Tag } from 'antd'
import { DownloadOutlined, ReloadOutlined } from '@ant-design/icons'
import dayjs, { type Dayjs } from 'dayjs'
import axios from 'axios'
import { reportApi, ReportApiError } from '../api/reportApi'
import type { ExportTask, Identifier, ReportView } from '../types/report'
import { fileApi } from '../../../shared/files/fileApi'

const running = new Set(['PENDING', 'RUNNING'])
const reportOptions = [
  { value: 'HR_OVERVIEW', label: 'HR 概览' },
  { value: 'ATTENDANCE_MONTHLY', label: '考勤月报' },
  { value: 'COST_ANALYSIS', label: '人力成本' },
  { value: 'SALARY_DETAIL', label: '薪资明细' },
  { value: 'SALARY_BANK_PAYMENT', label: '银行代发' },
]

const optionValuesByView: Record<ReportView, string[]> = {
  hr: ['HR_OVERVIEW'],
  attendance: ['ATTENDANCE_MONTHLY'],
  salary: ['COST_ANALYSIS', 'SALARY_DETAIL', 'SALARY_BANK_PAYMENT'],
  department: [],
  decision: [],
}

const reportTypeLabels = Object.fromEntries(reportOptions.map((option) => [option.value, option.label]))

function defaultType(view: ReportView) {
  if (view === 'hr') return 'HR_OVERVIEW'
  if (view === 'attendance') return 'ATTENDANCE_MONTHLY'
  if (view === 'salary') return 'COST_ANALYSIS'
  return 'ATTENDANCE_MONTHLY'
}

export function ExportDrawer({ view, month, caliber, taskId, onTaskIdChange, onClose }: {
  view: ReportView
  month: string
  caliber: string
  taskId?: Identifier
  onTaskIdChange: (id?: Identifier) => void
  onClose: () => void
}) {
  const [reportType, setReportType] = useState(defaultType(view))
  const [paymentDate, setPaymentDate] = useState<Dayjs>(dayjs())
  const [creating, setCreating] = useState(false)
  const [task, setTask] = useState<ExportTask>()
  const [loadingTask, setLoadingTask] = useState(Boolean(taskId))
  const visibleOptions = reportOptions.filter((option) => optionValuesByView[view].includes(option.value))

  useEffect(() => {
    setReportType(defaultType(view))
  }, [view])

  useEffect(() => {
    if (!taskId) { setTask(undefined); setLoadingTask(false); return }
    const controller = new AbortController()
    let timeout: number | undefined
    const poll = async () => {
      try {
        const next = await reportApi.exportTask(taskId, controller.signal)
        if (controller.signal.aborted) return
        setTask(next); setLoadingTask(false)
        if (running.has(next.status)) timeout = window.setTimeout(poll, 2000)
      } catch (error) {
        if (controller.signal.aborted || axios.isCancel(error)) return
        setLoadingTask(false)
        message.error(error instanceof ReportApiError ? error.message : '导出任务加载失败')
      }
    }
    void poll()
    return () => { controller.abort(); if (timeout) window.clearTimeout(timeout) }
  }, [taskId])

  const create = async () => {
    if (reportType === 'SALARY_BANK_PAYMENT' && !paymentDate) { message.error('请选择付款日期'); return }
    setCreating(true)
    try {
      const queryParams: Record<string, unknown> = { month, employeeIds: [], departmentIds: [] }
      if (['COST_ANALYSIS', 'SALARY_DETAIL'].includes(reportType)) queryParams.caliber = caliber
      if (reportType === 'SALARY_BANK_PAYMENT') queryParams.paymentDate = paymentDate.format('YYYY-MM-DD')
      const created = await reportApi.createExport(reportType, queryParams)
      setTask(created); onTaskIdChange(created.id); message.success('导出任务已创建')
    } catch (error) { message.error(error instanceof ReportApiError ? error.message : '创建导出失败') }
    finally { setCreating(false) }
  }

  const retry = async () => {
    if (!task) return
    try { const retried = await reportApi.retryExport(task.id); setTask(retried); onTaskIdChange(retried.id); message.success('任务已重新入队') }
    catch (error) { message.error(error instanceof ReportApiError ? error.message : '重试失败') }
  }

  const download = async () => {
    if (!task?.fileId) return
    try {
      const url = await fileApi.downloadUrl(String(task.fileId))
      const link = document.createElement('a')
      link.href = url
      link.rel = 'noopener'
      document.body.appendChild(link)
      link.click()
      link.remove()
    } catch (error) {
      message.error(error instanceof Error ? error.message : '下载链接获取失败')
    }
  }

  const step = task?.status === 'SUCCESS' ? 2 : task?.status === 'FAILED' ? 1 : task?.status === 'RUNNING' ? 1 : 0
  return <Drawer title="异步报表导出" width={520} open onClose={onClose} extra={taskId ? <Button onClick={() => onTaskIdChange(undefined)}>新建任务</Button> : undefined}>
    {!taskId && <section className="report-export-form"><label>报表类型</label><Select value={reportType} onChange={setReportType} options={visibleOptions} /><label>数据月份</label><Tag>{month}</Tag>{['COST_ANALYSIS', 'SALARY_DETAIL'].includes(reportType) && <><label>成本口径</label><Tag>{caliber}</Tag></>}{reportType === 'SALARY_BANK_PAYMENT' && <><label>付款日期</label><DatePicker allowClear={false} value={paymentDate} onChange={(value) => value && setPaymentDate(value)} /><Alert showIcon type="warning" message="银行代发资料按付款日期取有效版本" description="任务创建时冻结付款日期与授权范围；任何银行资料缺失都会阻断整份文件。" /></>}<Button type="primary" loading={creating} onClick={create}>创建导出任务</Button></section>}
    {taskId && loadingTask && <div className="report-export-loading"><Spin /><span>正在加载任务</span></div>}
    {task && <section className="report-task-detail"><Steps current={step} status={task.status === 'FAILED' ? 'error' : 'process'} items={[{ title: '已创建' }, { title: '生成文件' }, { title: '已完成' }]} /><Descriptions column={1} size="small" items={[{ key: 'id', label: '任务 ID', children: String(task.id) }, { key: 'type', label: '报表类型', children: reportTypeLabels[task.reportType] ?? task.reportType }, { key: 'status', label: '任务状态', children: <Tag color={task.status === 'SUCCESS' ? 'success' : task.status === 'FAILED' ? 'error' : 'processing'}>{task.status}</Tag> }, { key: 'created', label: '创建时间', children: dayjs(task.createTime).format('YYYY-MM-DD HH:mm:ss') }, { key: 'expire', label: '过期时间', children: task.expireTime ? dayjs(task.expireTime).format('YYYY-MM-DD HH:mm:ss') : '--' }]} />{task.status === 'FAILED' && <Alert showIcon type="error" message={task.errorCode || '导出失败'} description={task.errorMessage || '任务未生成文件'} action={<Button size="small" icon={<ReloadOutlined />} onClick={retry}>重试</Button>} />}{task.status === 'SUCCESS' && <Alert showIcon type="success" message="报表文件已生成" description={task.fileId ? '文件将通过后端签名地址下载，并在下载时再次校验权限。' : '当前任务未绑定文件。'} action={task.fileId ? <Button size="small" type="primary" icon={<DownloadOutlined />} onClick={() => void download()}>下载文件</Button> : undefined} />}</section>}
  </Drawer>
}

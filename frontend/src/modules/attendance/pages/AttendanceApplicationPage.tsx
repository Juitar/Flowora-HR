import { ArrowLeftOutlined, CalendarOutlined, CheckCircleOutlined, ClockCircleOutlined, FileDoneOutlined } from '@ant-design/icons'
import { Alert, Button, DatePicker, Form, Input, InputNumber, Result, Select, Space, Typography, message } from 'antd'
import dayjs, { type Dayjs } from 'dayjs'
import { useEffect, useRef, useState } from 'react'
import { Link, useLocation, useNavigate } from 'react-router-dom'
import { profilePaths } from '../../../app/routePaths'
import HeroArtwork from '../../../assets/illustrations/heroes/hero_main2.svg?react'
import { attendanceApi } from '../api/attendanceApi'
import { aiApi } from '../../ai/api'
import { AttachmentField } from '../../../shared/files/AttachmentField'
import { fileApi } from '../../../shared/files/api'
import type { AttachmentMeta } from '../../../shared/files/types'
import type { AttendanceApplicationResult } from '../types/attendance'
import '../styles/attendance.css'

type ApplicationKind = 'leave' | 'overtime' | 'repair'
type FormValues = {
  leaveType?: 'ANNUAL' | 'SICK' | 'PERSONAL' | 'MARRIAGE' | 'MATERNITY' | 'BEREAVEMENT' | 'COMP_TIME'
  period?: [Dayjs, Dayjs]
  durationHours?: number
  convertType?: 'PAY' | 'COMP_TIME'
  repairTime?: Dayjs
  checkType?: 'ON_DUTY' | 'OFF_DUTY'
  reason: string
}

const copy = {
  leave: { eyebrow: 'LEAVE REQUEST', title: '请假申请', description: '选择假期类型和实际请假时段，系统会按工作日历校验可分配时长。', icon: <CalendarOutlined /> },
  overtime: { eyebrow: 'OVERTIME REQUEST', title: '加班申请', description: '登记实际加班时段与结算方式，审批通过后再进入考勤汇总。', icon: <ClockCircleOutlined /> },
  repair: { eyebrow: 'CHECK-IN REPAIR', title: '补卡申请', description: '补充遗漏的上班或下班打卡。每个自然月最多提交两次。', icon: <FileDoneOutlined /> },
} as const

const leaveTypes = [
  { value: 'ANNUAL', label: '年假' }, { value: 'SICK', label: '病假' }, { value: 'PERSONAL', label: '事假' },
  { value: 'MARRIAGE', label: '婚假' }, { value: 'MATERNITY', label: '产假' },
  { value: 'BEREAVEMENT', label: '丧假' }, { value: 'COMP_TIME', label: '调休' },
]

export default function AttendanceApplicationPage({ kind }: { kind: ApplicationKind }) {
  const [form] = Form.useForm<FormValues>()
  const [submitting, setSubmitting] = useState(false)
  const [result, setResult] = useState<AttendanceApplicationResult>()
  const [attachments, setAttachments] = useState<AttachmentMeta[]>([])
  const [attachmentBindingError, setAttachmentBindingError] = useState<string | null>(null)
  const idempotency = useRef<{ fingerprint: string; requestId: string }>()
  const navigate = useNavigate()
  const location = useLocation()
  const meta = copy[kind]

  useEffect(() => {
    const token = (location.state as { aiPrefillToken?: string } | null)?.aiPrefillToken
    if (!token) return
    let cancelled = false
    void aiApi.consumePrefill(token).then((prefill) => {
      if (cancelled || !matchesPrefill(kind, prefill.actionType)) return
      const payload = prefill.payload
      let dateOnlyPrefill = false
      if (kind === 'leave' || kind === 'overtime') {
        const start = readDate(payload.startTime) ?? readDateOnly(payload.startDate, 'start')
        const end = readDate(payload.endTime) ?? readDateOnly(payload.endDate, 'end')
        dateOnlyPrefill = Boolean(start && end && (!payload.startTime || !payload.endTime))
        form.setFieldsValue({ period: start && end ? [start, end] : undefined, durationHours: numberValue(payload.durationHours), reason: stringValue(payload.reason), ...(kind === 'leave' ? { leaveType: leaveTypeValue(payload.leaveType) } : { convertType: convertTypeValue(payload.convertType) }) })
      } else {
        form.setFieldsValue({ repairTime: readDate(payload.repairTime), checkType: checkTypeValue(payload.checkType), reason: stringValue(payload.reason) })
      }
      message.info(dateOnlyPrefill ? '已载入日期，请补充并核对具体时刻、时长和原因' : '已载入 AI 草稿，请核对后自行提交')
    }).catch((error) => { if (!cancelled) message.error(error instanceof Error ? error.message : 'AI 草稿预填失败') }).finally(() => {
      if (!cancelled) navigate(location.pathname, { replace: true, state: null })
    })
    return () => { cancelled = true }
  }, [form, kind, location.pathname, location.state, navigate])

  const bindUploadedAttachment = async (application: AttendanceApplicationResult) => {
    const attachment = attachments[0]
    if (!attachment) return
    if (!application.processInstanceId) {
      setAttachmentBindingError('申请已提交，但未返回审批流程编号，附件暂未绑定。')
      return
    }
    try {
      await fileApi.bind(attachment.id, { businessType: 'PROCESS_INSTANCE', businessId: application.processInstanceId })
      setAttachmentBindingError(null)
    } catch (error) {
      setAttachmentBindingError(error instanceof Error ? `申请已提交，但附件绑定失败：${error.message}` : '申请已提交，但附件绑定失败。')
    }
  }

  const submit = async () => {
    const values = await form.validateFields()
    const fingerprint = JSON.stringify(serialize(values))
    if (idempotency.current?.fingerprint !== fingerprint) {
      idempotency.current = { fingerprint, requestId: crypto.randomUUID() }
    }
    setSubmitting(true)
    try {
      const requestId = idempotency.current.requestId
      let response: AttendanceApplicationResult
      if (kind === 'leave') {
        const [start, end] = values.period!
        response = await attendanceApi.submitLeave({
          leaveType: values.leaveType!, startTime: localDateTime(start), endTime: localDateTime(end),
          durationHours: values.durationHours!, reason: values.reason.trim(), attachmentId: attachments[0]?.id, requestId,
        })
      } else if (kind === 'overtime') {
        const [start, end] = values.period!
        response = await attendanceApi.submitOvertime({
          startTime: localDateTime(start), endTime: localDateTime(end), durationHours: values.durationHours!,
          convertType: values.convertType!, reason: values.reason.trim(), requestId,
        })
      } else {
        const repairTime = values.repairTime!
        response = await attendanceApi.submitRepair({
          workDate: repairTime.format('YYYY-MM-DD'), checkType: values.checkType!,
          repairTime: localDateTime(repairTime), reason: values.reason.trim(), requestId,
        })
      }
      if (kind === 'leave') await bindUploadedAttachment(response)
      setResult(response)
      message.success(`${meta.title}已提交`)
    } catch (error) {
      message.error(error instanceof Error ? error.message : '申请提交失败，请稍后重试')
    } finally {
      setSubmitting(false)
    }
  }

  return <main className="attendance-self-service-page">
    <section className="attendance-self-service-hero" aria-labelledby="attendance-application-title">
      <div className="attendance-self-service-copy"><span>{meta.eyebrow}</span><h1 id="attendance-application-title">{meta.title}</h1><p>{meta.description}</p></div>
      <div className="attendance-self-service-art" aria-hidden="true"><HeroArtwork /></div>
    </section>
    <section className="attendance-application-layout">
      <aside className="attendance-application-guide">
        <div className="attendance-application-icon">{meta.icon}</div>
        <Typography.Title level={3}>提交前确认</Typography.Title>
        <ol><li>时间和时长与实际情况一致</li><li>原因清楚，便于审批人判断</li><li>提交后前往审批中心查看进度</li></ol>
      </aside>
      <section className="attendance-application-form-card">
        {result ? <>
          <Result status="success" icon={<CheckCircleOutlined />} title={`${meta.title}已进入审批`} subTitle={`申请单号：${result.businessCode} · 当前状态：${result.approvalStatus}`} extra={<Space wrap><Button type="primary" onClick={() => navigate('/approvals?tab=mine')}>查看审批进度</Button><Button onClick={() => { setResult(undefined); form.resetFields(); setAttachments([]); setAttachmentBindingError(null); idempotency.current = undefined }}>继续申请</Button><Button onClick={() => navigate(profilePaths.attendance)}>返回我的考勤</Button></Space>} />
          {attachmentBindingError && <Alert type="warning" showIcon message="附件尚未完成绑定" description={attachmentBindingError} action={<Button size="small" onClick={() => void bindUploadedAttachment(result)}>重试绑定</Button>} />}
        </> : <>
          <div className="attendance-application-form-heading"><div><span>APPLICATION FORM</span><Typography.Title level={2}>填写申请信息</Typography.Title></div><Link to={profilePaths.attendance}><ArrowLeftOutlined /> 返回我的考勤</Link></div>
          <Form form={form} layout="vertical" requiredMark="optional" onFinish={() => void submit()}>
            {kind === 'leave' && <Form.Item name="leaveType" label="假期类型" rules={[{ required: true, message: '请选择假期类型' }]}><Select placeholder="选择年假、病假或其他假期" options={leaveTypes} /></Form.Item>}
            {(kind === 'leave' || kind === 'overtime') && <Form.Item name="period" label={kind === 'leave' ? '请假起止时间' : '加班起止时间'} rules={[{ required: true, message: '请选择起止时间' }, { validator: (_, value?: [Dayjs, Dayjs]) => !value || value[1].isAfter(value[0]) ? Promise.resolve() : Promise.reject(new Error('结束时间必须晚于开始时间')) }]}><DatePicker.RangePicker showTime format="YYYY-MM-DD HH:mm" /></Form.Item>}
            {(kind === 'leave' || kind === 'overtime') && <Form.Item name="durationHours" label={kind === 'leave' ? '申请时长（小时）' : '加班时长（小时）'} extra={kind === 'leave' ? '请按实际工作时长填写；跨日申请每个工作日最多分配 8 小时。' : '不能超过所选起止时间的实际跨度。'} rules={[{ required: true, message: '请输入申请时长' }]}><InputNumber min={0.5} step={0.5} precision={2} /></Form.Item>}
            {kind === 'overtime' && <Form.Item name="convertType" label="结算方式" rules={[{ required: true, message: '请选择结算方式' }]}><Select options={[{ value: 'PAY', label: '计算加班费' }, { value: 'COMP_TIME', label: '转为调休余额' }]} /></Form.Item>}
            {kind === 'repair' && <Form.Item name="repairTime" label="补卡时间" rules={[{ required: true, message: '请选择补卡日期和时间' }]}><DatePicker showTime format="YYYY-MM-DD HH:mm" disabledDate={(date) => date.isAfter(dayjs(), 'day')} /></Form.Item>}
            {kind === 'repair' && <Form.Item name="checkType" label="补卡类型" rules={[{ required: true, message: '请选择补卡类型' }]}><Select options={[{ value: 'ON_DUTY', label: '上班卡' }, { value: 'OFF_DUTY', label: '下班卡' }]} /></Form.Item>}
            <Form.Item name="reason" label="申请原因" rules={[{ required: true, whitespace: true, message: '请填写申请原因' }, { max: 500, message: '申请原因不能超过 500 字' }]}><Input.TextArea rows={5} maxLength={500} showCount placeholder="请说明具体情况，避免只填写“有事”等模糊内容" /></Form.Item>
            {kind === 'leave' && <Form.Item label="附件（可选）" extra="支持 PDF、图片、Office 文档和 ZIP，单个文件不超过 20MB。"><AttachmentField scope={{ visibility: 'PRIVATE' }} value={attachments} onChange={setAttachments} maxCount={1} allowRemove /></Form.Item>}
            <div className="attendance-application-actions"><Button onClick={() => navigate(profilePaths.attendance)}>取消</Button><Button type="primary" htmlType="submit" loading={submitting}>提交{meta.title}</Button></div>
          </Form>
        </>}
      </section>
    </section>
  </main>
}

function localDateTime(value: Dayjs): string { return value.format('YYYY-MM-DDTHH:mm:ss') }
function readDate(value: unknown): Dayjs | undefined { return typeof value === 'string' && dayjs(value).isValid() ? dayjs(value) : undefined }
function readDateOnly(value: unknown, edge: 'start' | 'end'): Dayjs | undefined { const parsed = readDate(value); return parsed ? edge === 'start' ? parsed.startOf('day') : parsed.endOf('day') : undefined }
function stringValue(value: unknown): string | undefined { return typeof value === 'string' ? value : undefined }
function numberValue(value: unknown): number | undefined { return typeof value === 'number' && Number.isFinite(value) ? value : undefined }
function leaveTypeValue(value: unknown): FormValues['leaveType'] { return ['ANNUAL', 'SICK', 'PERSONAL', 'MARRIAGE', 'MATERNITY', 'BEREAVEMENT', 'COMP_TIME'].includes(String(value)) ? String(value) as FormValues['leaveType'] : undefined }
function convertTypeValue(value: unknown): FormValues['convertType'] { return value === 'PAY' || value === 'COMP_TIME' ? value : undefined }
function checkTypeValue(value: unknown): FormValues['checkType'] { return value === 'ON_DUTY' || value === 'OFF_DUTY' ? value : undefined }
function matchesPrefill(kind: ApplicationKind, action: string): boolean { return (kind === 'leave' && action === 'LEAVE_DRAFT') || (kind === 'overtime' && action === 'OVERTIME_DRAFT') || (kind === 'repair' && action === 'REPAIR_DRAFT') }
function serialize(values: FormValues): Record<string, unknown> {
  return { ...values, period: values.period?.map(localDateTime), repairTime: values.repairTime ? localDateTime(values.repairTime) : undefined, reason: values.reason?.trim() }
}

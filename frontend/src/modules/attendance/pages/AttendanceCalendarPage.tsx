import { useMemo, useState } from 'react'
import { Badge, Button, Calendar, Drawer, Form, Input, message, Radio, Space, Tag } from 'antd'
import { EditOutlined, LeftOutlined, RightOutlined } from '@ant-design/icons'
import type { Dayjs } from 'dayjs'
import dayjs from 'dayjs'
import { AttendanceShell } from '../components/AttendanceShell'
import { AttendanceState } from '../components/AttendanceState'
import { attendanceApi, AttendanceApiError } from '../api/attendanceApi'
import { useAttendanceQuery } from '../hooks/useAttendanceQuery'
import type { WorkCalendarDay, WorkCalendarPayload } from '../types/attendance'
import { useAuthStore } from '../../auth/store'
import { attendancePermissions, hasAnyAttendancePermission } from '../permissions'

const dayTypeLabel: Record<string, { label: string; status: 'success' | 'default' | 'warning' | 'processing' }> = {
  WORKDAY: { label: '工作日', status: 'success' },
  REST_DAY: { label: '休息日', status: 'default' },
  HOLIDAY: { label: '节假日', status: 'warning' },
  ADJUSTED_WORKDAY: { label: '调休上班', status: 'processing' },
}

export default function AttendanceCalendarPage() {
  const permissions = useAuthStore((state) => state.permissions)
  const canManage = hasAnyAttendancePermission(permissions, attendancePermissions.groupManage)
  const [month, setMonth] = useState(dayjs().startOf('month'))
  const [selectedDate, setSelectedDate] = useState<Dayjs>()
  const [saving, setSaving] = useState(false)
  const [form] = Form.useForm<WorkCalendarPayload>()
  const query = useAttendanceQuery((signal) => attendanceApi.calendar(month.format('YYYY-MM'), signal), [month.format('YYYY-MM')])
  const dateMap = useMemo(() => new Map((query.state.data ?? []).map((item) => [item.calendarDate, item])), [query.state.data])
  const today = dayjs()
  const calendarValue = selectedDate ?? (month.isSame(today, 'month') ? today : month.startOf('month'))

  const openDate = (date: Dayjs) => {
    if (!canManage) return
    if (date.month() !== month.month()) return
    const current = dateMap.get(date.format('YYYY-MM-DD'))
    setSelectedDate(date)
    form.setFieldsValue({
      calendarDate: date.format('YYYY-MM-DD'),
      dayType: current?.dayType ?? (date.day() === 0 || date.day() === 6 ? 'REST_DAY' : 'WORKDAY'),
      holidayName: current?.holidayName ?? '',
      remark: current?.remark ?? '',
    })
  }

  const save = async () => {
    if (!selectedDate) return
    const values = await form.validateFields()
    const existing = dateMap.get(selectedDate.format('YYYY-MM-DD'))
    setSaving(true)
    try {
      if (existing) await attendanceApi.updateCalendar(existing.id, values)
      else await attendanceApi.saveCalendar([values])
      message.success('日历已保存')
      setSelectedDate(undefined)
      query.retry()
    } catch (error) {
      message.error(error instanceof AttendanceApiError ? error.message : '保存失败')
    } finally {
      setSaving(false)
    }
  }

  return (
    <AttendanceShell title="工作日历" description="显式配置优先；未配置日期由后端按工作日规则统一判定。" extra={
      <Space><Button icon={<LeftOutlined />} onClick={() => setMonth((value) => value.subtract(1, 'month'))} /><Tag>{month.format('YYYY 年 MM 月')}</Tag><Button icon={<RightOutlined />} onClick={() => setMonth((value) => value.add(1, 'month'))} /></Space>
    }>
      <section className="attendance-workspace-card attendance-calendar-card">
        <AttendanceState status={query.state.status === 'empty' ? 'success' : query.state.status} message={query.state.message} onRetry={query.retry}>
          <div className="attendance-calendar-legend">
            {Object.entries(dayTypeLabel).map(([key, value]) => <Badge key={key} status={value.status} text={value.label} />)}
            <span>{canManage ? '点击日期编辑当天配置' : '当前账号仅可查看工作日历'}</span>
          </div>
          <Calendar
            value={calendarValue}
            fullscreen
            headerRender={() => null}
            onSelect={openDate}
            cellRender={(date) => {
              const item = dateMap.get(date.format('YYYY-MM-DD'))
              if (date.month() !== month.month()) return null
              const fallback = date.day() === 0 || date.day() === 6 ? 'REST_DAY' : 'WORKDAY'
              const meta = dayTypeLabel[item?.dayType ?? fallback] ?? { label: item?.dayType ?? fallback, status: 'default' as const }
              return <div className={`attendance-calendar-cell${date.isSame(today, 'day') ? ' is-today' : ''}`}><Badge status={meta.status} text={meta.label} />{date.isSame(today, 'day') && <small>今天</small>}{item?.holidayName && <small>{item.holidayName}</small>}{canManage && item && <EditOutlined aria-hidden="true" />}</div>
            }}
          />
        </AttendanceState>
      </section>
      <Drawer title={`${selectedDate?.format('YYYY-MM-DD') ?? ''} 日历配置`} width={460} open={canManage && Boolean(selectedDate)} onClose={() => setSelectedDate(undefined)} extra={<Button type="primary" loading={saving} onClick={save}>保存</Button>}>
        <Form form={form} layout="vertical">
          <Form.Item name="calendarDate" label="日期"><Input disabled /></Form.Item>
          <Form.Item name="dayType" label="日期类型" rules={[{ required: true, message: '请选择日期类型' }]}>
            <Radio.Group options={Object.entries(dayTypeLabel).map(([value, item]) => ({ value, label: item.label }))} />
          </Form.Item>
          <Form.Item name="holidayName" label="节日名称"><Input maxLength={100} /></Form.Item>
          <Form.Item name="remark" label="备注"><Input.TextArea rows={4} maxLength={500} showCount /></Form.Item>
        </Form>
      </Drawer>
    </AttendanceShell>
  )
}

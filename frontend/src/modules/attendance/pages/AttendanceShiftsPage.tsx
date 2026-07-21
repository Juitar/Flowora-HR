import { useEffect, useState } from 'react'
import { Button, DatePicker, Drawer, Form, Input, message, Select, Space, Table, Tag, TimePicker } from 'antd'
import { EditOutlined, PlusOutlined, ReloadOutlined } from '@ant-design/icons'
import dayjs, { type Dayjs } from 'dayjs'
import { AttendanceShell } from '../components/AttendanceShell'
import { AttendanceState } from '../components/AttendanceState'
import { attendanceApi, AttendanceApiError } from '../api/attendanceApi'
import { useAttendanceQuery } from '../hooks/useAttendanceQuery'
import type { EmployeeShift, Identifier } from '../types/attendance'
import { useAuthStore } from '../../auth/store'
import { attendancePermissions, hasAnyAttendancePermission } from '../permissions'
import { EmployeeCandidateSelect } from '../components/AttendanceCandidateSelect'
import { attendanceShiftStatusLabel, attendanceWorkTypeLabel } from '../displayLabels'

interface ShiftForm { employeeId: Identifier; shiftDate: Dayjs; attendanceGroupId: Identifier; shiftType: string; onDutyTime?: Dayjs; offDutyTime?: Dayjs; status: string; remark?: string }

export default function AttendanceShiftsPage() {
  const permissions = useAuthStore((state) => state.permissions)
  const canManage = hasAnyAttendancePermission(permissions, attendancePermissions.groupManage)
  const [month, setMonth] = useState(dayjs().startOf('month'))
  const [page, setPage] = useState(1)
  const [editing, setEditing] = useState<EmployeeShift>()
  const [open, setOpen] = useState(false)
  const [saving, setSaving] = useState(false)
  const [today, setToday] = useState(() => dayjs().startOf('day'))
  const [form] = Form.useForm<ShiftForm>()
  useEffect(() => {
    let timer = 0
    const scheduleNextDay = () => {
      const now = dayjs()
      timer = window.setTimeout(() => {
        setToday(dayjs().startOf('day'))
        scheduleNextDay()
      }, Math.max(1_000, now.add(1, 'day').startOf('day').diff(now) + 1_000))
    }
    scheduleNextDay()
    return () => window.clearTimeout(timer)
  }, [])
  const query = useAttendanceQuery((signal) => attendanceApi.shifts({ month: month.format('YYYY-MM'), page, size: 20 }, signal), [month.format('YYYY-MM'), page])
  const groups = useAttendanceQuery((signal) => attendanceApi.groups({ page: 1, size: 200, status: 'ENABLED' }, signal), [])
  const showCreate = () => { setEditing(undefined); form.resetFields(); form.setFieldsValue({ shiftDate: dayjs(), shiftType: 'FIXED', status: 'SCHEDULED' } as Partial<ShiftForm>); setOpen(true) }
  const showEdit = (row: EmployeeShift) => { setEditing(row); form.setFieldsValue({ employeeId: row.employeeId, shiftDate: dayjs(row.shiftDate), attendanceGroupId: row.attendanceGroupId, shiftType: row.shiftType, onDutyTime: row.onDutyTime ? dayjs(row.onDutyTime, 'HH:mm:ss') : undefined, offDutyTime: row.offDutyTime ? dayjs(row.offDutyTime, 'HH:mm:ss') : undefined, status: row.status, remark: row.remark ?? undefined }); setOpen(true) }
  const save = async () => {
    const values = await form.validateFields(); setSaving(true)
    const payload = { employeeId: values.employeeId, shiftDate: values.shiftDate.format('YYYY-MM-DD'), attendanceGroupId: values.attendanceGroupId, shiftType: values.shiftType, onDutyTime: values.onDutyTime?.format('HH:mm:ss'), offDutyTime: values.offDutyTime?.format('HH:mm:ss'), status: values.status, remark: values.remark?.trim() }
    try { if (editing) await attendanceApi.updateShift(editing.id, payload); else await attendanceApi.createShift(payload); message.success(editing ? '排班已更新' : '排班已创建'); setOpen(false); query.retry() }
    catch (error) { message.error(error instanceof AttendanceApiError ? error.message : '保存排班失败') }
    finally { setSaving(false) }
  }
  return <AttendanceShell title="员工排班" description="员工姓名和工号仅用于选择与展示，排班关联仍保存员工 ID。" extra={canManage ? <Button type="primary" icon={<PlusOutlined />} onClick={showCreate}>安排班次</Button> : undefined}>
    <section className="attendance-workspace-card"><div className="attendance-toolbar"><DatePicker picker="month" allowClear={false} value={month} onChange={(value) => { if (value) { setMonth(value); setPage(1) } }} /><Button icon={<ReloadOutlined />} onClick={query.retry} /></div><AttendanceState status={query.state.status} message={query.state.message} onRetry={query.retry}><Table<EmployeeShift> rowKey={(row) => String(row.id)} dataSource={query.state.data?.records ?? []} rowClassName={(row) => dayjs(row.shiftDate).isAfter(today, 'day') ? 'attendance-shift-future' : ''} columns={[{ title: '排班日期', dataIndex: 'shiftDate', render: (value) => <Space size={8}><span>{value}</span>{dayjs(value).isAfter(today, 'day') && <Tag bordered={false}>待执行</Tag>}</Space> }, { title: '员工', dataIndex: 'employeeId', render: (value) => String(value) }, { title: '考勤组', dataIndex: 'attendanceGroupId', render: (value) => groups.state.data?.records.find((item) => String(item.id) === String(value))?.groupName ?? String(value) }, { title: '班次类型', dataIndex: 'shiftType', render: (value) => <Tag>{attendanceWorkTypeLabel(value)}</Tag> }, { title: '时间', render: (_, row) => row.onDutyTime || row.offDutyTime ? `${row.onDutyTime ?? '--'} — ${row.offDutyTime ?? '--'}` : '--' }, { title: '状态', dataIndex: 'status', render: (value) => <Tag color={value === 'SCHEDULED' ? 'success' : 'default'}>{attendanceShiftStatusLabel(value)}</Tag> }, { title: '备注', dataIndex: 'remark', render: (value) => value || '--' }, { title: '操作', render: (_, row) => canManage ? <Button type="link" icon={<EditOutlined />} onClick={() => showEdit(row)}>编辑</Button> : '--' }]} pagination={{ current: page, pageSize: 20, total: query.state.data?.total ?? 0, showSizeChanger: false, onChange: setPage }} scroll={{ x: 960 }} /></AttendanceState></section>
    <Drawer title={editing ? '编辑排班' : '安排班次'} width={520} open={open} onClose={() => setOpen(false)} extra={<Button type="primary" loading={saving} onClick={save}>保存</Button>}><Form form={form} layout="vertical"><Form.Item name="employeeId" label="员工" rules={[{ required: true }]}><EmployeeCandidateSelect disabled={Boolean(editing)} /></Form.Item><Form.Item name="shiftDate" label="排班日期" rules={[{ required: true }]}><DatePicker disabled={Boolean(editing)} /></Form.Item><Form.Item name="attendanceGroupId" label="考勤组" rules={[{ required: true }]}><Select loading={groups.state.status === 'loading'} options={(groups.state.data?.records ?? []).map((item) => ({ value: String(item.id), label: item.groupName }))} /></Form.Item><Form.Item name="shiftType" label="班次类型" rules={[{ required: true }]}><Select options={[{ value: 'FIXED', label: '固定班次' }, { value: 'FLEXIBLE', label: '自由工时' }]} /></Form.Item><Space size="middle"><Form.Item name="onDutyTime" label="上班时间"><TimePicker format="HH:mm" /></Form.Item><Form.Item name="offDutyTime" label="下班时间"><TimePicker format="HH:mm" /></Form.Item></Space><Form.Item name="status" label="状态" rules={[{ required: true }]}><Select options={[{ value: 'SCHEDULED', label: '已排班' }, { value: 'CANCELED', label: '已取消' }]} /></Form.Item><Form.Item name="remark" label="备注"><Input.TextArea maxLength={500} /></Form.Item></Form></Drawer>
  </AttendanceShell>
}

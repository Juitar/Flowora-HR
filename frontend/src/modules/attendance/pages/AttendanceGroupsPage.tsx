import { useMemo, useState } from 'react'
import { Button, Descriptions, Drawer, Form, Input, InputNumber, message, Popconfirm, Select, Space, Switch, Table, Tag, TimePicker, Tooltip } from 'antd'
import { EditOutlined, PlusOutlined, ReloadOutlined, SearchOutlined } from '@ant-design/icons'
import dayjs from 'dayjs'
import { AttendanceShell } from '../components/AttendanceShell'
import { AttendanceState } from '../components/AttendanceState'
import { attendanceApi, AttendanceApiError } from '../api/attendanceApi'
import { useAttendanceQuery } from '../hooks/useAttendanceQuery'
import type { AttendanceGroup, AttendanceGroupPayload, GroupFormValues } from '../types/attendance'

export default function AttendanceGroupsPage() {
  const [page, setPage] = useState(1)
  const [keyword, setKeyword] = useState('')
  const [submittedKeyword, setSubmittedKeyword] = useState('')
  const [status, setStatus] = useState<string>()
  const [editing, setEditing] = useState<AttendanceGroup>()
  const [saving, setSaving] = useState(false)
  const [form] = Form.useForm<GroupFormValues>()
  const query = useAttendanceQuery((signal) => attendanceApi.groups({ page, size: 20, status, keyword: submittedKeyword || undefined }, signal), [page, status, submittedKeyword])

  const openEdit = (group: AttendanceGroup) => {
    setEditing(group)
    form.setFieldsValue({
      groupName: group.groupName,
      workType: group.workType,
      workStartTime: group.workStartTime ? dayjs(group.workStartTime, 'HH:mm:ss') : undefined,
      workEndTime: group.workEndTime ? dayjs(group.workEndTime, 'HH:mm:ss') : undefined,
      checkinStartTime: group.checkinStartTime ? dayjs(group.checkinStartTime, 'HH:mm:ss') : undefined,
      checkoutEndTime: group.checkoutEndTime ? dayjs(group.checkoutEndTime, 'HH:mm:ss') : undefined,
      flexibleMinutes: group.flexibleMinutes ?? 0,
      lateThresholdMinutes: group.lateThresholdMinutes ?? 0,
      earlyLeaveThresholdMinutes: group.earlyLeaveThresholdMinutes ?? 0,
      needGps: group.needGps,
      status: group.status,
    })
  }

  const submit = async () => {
    if (!editing) return
    const values = await form.validateFields()
    const payload: AttendanceGroupPayload = {
      ...values,
      workStartTime: values.workStartTime?.format('HH:mm:ss'),
      workEndTime: values.workEndTime?.format('HH:mm:ss'),
      checkinStartTime: values.checkinStartTime?.format('HH:mm:ss'),
      checkoutEndTime: values.checkoutEndTime?.format('HH:mm:ss'),
      scopes: editing.scopes,
      points: editing.points,
    }
    setSaving(true)
    try {
      await attendanceApi.updateGroup(editing.id, payload)
      message.success('考勤组已更新')
      setEditing(undefined)
      query.retry()
    } catch (error) {
      message.error(error instanceof AttendanceApiError ? error.message : '更新失败')
    } finally {
      setSaving(false)
    }
  }

  const columns = useMemo(() => [
    { title: '考勤组', dataIndex: 'groupName', key: 'groupName', render: (value: string, row: AttendanceGroup) => <div><strong>{value}</strong><small className="attendance-cell-note">ID {String(row.id)}</small></div> },
    { title: '工时类型', dataIndex: 'workType', key: 'workType', render: (value: string) => <Tag>{value}</Tag> },
    { title: '上下班', key: 'time', render: (_: unknown, row: AttendanceGroup) => row.workType === 'FIXED' ? `${row.workStartTime ?? '--'} — ${row.workEndTime ?? '--'}` : '按规则计算' },
    { title: 'GPS', dataIndex: 'needGps', key: 'needGps', render: (value: boolean) => value ? `已启用（${value ? '已配置' : '--'}）` : '不启用' },
    { title: '适用范围', key: 'scope', render: (_: unknown, row: AttendanceGroup) => `${row.scopes.length} 项` },
    { title: '状态', dataIndex: 'status', key: 'status', render: (value: string) => <Tag color={value === 'ENABLED' ? 'success' : 'default'}>{value === 'ENABLED' ? '启用' : '停用'}</Tag> },
    { title: '操作', key: 'action', render: (_: unknown, row: AttendanceGroup) => <Button type="link" icon={<EditOutlined />} onClick={() => openEdit(row)}>编辑</Button> },
  ], [])

  return (
    <AttendanceShell title="考勤组" description="管理固定班、自由工时与外勤规则，并保留服务端适用范围。" extra={
      <Tooltip title="员工/部门候选服务尚未对接。接入后由 HR 在页面选择适用范围，无需手工维护数据库。"><span><Button disabled icon={<PlusOutlined />}>新建考勤组</Button></span></Tooltip>
    }>
      <section className="attendance-workspace-card">
        <div className="attendance-toolbar">
          <Space wrap>
            <Input allowClear prefix={<SearchOutlined />} placeholder="搜索考勤组" value={keyword} onChange={(event) => setKeyword(event.target.value)} onPressEnter={() => { setPage(1); setSubmittedKeyword(keyword.trim()) }} />
            <Select allowClear placeholder="状态" value={status} onChange={(value) => { setPage(1); setStatus(value) }} options={[{ value: 'ENABLED', label: '启用' }, { value: 'DISABLED', label: '停用' }]} />
            <Button onClick={() => { setPage(1); setSubmittedKeyword(keyword.trim()) }}>查询</Button>
          </Space>
          <Button icon={<ReloadOutlined />} onClick={query.retry} aria-label="刷新考勤组" />
        </div>
        <AttendanceState status={query.state.status} message={query.state.message} onRetry={query.retry}>
          <Table<AttendanceGroup>
            rowKey={(row) => String(row.id)}
            columns={columns}
            dataSource={query.state.data?.records ?? []}
            pagination={{ current: page, pageSize: 20, total: query.state.data?.total ?? 0, showSizeChanger: false, onChange: setPage }}
            scroll={{ x: 960 }}
          />
        </AttendanceState>
      </section>
      <Drawer title="编辑考勤组" width={560} open={Boolean(editing)} onClose={() => setEditing(undefined)} extra={<Popconfirm title="确认保存当前规则？" onConfirm={submit}><Button type="primary" loading={saving}>保存</Button></Popconfirm>}>
        {editing && <>
          <Descriptions size="small" column={1} className="attendance-drawer-summary" items={[
            { key: 'scope', label: '适用范围', children: `${editing.scopes.length} 项（保留原范围）` },
            { key: 'gps', label: 'GPS 点', children: `${editing.points.length} 个（保留原配置）` },
          ]} />
          <Form form={form} layout="vertical" requiredMark="optional">
            <Form.Item name="groupName" label="考勤组名称" rules={[{ required: true, message: '请输入名称' }]}><Input maxLength={100} /></Form.Item>
            <Form.Item name="workType" label="工时类型" rules={[{ required: true }]}><Select options={['FIXED', 'FLEXIBLE', 'FIELD'].map((value) => ({ value, label: value }))} /></Form.Item>
            <div className="attendance-form-grid">
              <Form.Item name="workStartTime" label="上班时间"><TimePicker format="HH:mm" /></Form.Item>
              <Form.Item name="workEndTime" label="下班时间"><TimePicker format="HH:mm" /></Form.Item>
              <Form.Item name="checkinStartTime" label="打卡开始"><TimePicker format="HH:mm" /></Form.Item>
              <Form.Item name="checkoutEndTime" label="打卡结束"><TimePicker format="HH:mm" /></Form.Item>
              <Form.Item name="lateThresholdMinutes" label="迟到阈值（分钟）"><InputNumber min={0} max={1440} /></Form.Item>
              <Form.Item name="earlyLeaveThresholdMinutes" label="早退阈值（分钟）"><InputNumber min={0} max={1440} /></Form.Item>
            </div>
            <Form.Item name="flexibleMinutes" label="弹性时长（分钟）"><InputNumber min={0} /></Form.Item>
            <Form.Item name="needGps" label="GPS 校验" valuePropName="checked"><Switch checkedChildren="启用" unCheckedChildren="关闭" /></Form.Item>
            <Form.Item name="status" label="状态" rules={[{ required: true }]}><Select options={[{ value: 'ENABLED', label: '启用' }, { value: 'DISABLED', label: '停用' }]} /></Form.Item>
          </Form>
        </>}
      </Drawer>
    </AttendanceShell>
  )
}

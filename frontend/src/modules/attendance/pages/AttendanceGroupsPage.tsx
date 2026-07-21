import { useMemo, useState } from 'react'
import { Alert, Button, DatePicker, Descriptions, Drawer, Form, Input, InputNumber, message, Modal, Popconfirm, Select, Space, Switch, Table, Tag, TimePicker } from 'antd'
import { DeleteOutlined, EditOutlined, PlusOutlined, ReloadOutlined, SearchOutlined } from '@ant-design/icons'
import dayjs from 'dayjs'
import { AttendanceShell } from '../components/AttendanceShell'
import { AttendanceState } from '../components/AttendanceState'
import { attendanceApi, AttendanceApiError } from '../api/attendanceApi'
import { useAttendanceQuery } from '../hooks/useAttendanceQuery'
import type { AttendanceGroup, AttendanceGroupPayload, AttendancePoint, GroupFormValues } from '../types/attendance'
import { DepartmentCandidateSelect, EmployeeCandidateSelect } from '../components/AttendanceCandidateSelect'
import { attendanceWorkTypeLabel } from '../displayLabels'
import { AttendanceMapPicker } from '../components/AttendanceMapPicker'

export default function AttendanceGroupsPage() {
  const [page, setPage] = useState(1)
  const [keyword, setKeyword] = useState('')
  const [submittedKeyword, setSubmittedKeyword] = useState('')
  const [status, setStatus] = useState<string>()
  const [editing, setEditing] = useState<AttendanceGroup>()
  const [drawerOpen, setDrawerOpen] = useState(false)
  const [saving, setSaving] = useState(false)
  const [mapPointIndex, setMapPointIndex] = useState<number>()
  const [form] = Form.useForm<GroupFormValues>()
  const needGps = Form.useWatch('needGps', form)
  const workType = Form.useWatch('workType', form)
  const scopeType = Form.useWatch('scopeType', form)
  const query = useAttendanceQuery((signal) => attendanceApi.groups({ page, size: 20, status, keyword: submittedKeyword || undefined }, signal), [page, status, submittedKeyword])

  const openEdit = (group: AttendanceGroup) => {
    setEditing(group)
    setDrawerOpen(true)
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
      points: group.points.map((point) => ({ ...point })),
      status: group.status,
      scopeType: group.scopes.every((scope) => scope.scopeType === group.scopes[0]?.scopeType) && ['EMPLOYEE', 'DEPARTMENT'].includes(group.scopes[0]?.scopeType) ? group.scopes[0].scopeType as 'EMPLOYEE' | 'DEPARTMENT' : undefined,
      scopeIds: group.scopes.map((scope) => scope.scopeId),
      effectiveStartDate: group.scopes[0]?.effectiveStartDate ? dayjs(group.scopes[0].effectiveStartDate) : undefined,
      effectiveEndDate: group.scopes[0]?.effectiveEndDate ? dayjs(group.scopes[0].effectiveEndDate) : undefined,
    })
  }

  const openCreate = () => {
    setEditing(undefined)
    form.resetFields()
    form.setFieldsValue({ workType: 'FIXED', flexibleMinutes: 0, lateThresholdMinutes: 15, earlyLeaveThresholdMinutes: 15, needGps: false, points: [], status: 'ENABLED', scopeType: 'EMPLOYEE', scopeIds: [], effectiveStartDate: dayjs().startOf('day') })
    setDrawerOpen(true)
  }

  const submit = async () => {
    const values = await form.validateFields()
    const editableScope = values.scopeType === 'EMPLOYEE' || values.scopeType === 'DEPARTMENT'
    const scopes = editableScope ? (values.scopeIds ?? []).map((scopeId) => ({ scopeType: values.scopeType!, scopeId, effectiveStartDate: values.effectiveStartDate!.format('YYYY-MM-DD'), effectiveEndDate: values.effectiveEndDate?.format('YYYY-MM-DD') })) : editing?.scopes ?? []
    const payload: AttendanceGroupPayload = {
      ...values,
      needGps: values.workType === 'FIELD' ? false : values.needGps,
      workStartTime: values.workStartTime?.format('HH:mm:ss'),
      workEndTime: values.workEndTime?.format('HH:mm:ss'),
      checkinStartTime: values.checkinStartTime?.format('HH:mm:ss'),
      checkoutEndTime: values.checkoutEndTime?.format('HH:mm:ss'),
      scopes,
      points: values.needGps && values.workType !== 'FIELD' ? values.points ?? [] : [],
    }
    setSaving(true)
    try {
      if (editing) await attendanceApi.updateGroup(editing.id, payload)
      else await attendanceApi.createGroup(payload)
      message.success(editing ? '考勤组已更新' : '考勤组已创建')
      setDrawerOpen(false)
      setEditing(undefined)
      query.retry()
    } catch (error) {
      message.error(error instanceof AttendanceApiError ? error.message : '保存失败')
    } finally {
      setSaving(false)
    }
  }

  const columns = useMemo(() => [
    { title: '考勤组', dataIndex: 'groupName', key: 'groupName', render: (value: string, row: AttendanceGroup) => <div><strong>{value}</strong><small className="attendance-cell-note">ID {String(row.id)}</small></div> },
    { title: '工时类型', dataIndex: 'workType', key: 'workType', render: (value: string) => <Tag>{attendanceWorkTypeLabel(value)}</Tag> },
    { title: '上下班', key: 'time', render: (_: unknown, row: AttendanceGroup) => row.workType === 'FIXED' ? `${row.workStartTime ?? '--'} — ${row.workEndTime ?? '--'}` : '按规则计算' },
    { title: 'GPS', dataIndex: 'needGps', key: 'needGps', render: (value: boolean, row: AttendanceGroup) => value ? `已启用（${row.points.filter((point) => point.status === 'ENABLED').length} 个启用点）` : '不启用' },
    { title: '适用范围', key: 'scope', render: (_: unknown, row: AttendanceGroup) => `${row.scopes.length} 项` },
    { title: '状态', dataIndex: 'status', key: 'status', render: (value: string) => <Tag color={value === 'ENABLED' ? 'success' : 'default'}>{value === 'ENABLED' ? '启用' : '停用'}</Tag> },
    { title: '操作', key: 'action', render: (_: unknown, row: AttendanceGroup) => <Button type="link" icon={<EditOutlined />} onClick={() => openEdit(row)}>编辑</Button> },
  ], [])

  return (
    <AttendanceShell title="考勤组" description="管理固定班、自由工时与外勤规则，并保留服务端适用范围。" extra={
      <Button type="primary" icon={<PlusOutlined />} onClick={openCreate}>新建考勤组</Button>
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
      <Drawer title={editing ? '编辑考勤组' : '新建考勤组'} width={620} open={drawerOpen} onClose={() => { setDrawerOpen(false); setEditing(undefined) }} extra={<Popconfirm title="确认保存当前规则？" onConfirm={submit}><Button type="primary" loading={saving}>保存</Button></Popconfirm>}>
        <>
          {editing &&
          <Descriptions size="small" column={1} className="attendance-drawer-summary" items={[
            { key: 'scope', label: '适用范围', children: `${editing.scopes.length} 项（员工同一时间只能归属一个考勤组）` },
            { key: 'gps', label: 'GPS 点', children: `${editing.points.length} 个（保留原配置）` },
          ]} />}
          <Form form={form} layout="vertical" requiredMark="optional">
            {(!editing || scopeType === 'EMPLOYEE' || scopeType === 'DEPARTMENT') && <div className="attendance-form-grid">
              <Form.Item name="scopeType" label="适用范围类型" rules={[{ required: true }]}><Select options={[{ value: 'EMPLOYEE', label: '指定员工' }, { value: 'DEPARTMENT', label: '指定部门' }]} /></Form.Item>
              <Form.Item noStyle shouldUpdate={(previous, current) => previous.scopeType !== current.scopeType}>{({ getFieldValue }) => <Form.Item name="scopeIds" label={getFieldValue('scopeType') === 'DEPARTMENT' ? '选择部门' : '选择员工'} rules={[{ required: true, type: 'array', min: 1, message: '至少选择一项适用范围' }]}>{getFieldValue('scopeType') === 'DEPARTMENT' ? <DepartmentCandidateSelect mode="multiple" /> : <EmployeeCandidateSelect mode="multiple" />}</Form.Item>}</Form.Item>
              <Form.Item name="effectiveStartDate" label="生效日期" rules={[{ required: true }]}><DatePicker /></Form.Item>
              <Form.Item name="effectiveEndDate" label="失效日期"><DatePicker /></Form.Item>
            </div>}
            {editing && !scopeType && <Alert showIcon type="warning" message="该历史考勤组使用混合或岗位范围" description="当前候选合同不支持安全编辑这类范围，本次保存将保留原范围。" />}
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
            {needGps && workType !== 'FIELD' && <Form.List name="points" rules={[{
              validator: async (_, points) => {
                if (!points?.some((point: AttendancePoint) => point?.status === 'ENABLED')) throw new Error('至少配置一个启用打卡点')
              },
            }]}>
              {(fields, { add, remove }, { errors }) => <div className="attendance-point-editor">
                <div className="attendance-point-editor-title"><strong>GPS 打卡点</strong><Button type="dashed" icon={<PlusOutlined />} onClick={() => add({ pointName: '', longitude: 0, latitude: 0, radiusMeters: 100, status: 'ENABLED' })}>添加打卡点</Button></div>
                {fields.map((field) => <div className="attendance-point-row" key={field.key}>
                  <Form.Item {...field} name={[field.name, 'pointName']} label="名称" rules={[{ required: true, message: '请输入打卡点名称' }]}><Input maxLength={100} /></Form.Item>
                  <Form.Item {...field} name={[field.name, 'longitude']} label="经度" rules={[{ required: true, message: '请输入经度' }]}><InputNumber min={-180} max={180} precision={6} /></Form.Item>
                  <Form.Item {...field} name={[field.name, 'latitude']} label="纬度" rules={[{ required: true, message: '请输入纬度' }]}><InputNumber min={-90} max={90} precision={6} /></Form.Item>
                  <Form.Item {...field} name={[field.name, 'radiusMeters']} label="半径（米）" rules={[{ required: true, message: '请输入半径' }]}><InputNumber min={1} max={10000} /></Form.Item>
                  <Form.Item {...field} name={[field.name, 'status']} label="状态" rules={[{ required: true }]}><Select options={[{ value: 'ENABLED', label: '启用' }, { value: 'DISABLED', label: '停用' }]} /></Form.Item>
                  <Button type="link" onClick={() => setMapPointIndex(field.name)}>地图选点</Button>
                  <Button aria-label="删除打卡点" danger type="text" icon={<DeleteOutlined />} onClick={() => remove(field.name)} />
                </div>)}
                <Form.ErrorList errors={errors} />
              </div>}
            </Form.List>}
            {workType === 'FIELD' && <div className="attendance-inline-guidance">外勤考勤组无需打卡，不能启用 GPS 或配置打卡点。</div>}
            <Form.Item name="status" label="状态" rules={[{ required: true }]}><Select options={[{ value: 'ENABLED', label: '启用' }, { value: 'DISABLED', label: '停用' }]} /></Form.Item>
          </Form>
        </>
      </Drawer>
      <Modal title="地图选取 GPS 打卡点" open={mapPointIndex != null} footer={null} width={760} destroyOnClose onCancel={() => setMapPointIndex(undefined)}>
        {mapPointIndex != null && <AttendanceMapPicker
          value={{ longitude: Number(form.getFieldValue(['points', mapPointIndex, 'longitude'])) || 116.397428, latitude: Number(form.getFieldValue(['points', mapPointIndex, 'latitude'])) || 39.90923 }}
          radiusMeters={Number(form.getFieldValue(['points', mapPointIndex, 'radiusMeters'])) || 100}
          onChange={({ longitude, latitude }) => form.setFields([{ name: ['points', mapPointIndex, 'longitude'], value: longitude }, { name: ['points', mapPointIndex, 'latitude'], value: latitude }])}
        />}
      </Modal>
    </AttendanceShell>
  )
}

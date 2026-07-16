import { useState } from 'react'
import { Button, DatePicker, message, Popconfirm, Select, Space, Table, Tag, Tooltip } from 'antd'
import { LockOutlined, ReloadOutlined, SyncOutlined } from '@ant-design/icons'
import dayjs from 'dayjs'
import { AttendanceShell } from '../components/AttendanceShell'
import { AttendanceState } from '../components/AttendanceState'
import { attendanceApi, AttendanceApiError } from '../api/attendanceApi'
import { useAttendanceQuery } from '../hooks/useAttendanceQuery'
import type { Identifier, MonthlySummary } from '../types/attendance'
import { useAuthStore } from '../../auth/store'
import { attendancePermissions, hasAnyAttendancePermission } from '../permissions'

const statusMeta: Record<string, { label: string; color: string }> = {
  GENERATED: { label: '待提交复核', color: 'default' },
  REVIEWING: { label: '复核中', color: 'processing' },
  CONFIRMED: { label: '已确认', color: 'success' },
  LOCKED: { label: '已被薪资锁定', color: 'warning' },
}

export default function AttendanceMonthlyPage() {
  const permissions = useAuthStore((state) => state.permissions)
  const canReview = hasAnyAttendancePermission(permissions, attendancePermissions.monthlyReview)
  const [month, setMonth] = useState(dayjs().startOf('month'))
  const [status, setStatus] = useState<string>()
  const [page, setPage] = useState(1)
  const [actingId, setActingId] = useState<Identifier>()
  const query = useAttendanceQuery((signal) => attendanceApi.monthly({ month: month.format('YYYY-MM'), status, page, size: 20 }, signal), [month.format('YYYY-MM'), status, page])

  const act = async (row: MonthlySummary, action: 'GENERATE' | 'SUBMIT' | 'CONFIRM' | 'RETURN') => {
    setActingId(row.id)
    try {
      if (action === 'GENERATE') await attendanceApi.generateMonthly(row.employeeId, row.summaryMonth)
      else await attendanceApi.reviewMonthly(row.id, action)
      message.success(action === 'GENERATE' ? '月报已重新生成' : '月报状态已更新')
      query.retry()
    } catch (error) {
      message.error(error instanceof AttendanceApiError ? error.message : '操作失败')
    } finally {
      setActingId(undefined)
    }
  }

  const actions = (row: MonthlySummary) => {
    if (row.status === 'LOCKED') return <Tooltip title="月报正由薪资批次持有锁，不可重算或复核。"><Tag icon={<LockOutlined />} color="warning">只读</Tag></Tooltip>
    if (!canReview) return <Tag>只读</Tag>
    if (row.status === 'GENERATED') return <Space><Popconfirm title="重新汇总该员工当月考勤？" onConfirm={() => act(row, 'GENERATE')}><Button size="small" icon={<SyncOutlined />} loading={actingId === row.id}>重新生成</Button></Popconfirm><Button size="small" type="primary" onClick={() => act(row, 'SUBMIT')} loading={actingId === row.id}>提交复核</Button></Space>
    if (row.status === 'REVIEWING') return <Space><Button size="small" onClick={() => act(row, 'RETURN')} loading={actingId === row.id}>退回</Button><Popconfirm title="确认后可供薪资批次锁定，是否继续？" onConfirm={() => act(row, 'CONFIRM')}><Button size="small" type="primary" loading={actingId === row.id}>确认</Button></Popconfirm></Space>
    return <Tag color="success">已完成复核</Tag>
  }

  return (
    <AttendanceShell title="考勤月报" description="月报是薪资计算的受控考勤依据，复核状态与锁定状态由后端统一维护。" extra={canReview ?
      <Tooltip title="首次生成需从员工模块选择员工范围；受控候选接口尚未接入。已有月报仍可在表格中复核或重新生成。"><span><Button disabled>生成月报</Button></span></Tooltip>
      : undefined}>
      <section className="attendance-workspace-card">
        <div className="attendance-inline-guidance" role="note">
          {canReview
            ? '当前可以处理已有月报。首次生成需接入员工范围候选服务，由 HR 在页面选择员工后生成，无需手工维护数据库。'
            : '当前账号仅可查看已有月报；生成、重算与复核操作需要考勤月报复核权限。'}
        </div>
        <div className="attendance-toolbar">
          <Space wrap>
            <DatePicker picker="month" allowClear={false} value={month} onChange={(value) => { if (value) { setMonth(value); setPage(1) } }} />
            <Select allowClear placeholder="复核状态" value={status} onChange={(value) => { setStatus(value); setPage(1) }} options={Object.entries(statusMeta).map(([value, item]) => ({ value, label: item.label }))} />
          </Space>
          <Button icon={<ReloadOutlined />} onClick={query.retry} />
        </div>
        <AttendanceState status={query.state.status} message={query.state.message} onRetry={query.retry}>
          <Table<MonthlySummary>
            rowKey={(row) => String(row.id)}
            dataSource={query.state.data?.records ?? []}
            columns={[
              { title: '员工 ID', dataIndex: 'employeeId', fixed: 'left', render: (value) => String(value) },
              { title: '月份', dataIndex: 'summaryMonth' },
              { title: '应/实出勤', render: (_, row) => `${row.workDays ?? 0} / ${row.actualWorkDays ?? 0} 天` },
              { title: '迟到', render: (_, row) => `${row.lateCount ?? 0} 次·${row.lateMinutes ?? 0} 分钟` },
              { title: '早退', render: (_, row) => `${row.earlyLeaveCount ?? 0} 次·${row.earlyLeaveMinutes ?? 0} 分钟` },
              { title: '旷工', dataIndex: 'absenceDays', render: (value) => `${value ?? 0} 天` },
              { title: '请假', dataIndex: 'leaveDays', render: (value) => `${value ?? 0} 天` },
              { title: '加班', dataIndex: 'overtimeHours', render: (value) => `${value ?? 0} 小时` },
              { title: '状态', dataIndex: 'status', render: (value: string) => <Tag color={statusMeta[value]?.color}>{statusMeta[value]?.label ?? value}</Tag> },
              { title: '操作', fixed: 'right', width: 240, render: (_, row) => actions(row) },
            ]}
            pagination={{ current: page, pageSize: 20, total: query.state.data?.total ?? 0, showSizeChanger: false, onChange: setPage }}
            scroll={{ x: 1260 }}
          />
        </AttendanceState>
      </section>
    </AttendanceShell>
  )
}

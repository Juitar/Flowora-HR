import { useState } from 'react'
import { Alert, Button, DatePicker, Space, Table, Tag, Tooltip } from 'antd'
import { PlusOutlined, ReloadOutlined } from '@ant-design/icons'
import dayjs from 'dayjs'
import { AttendanceShell } from '../components/AttendanceShell'
import { AttendanceState } from '../components/AttendanceState'
import { attendanceApi } from '../api/attendanceApi'
import { useAttendanceQuery } from '../hooks/useAttendanceQuery'
import type { EmployeeShift } from '../types/attendance'
import { useAuthStore } from '../../auth/store'
import { attendancePermissions, hasAnyAttendancePermission } from '../permissions'

export default function AttendanceShiftsPage() {
  const permissions = useAuthStore((state) => state.permissions)
  const canManage = hasAnyAttendancePermission(permissions, attendancePermissions.groupManage)
  const [month, setMonth] = useState(dayjs().startOf('month'))
  const [page, setPage] = useState(1)
  const query = useAttendanceQuery((signal) => attendanceApi.shifts({ month: month.format('YYYY-MM'), page, size: 20 }, signal), [month.format('YYYY-MM'), page])
  return (
    <AttendanceShell title="员工排班" description="查看月度排班与考勤组归属，已排班数据以服务端记录为准。" extra={canManage ?
      <Tooltip title="员工候选接口尚未提供。接入后由 HR 在页面选择员工并安排班次。"><span><Button disabled icon={<PlusOutlined />}>安排班次</Button></span></Tooltip>
      : undefined}>
      <section className="attendance-workspace-card">
        {canManage && <Alert className="attendance-inline-notice" showIcon type="info" message="排班维护等待员工/部门候选服务" description="当前可查看后端已有排班；候选服务接入前不开放新建和编辑，避免提交任意员工 ID。" />}
        <div className="attendance-toolbar"><DatePicker picker="month" allowClear={false} value={month} onChange={(value) => { if (value) { setMonth(value); setPage(1) } }} /><Button icon={<ReloadOutlined />} onClick={query.retry} /></div>
        <AttendanceState status={query.state.status} message={query.state.message} onRetry={query.retry}>
          <Table<EmployeeShift>
            rowKey={(row) => String(row.id)}
            dataSource={query.state.data?.records ?? []}
            columns={[
              { title: '排班日期', dataIndex: 'shiftDate' },
              { title: '员工 ID', dataIndex: 'employeeId', render: (value) => String(value) },
              { title: '考勤组 ID', dataIndex: 'attendanceGroupId', render: (value) => String(value) },
              { title: '班次类型', dataIndex: 'shiftType', render: (value) => <Tag>{value}</Tag> },
              { title: '时间', render: (_, row) => row.onDutyTime || row.offDutyTime ? `${row.onDutyTime ?? '--'} — ${row.offDutyTime ?? '--'}` : '--' },
              { title: '状态', dataIndex: 'status', render: (value) => <Tag color={value === 'ENABLED' ? 'success' : 'default'}>{value}</Tag> },
              { title: '备注', dataIndex: 'remark', render: (value) => value || '--' },
            ]}
            pagination={{ current: page, pageSize: 20, total: query.state.data?.total ?? 0, showSizeChanger: false, onChange: setPage }}
            scroll={{ x: 900 }}
          />
        </AttendanceState>
      </section>
    </AttendanceShell>
  )
}

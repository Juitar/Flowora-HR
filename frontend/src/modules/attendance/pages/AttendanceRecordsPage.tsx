import { useState } from 'react'
import { Button, DatePicker, Space, Table, Tag } from 'antd'
import { ReloadOutlined } from '@ant-design/icons'
import dayjs from 'dayjs'
import { AttendanceShell } from '../components/AttendanceShell'
import { AttendanceState } from '../components/AttendanceState'
import { attendanceApi } from '../api/attendanceApi'
import { useAttendanceQuery } from '../hooks/useAttendanceQuery'
import type { AttendanceRecord } from '../types/attendance'
import { employeeLabel, useEmployeeSummaries } from '../hooks/useEmployeeSummaries'
import { attendanceAbnormalReasonLabel, attendanceCheckTypeLabel, attendanceRecordStatusLabel } from '../displayLabels'

const statusColor: Record<string, string> = { NORMAL: 'success', ABNORMAL: 'error', REPAIRED: 'processing', CONFIRMED: 'success' }

export default function AttendanceRecordsPage() {
  const [month, setMonth] = useState(dayjs().startOf('month'))
  const [page, setPage] = useState(1)
  const query = useAttendanceQuery((signal) => attendanceApi.records({ month: month.format('YYYY-MM'), page, size: 20 }, signal), [month.format('YYYY-MM'), page])
  const summaries = useEmployeeSummaries((query.state.data?.records ?? []).map((item) => item.employeeId))
  return (
    <AttendanceShell title="打卡记录" description="查看授权范围内的原始打卡结果，异常记录保留后端判定原因。">
      <section className="attendance-workspace-card">
        <div className="attendance-toolbar"><Space><DatePicker picker="month" allowClear={false} value={month} onChange={(value) => { if (value) { setMonth(value); setPage(1) } }} /><span className="attendance-toolbar-note">数据范围由后端权限服务决定</span></Space><Button icon={<ReloadOutlined />} onClick={query.retry} /></div>
        <AttendanceState status={query.state.status} message={query.state.message} onRetry={query.retry}>
          <Table<AttendanceRecord>
            rowKey={(row) => String(row.id)}
            dataSource={query.state.data?.records ?? []}
            columns={[
              { title: '工作日期', dataIndex: 'workDate' },
              { title: '员工', dataIndex: 'employeeId', render: (value) => { const label = employeeLabel(summaries.byId.get(String(value)), value, summaries.state.status === 'loading'); return <div><strong>{label.primary}</strong><small className="attendance-cell-note">{label.secondary}</small></div> } },
              { title: '打卡类型', dataIndex: 'checkType', render: (value) => <Tag>{attendanceCheckTypeLabel(value)}</Tag> },
              { title: '打卡时间', dataIndex: 'checkTime', render: (value: string) => dayjs(value).format('YYYY-MM-DD HH:mm:ss') },
              { title: '结果', dataIndex: 'status', render: (value) => <Tag color={statusColor[value]}>{attendanceRecordStatusLabel(value)}</Tag> },
              { title: '异常原因', dataIndex: 'abnormalReason', render: (value) => attendanceAbnormalReasonLabel(value) },
            ]}
            pagination={{ current: page, pageSize: 20, total: query.state.data?.total ?? 0, showSizeChanger: false, onChange: setPage }}
            scroll={{ x: 880 }}
          />
        </AttendanceState>
      </section>
    </AttendanceShell>
  )
}

import { ArrowRightOutlined, CalendarOutlined, FileSearchOutlined, ScheduleOutlined, TeamOutlined } from '@ant-design/icons'
import { Button, Card, DatePicker, Statistic, Tag } from 'antd'
import dayjs from 'dayjs'
import { useState } from 'react'
import { Link } from 'react-router-dom'
import { attendanceApi } from '../api/attendanceApi'
import { AttendanceAnomalyChart, AttendanceLeaveTypeChart, AttendanceStatusChart } from '../components/AttendanceOverviewCharts'
import { AttendanceShell } from '../components/AttendanceShell'
import { AttendanceState } from '../components/AttendanceState'
import { useAttendanceQuery } from '../hooks/useAttendanceQuery'
import { useAuthStore } from '../../auth/store'
import { attendancePermissions, hasAnyAttendancePermission } from '../permissions'
import type { AttendanceOverview } from '../types/attendance'

const entries = [
  { to: '/attendance/groups', title: '考勤组', description: '维护班次时间、打卡窗口、GPS 与适用范围。', icon: <TeamOutlined />, tone: 'violet', state: '配置', permissions: attendancePermissions.groupManage },
  { to: '/attendance/calendar', title: '工作日历', description: '统一管理工作日、休息日和节假日口径。', icon: <CalendarOutlined />, tone: 'mint', state: '配置', permissions: attendancePermissions.calendarView },
  { to: '/attendance/shifts', title: '员工排班', description: '按月查看排班，人员候选服务接入后开放维护。', icon: <ScheduleOutlined />, tone: 'blue', state: '查询', permissions: attendancePermissions.shiftView },
  { to: '/attendance/records', title: '打卡记录', description: '查询实际打卡、异常原因与设备判定结果。', icon: <FileSearchOutlined />, tone: 'peach', state: '查询', permissions: attendancePermissions.recordView },
  { to: '/attendance/monthly-summaries', title: '考勤月报', description: '生成、提交复核与确认月度考勤依据。', icon: <CalendarOutlined />, tone: 'sky', state: '复核', permissions: attendancePermissions.monthlyView },
]

const metrics = [
  ['monthlyEmployeeCount', '月报人数', '人'], ['actualWorkDays', '实际出勤', '天'], ['lateCount', '迟到', '次'],
  ['earlyLeaveCount', '早退', '次'], ['absenceDays', '旷工', '天'], ['leaveDays', '请假', '天'], ['overtimeHours', '加班', '小时'],
] as const

export default function AttendanceOverviewPage() {
  const permissions = useAuthStore((state) => state.permissions)
  const visibleEntries = entries.filter((entry) => hasAnyAttendancePermission(permissions, entry.permissions))
  const [month, setMonth] = useState(dayjs().format('YYYY-MM'))
  const canQuery = hasAnyAttendancePermission(permissions, ['att:group:manage', 'att:record:view', 'att:summary:review'])
  const query = useAttendanceQuery<AttendanceOverview>((signal) => canQuery
    ? attendanceApi.overview(month, signal)
    : Promise.resolve({ summaryMonth: month, monthlyEmployeeCount: 0, actualWorkDays: 0, lateCount: 0, earlyLeaveCount: 0, absenceDays: 0, leaveDays: 0, overtimeHours: 0, statusDistribution: [], anomalyTrend: [], leaveTypeDistribution: [] }), [month, canQuery])
  const data = query.state.data
  return <AttendanceShell title="时间与考勤" description="从班次规则、工作日历到月度复核，使用后端真实状态驱动每一步操作。" extra={<DatePicker picker="month" allowClear={false} value={dayjs(month)} onChange={(value) => value && setMonth(value.format('YYYY-MM'))} />}>
    <section className="attendance-overview-grid" aria-label="考勤功能入口">{visibleEntries.map((entry, index) => <Card key={entry.to} className={`attendance-feature-card tone-${entry.tone} ${index === 0 ? 'featured' : ''}`} bordered={false}><div className="attendance-feature-heading"><span className="attendance-feature-icon">{entry.icon}</span><Tag bordered={false}>{entry.state}</Tag></div><h2>{entry.title}</h2><p>{entry.description}</p><Button type="link"><Link to={entry.to}>进入页面 <ArrowRightOutlined /></Link></Button></Card>)}</section>
    {canQuery && <section className="attendance-overview-data" aria-label="考勤总览数据"><AttendanceState status={query.state.status} message={query.state.message} onRetry={query.retry}>{data && <><div className="attendance-overview-metrics">{metrics.map(([key, title, suffix]) => <Card key={key} bordered={false}><Statistic title={title} value={data[key]} suffix={suffix} precision={Number.isInteger(data[key]) ? 0 : 2} /></Card>)}</div><div className="attendance-overview-charts"><Card title="本月日报状态" bordered={false}><AttendanceStatusChart data={data.statusDistribution} /></Card><Card title="近 14 天异常趋势" bordered={false}><AttendanceAnomalyChart data={data.anomalyTrend} /></Card><Card title="已审批请假构成" bordered={false}><AttendanceLeaveTypeChart data={data.leaveTypeDistribution} /></Card></div></>}</AttendanceState></section>}
  </AttendanceShell>
}

import { ArrowRightOutlined, CalendarOutlined, FileSearchOutlined, ScheduleOutlined, TeamOutlined } from '@ant-design/icons'
import { Button, Card, Tag } from 'antd'
import { Link } from 'react-router-dom'
import { AttendanceShell } from '../components/AttendanceShell'
import { useAuthStore } from '../../auth/store'
import { attendancePermissions, hasAnyAttendancePermission } from '../permissions'

const entries = [
  { to: '/attendance/groups', title: '考勤组', description: '维护班次时间、打卡窗口、GPS 与适用范围。', icon: <TeamOutlined />, tone: 'violet', state: '配置', permissions: attendancePermissions.groupManage },
  { to: '/attendance/calendar', title: '工作日历', description: '统一管理工作日、休息日和节假日口径。', icon: <CalendarOutlined />, tone: 'mint', state: '配置', permissions: attendancePermissions.calendarView },
  { to: '/attendance/shifts', title: '员工排班', description: '按月查看排班，人员候选服务接入后开放维护。', icon: <ScheduleOutlined />, tone: 'blue', state: '查询', permissions: attendancePermissions.shiftView },
  { to: '/attendance/records', title: '打卡记录', description: '查询实际打卡、异常原因与设备判定结果。', icon: <FileSearchOutlined />, tone: 'peach', state: '查询', permissions: attendancePermissions.recordView },
  { to: '/attendance/monthly-summaries', title: '考勤月报', description: '生成、提交复核与确认月度考勤依据。', icon: <CalendarOutlined />, tone: 'sky', state: '复核', permissions: attendancePermissions.monthlyView },
]

export default function AttendanceOverviewPage() {
  const permissions = useAuthStore((state) => state.permissions)
  const visibleEntries = entries.filter((entry) => hasAnyAttendancePermission(permissions, entry.permissions))
  return (
    <AttendanceShell title="时间与考勤" description="从班次规则、工作日历到月度复核，使用后端真实状态驱动每一步操作。">
      <section className="attendance-overview-grid" aria-label="考勤功能入口">
        {visibleEntries.map((entry, index) => (
          <Card key={entry.to} className={`attendance-feature-card tone-${entry.tone} ${index === 0 ? 'featured' : ''}`} bordered={false}>
            <div className="attendance-feature-heading">
              <span className="attendance-feature-icon">{entry.icon}</span>
              <Tag bordered={false}>{entry.state}</Tag>
            </div>
            <h2>{entry.title}</h2>
            <p>{entry.description}</p>
            <Button type="link"><Link to={entry.to}>进入页面 <ArrowRightOutlined /></Link></Button>
          </Card>
        ))}
        <aside className="attendance-notice-card">
          <span>数据说明</span>
          <h2>页面不会使用模拟指标补齐总览</h2>
          <p>当前考勤后端没有管理端聚合指标接口，因此总览只提供实际功能导航。列表页会直接请求真实数据。</p>
        </aside>
      </section>
    </AttendanceShell>
  )
}

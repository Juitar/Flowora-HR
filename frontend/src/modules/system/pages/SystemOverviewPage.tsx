import { AuditOutlined, BellOutlined, BookOutlined, ClockCircleOutlined, ControlOutlined, FileSearchOutlined, SafetyCertificateOutlined, SettingOutlined, TeamOutlined } from '@ant-design/icons'
import { Card, Statistic, Tag, Typography } from 'antd'
import { useMemo, type ReactNode } from 'react'
import { useNavigate } from 'react-router-dom'
import { useAuthStore } from '../../auth/store'

type Entry = { key: string; title: string; description: string; icon: ReactNode; path: string; permissions: string[] }

export default function SystemOverviewPage() {
  const navigate = useNavigate()
  const { user, roles, permissions } = useAuthStore()
  const entries = useMemo<Entry[]>(() => [
    { key: 'configs', title: '系统参数', description: '维护后端允许编辑的系统配置。', icon: <SettingOutlined />, path: '/system/configs', permissions: ['sys:param:manage'] },
    { key: 'dicts', title: '数据字典', description: '维护字典分类与启用项。', icon: <BookOutlined />, path: '/system/dictionaries', permissions: ['sys:dict:manage'] },
    { key: 'users', title: '用户管理', description: '查询账号并执行受控账号命令。', icon: <TeamOutlined />, path: '/system/users', permissions: ['sys:user:account'] },
    { key: 'roles', title: '角色权限', description: '配置固定角色的菜单与按钮权限。', icon: <SafetyCertificateOutlined />, path: '/system/roles', permissions: ['sys:role:list'] },
    { key: 'audit', title: '审计日志', description: '追踪已记录的系统操作。', icon: <AuditOutlined />, path: '/system/audit-logs', permissions: ['sys:audit:view'] },
    { key: 'jobs', title: '定时任务', description: '查看、启停及手动触发系统任务。', icon: <ClockCircleOutlined />, path: '/system/jobs', permissions: ['sys:job:manage'] },
    { key: 'notification-templates', title: '通知模板', description: '维护站内信和邮件的通知模板。', icon: <BellOutlined />, path: '/system/notifications/templates', permissions: ['notify:template:manage'] },
    { key: 'notification-logs', title: '通知发送日志', description: '查看邮件投递状态并重试失败记录。', icon: <BellOutlined />, path: '/system/notifications/send-logs', permissions: ['notify:log:view'] },
    { key: 'ai-call-logs', title: 'AI 调用日志', description: '查询脱敏后的模型、工具与结果记录。', icon: <FileSearchOutlined />, path: '/system/ai-call-logs', permissions: ['ai:assistant:log:view'] },
    { key: 'fields', title: '字段权限', description: '字段权限接口待接入，当前不提供伪配置。', icon: <ControlOutlined />, path: '/system/field-permissions', permissions: ['sys:field-permission:update'] },
  ], [])
  const visible = entries.filter((entry) => entry.permissions.some((permission) => permissions.includes(permission)))
  return <main className="system-page" aria-label="系统管理中心">
    <section className="system-center-hero glass-card"><div><Typography.Text className="profile-kicker">SYSTEM MANAGEMENT</Typography.Text><Typography.Title level={1}>系统管理中心</Typography.Title><Typography.Paragraph>围绕账号、权限、配置与审计的受控管理入口。</Typography.Paragraph><Tag color="success">当前账号：{user?.realName ?? user?.employeeNo ?? '--'}</Tag></div><SafetyCertificateOutlined aria-hidden="true" /></section>
    <section className="system-summary-grid"><Card><Statistic title="当前角色" value={roles.length} suffix="个" /></Card><Card><Statistic title="当前权限" value={permissions.length} suffix="项" /></Card></section>
    <section className="system-entry-grid">{visible.map((entry) => <button type="button" className="system-entry-card" key={entry.key} onClick={() => navigate(entry.path)}><span className="system-entry-icon">{entry.icon}</span><span><strong>{entry.title}</strong><small>{entry.description}</small></span><span aria-hidden="true">›</span></button>)}</section>
  </main>
}

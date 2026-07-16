import { useMemo, useState, useEffect, useRef } from 'react'
import {
  ApartmentOutlined,
  ArrowRightOutlined,
  CalendarOutlined,
  CheckCircleFilled,
  ClockCircleOutlined,
  DownloadOutlined,
  FilterOutlined,
  PlusOutlined,
  SearchOutlined,
  TeamOutlined,
  UserOutlined,
  SettingOutlined,
  BookOutlined,
  UsergroupAddOutlined,
  KeyOutlined,
  MailOutlined,
  CustomerServiceOutlined,
  FolderOpenOutlined,
  SafetyCertificateOutlined,
  RightOutlined,
  SyncOutlined,
  ExclamationCircleOutlined,
  CheckCircleOutlined,
  PlayCircleOutlined,
  AuditOutlined,
  HourglassOutlined,
  CloseCircleOutlined,
  FileTextOutlined,
  DollarOutlined,
  FieldTimeOutlined,
  ProfileOutlined,
  CarryOutOutlined,
  HeartOutlined,
  SwapOutlined,
} from '@ant-design/icons'
import { Avatar, Button, Card, Col, Input, Progress, Row, Segmented, Space, Statistic, Table, Tag, Typography, Checkbox } from 'antd'
import { useLocation, useNavigate } from 'react-router-dom'
import type { PageDefinition } from '../../app/pageRegistry'
import { useThemeStore } from '../utils/themeStore'
import { Chart } from '@antv/g2'

import { FloraAgent } from './FloraAgent'
import HeroMain1 from '../../assets/illustrations/heroes/hero_main.svg?react'
import HeroMain2 from '../../assets/illustrations/heroes/hero_main2.svg?react'
import HeroMain3 from '../../assets/illustrations/heroes/hero_main3.svg?react'
import CardCorner1 from '../../assets/illustrations/cards/card-corner-decorations/card-corner-1.svg?react'
import CardCorner2 from '../../assets/illustrations/cards/card-corner-decorations/card-corner-2.svg?react'
import CardCorner3 from '../../assets/illustrations/cards/card-corner-decorations/card-corner-3.svg?react'

const metricItems = [
  { label: '在职人数', value: '1,286', trend: '较上月 +2.3%', color: 'blue' },
  { label: '本月入职', value: '23', trend: '较上月 +15%', color: 'purple' },
  { label: '待处理', value: '18', trend: '今日新增 3', color: 'orange' },
  { label: '出勤率', value: '96.3%', trend: '较上月 +1.8%', color: 'green' },
]

const rows = [
  { key: '1', name: '页面结构与 URL 已就绪', owner: '产品设计中心', status: '待联调', updated: '今天 10:30' },
  { key: '2', name: '真实业务数据将在接口接入后展示', owner: '人力资源部', status: '准备中', updated: '今天 09:45' },
  { key: '3', name: '权限范围由后端统一返回', owner: '系统管理组', status: '未请求', updated: '昨天 16:20' },
]

// G2 迷你趋势折线图
function MiniTrendChart({ data, color }: { data: number[]; color: string }) {
  const containerRef = useRef<HTMLDivElement>(null)

  useEffect(() => {
    if (!containerRef.current) return
    containerRef.current.innerHTML = ''

    const chart = new Chart({
      container: containerRef.current,
      autoFit: true,
      height: 32,
    })

    chart
      .line()
      .data(data.map((val, idx) => ({ time: String(idx), value: val })))
      .encode('x', 'time')
      .encode('y', 'value')
      .style('stroke', color)
      .style('lineWidth', 2.5)
      .animate('enter', { type: 'fadeIn' })
      .legend(false)
      .tooltip(false)

    chart.axis(false)

    chart.render()

    return () => {
      chart.destroy()
    }
  }, [data, color])

  return <div ref={containerRef} style={{ width: '100%', height: 32, marginTop: 4 }} />
}


// AntV G2 迷你百分比环形图
function AntVG2Ring({ percent, color }: { percent: number; color: string }) {
  const containerRef = useRef<HTMLDivElement>(null)

  useEffect(() => {
    if (!containerRef.current) return
    containerRef.current.innerHTML = ''

    const chart = new Chart({
      container: containerRef.current,
      autoFit: true,
      height: 70,
    })

    chart.coordinate({ type: 'theta', innerRadius: 0.72 })

    chart
      .interval()
      .data([
        { type: 'done', value: percent },
        { type: 'remain', value: 100 - percent }
      ])
      .encode('y', 'value')
      .encode('color', 'type')
      .scale('color', {
        range: [color, 'rgba(113, 132, 166, 0.12)']
      })
      .legend(false)
      .tooltip(false)

    chart.render()

    return () => {
      chart.destroy()
    }
  }, [percent, color])

  return (
    <div style={{ position: 'relative', width: 70, height: 70 }}>
      <div ref={containerRef} style={{ width: '100%', height: '100%' }} />
      <div style={{
        position: 'absolute',
        top: '50%',
        left: '50%',
        transform: 'translate(-50%, -50%)',
        fontSize: '11px',
        fontWeight: 'bold',
        fontFamily: 'Outfit',
      }}>
        {percent}%
      </div>
    </div>
  )
}

// AntV G2 折线趋势图
function AntVG2LineChart({ themeMode }: { themeMode: 'light' | 'dark' }) {
  const containerRef = useRef<HTMLDivElement>(null)

  useEffect(() => {
    if (!containerRef.current) return
    containerRef.current.innerHTML = ''

    const chart = new Chart({
      container: containerRef.current,
      autoFit: true,
      height: 140,
    })

    chart
      .line()
      .data([
        { date: '5/6', value: 118 },
        { date: '5/13', value: 76 },
        { date: '5/20', value: 78 },
        { date: '5/27', value: 65 },
        { date: '6/3', value: 110 },
      ])
      .encode('x', 'date')
      .encode('y', 'value')
      .style('stroke', '#687BFF')
      .style('lineWidth', 3)
      .animate('enter', { type: 'fadeIn' })

    chart.render()

    return () => {
      chart.destroy()
    }
  }, [themeMode])

  return <div ref={containerRef} style={{ width: '100%', height: 140 }} />
}

// AntV G2 部门人数柱状图
function AntVG2BarChart({ themeMode }: { themeMode: 'light' | 'dark' }) {
  const containerRef = useRef<HTMLDivElement>(null)

  useEffect(() => {
    if (!containerRef.current) return
    containerRef.current.innerHTML = ''

    const chart = new Chart({
      container: containerRef.current,
      autoFit: true,
      height: 140,
    })

    chart
      .interval()
      .data([
        { dept: '产品', count: 65 },
        { dept: '研发', count: 92 },
        { dept: '市场', count: 54 },
        { dept: '销售', count: 72 },
        { dept: '客服', count: 48 },
        { dept: '职能', count: 38 },
      ])
      .encode('x', 'dept')
      .encode('y', 'count')
      .encode('color', 'dept')
      .scale('color', {
        range: ['#687BFF', '#65D6BE', '#A98BFF', '#FF9B86', '#F3C96B', '#65B9FF']
      })
      .legend(false)

    chart.render()

    return () => {
      chart.destroy()
    }
  }, [themeMode])

  return <div ref={containerRef} style={{ width: '100%', height: 140 }} />
}

export function ScaffoldPage({ page }: { page: PageDefinition }) {
  const location = useLocation()
  const isForm = page.kind === 'form'
  const isDetail = page.kind === 'detail'
  const isReport = page.kind === 'reports'
  const isProfile = page.kind === 'profile'
  const isAttendance = page.kind === 'attendance'
  const isSalary = page.kind === 'salary'
  const isSystem = page.title === '系统设置'
  const isApproval = page.title === '审批中心'
  const isTimeAndPay = ['/attendance', '/salary', '/reports'].some((path) => location.pathname.startsWith(path))
  const isPersonalCenter = location.pathname.startsWith('/profile') || location.pathname.startsWith('/me/')
  const heroVariant = isPersonalCenter ? 'main-3' : isTimeAndPay ? 'main-2' : 'main-1'
  const HeroArtwork = heroVariant === 'main-3' ? HeroMain3 : heroVariant === 'main-2' ? HeroMain2 : HeroMain1
  
  const heading = useMemo(() => page.title, [page.title])
  const [activeTab, setActiveTab] = useState(page.tabs ? page.tabs[0] : '')

  return (
    <div className="scaffold-page">
      {/* 融合 Liquid Glass 原型插画的 Hero 区域 */}
      <section className="page-hero">
        <div className="hero-copy">
          <span className="page-eyebrow">{page.eyebrow}</span>
          <Typography.Title level={1}>
            {heading} 
            {isSystem && (
              <span style={{ fontSize: '11.5px', fontWeight: 'normal', opacity: 0.75, marginLeft: '8px', border: '1px solid rgba(104, 123, 255, 0.4)', padding: '2px 8px', borderRadius: '12px', background: 'rgba(104, 123, 255, 0.08)' }}>
                <SettingOutlined /> 仅系统管理员可见
              </span>
            )}
          </Typography.Title>
          <Typography.Paragraph style={{ marginBottom: '16px', fontSize: '13.5px', lineHeight: 1.6, opacity: 0.9 }}>
            {isSystem 
              ? '安全、可控、灵活的系统管理。在这里，您可以全面管理系统配置、权限、集成与安全，确保组织高效运营。' 
              : isApproval 
                ? '高效审批，驱动组织协同。让每一次审批都清晰、透明、有迹可循。'
                : page.description}
          </Typography.Paragraph>
          {isSystem && (
            <div style={{ display: 'flex', alignItems: 'center', gap: '6px', fontSize: '12px', opacity: 0.8, marginBottom: '20px' }}>
              <span style={{ display: 'inline-block', width: '6px', height: '6px', borderRadius: '50%', background: '#65D6BE' }} />
              <span>当前环境：</span><strong>生产环境</strong>
            </div>
          )}
          <Space wrap>
            {isSystem ? (
              <>
                <Button type="primary" onClick={() => setActiveTab('字典')}>
                  配置业务字典 <ArrowRightOutlined />
                </Button>
                <Button type="default" onClick={() => {
                  const el = document.getElementById('system-health-section')
                  el?.scrollIntoView({ behavior: 'smooth' })
                }}>
                  查看系统状态
                </Button>
              </>
            ) : (
              page.actions?.slice(0, 3).map((action, index) => (
                <Button key={action} type={index === 0 ? 'primary' : 'default'}>
                  {action}
                  {index === 0 && <ArrowRightOutlined />}
                </Button>
              ))
            )}
          </Space>
        </div>
        <div className="page-hero-art-layer" aria-hidden="true">
          <HeroArtwork className={`page-hero-art page-hero-art-${heroVariant}`} />
        </div>
      </section>

      {page.tabs && (
        <Segmented 
          className="page-tabs" 
          options={page.tabs} 
          value={activeTab} 
          onChange={(val) => setActiveTab(val as string)} 
        />
      )}

      {isSystem ? (
        activeTab === '总览' ? (
          <SystemSettingsScaffold setActiveTab={setActiveTab} />
        ) : (
          <SystemSubtabScaffold tabName={activeTab} />
        )
      ) : isApproval ? (
        <ApprovalScaffold />
      ) : isForm ? (
        <FormScaffold page={page} />
      ) : isDetail ? (
        <DetailScaffold page={page} />
      ) : isReport ? (
        <ReportScaffold page={page} />
      ) : isProfile ? (
        <ProfileScaffold />
      ) : isAttendance ? (
        <AttendanceScaffold />
      ) : isSalary ? (
        <SalaryScaffold />
      ) : page.kind === 'overview' ? (
        <OverviewScaffold />
      ) : (
        <WorkspaceScaffold page={page} showMetrics={Boolean(page.tabs)} />
      )}
    </div>
  )
}

// 首页工作台 (人事人板)
function OverviewScaffold() {
  const { themeMode } = useThemeStore()
  return (
    <>
      <MetricRow />
      <section className="scaffold-grid scaffold-grid--overview" aria-label="组织与成员概览">
        <Card title="组织与人员概览" extra={<Button type="link">查看详情</Button>} className="glass-card organization-summary-card">
          <div className="overview-split">
            <div className="ring-chart">
              <strong>86</strong>
              <span>在职员工</span>
            </div>
            <div className="legend-list">
              <span>
                <i className="dot blue" />正式员工 <b>72</b>
              </span>
              <span>
                <i className="dot purple" />试用期 <b>8</b>
              </span>
              <span>
                <i className="dot green" />实习生 <b>4</b>
              </span>
            </div>
          </div>
        </Card>
        <Card title="即将到来" className="glass-card organization-timeline-card">
          <TimelineList />
        </Card>
        <Card title="AI 洞察与建议" className="glass-card organization-ai-card ai-card">
          <div className="ai-badge-container" style={{ margin: '12px 0 16px', display: 'flex', justifyContent: 'center' }}>
            <FloraAgent state="happy" size={56} />
          </div>

          <Typography.Paragraph>本月组织状态平稳，有 3 项流程建议优先处理。</Typography.Paragraph>
          <Button type="link">
            查看建议 <ArrowRightOutlined />
          </Button>
        </Card>
        <Card title="成长趋势 (AntV G2 渲染)" className="glass-card organization-growth-card">
          <AntVG2LineChart themeMode={themeMode} />
        </Card>
        <Card title="快捷入口" className="glass-card organization-quick-card">
          <div className="quick-grid">
            {['组织架构', '员工名录', '审批待办', '考勤月报'].map((item, index) => (
              <button key={item}>
                <span>{index % 2 ? <CalendarOutlined /> : <ApartmentOutlined />}</span>
                {item}
              </button>
            ))}
          </div>
        </Card>
      </section>
    </>
  )
}

// 考勤工作台 (Liquid Glass 质感)
function AttendanceScaffold() {
  const attendanceMetrics = [
    { label: '在岗出勤率', value: '98.5%', desc: '较上月 +1.2%', tone: 'mint', icon: <CalendarOutlined /> },
    { label: '迟到/早退', value: '12', desc: '人次', tone: 'peach', icon: <FieldTimeOutlined /> },
    { label: '本月累计加班', value: '342', desc: '小时', tone: 'violet', icon: <ClockCircleOutlined /> },
    { label: '请假申请', value: '28', desc: '待处理 5', tone: 'sky', icon: <FileTextOutlined /> },
  ]

  return (
    <>
      <div className="scaffold-metrics-row">
        {attendanceMetrics.map((item) => (
          <div className="glass-card decor-card" key={item.label} style={{ flex: 1, padding: '20px 24px', display: 'flex', alignItems: 'center', gap: 16 }}>
            <CardCorner1 className="card-corner-decor" />
            <div className={`icon-box-${item.tone}`} style={{ width: 48, height: 48, borderRadius: '16px', display: 'grid', placeItems: 'center', fontSize: 22 }}>
              {item.icon}
            </div>
            <div>
              <div style={{ fontSize: 13, opacity: 0.7, marginBottom: 4 }}>{item.label}</div>
              <div style={{ fontSize: 24, fontWeight: 700, fontFamily: 'Outfit' }}>
                {item.value} <span style={{ fontSize: 12, fontWeight: 400, opacity: 0.6, marginLeft: 8 }}>{item.desc}</span>
              </div>
            </div>
          </div>
        ))}
      </div>
      <Row gutter={[16, 16]} style={{ marginTop: 16 }}>
        <Col xs={24} lg={16}>
          <Card title="考勤异常日历" className="glass-card panel-tall">
            <div style={{ display: 'grid', placeItems: 'center', height: '300px', opacity: 0.5 }}>
              [考勤数据面板日历视图占位]
            </div>
          </Card>
        </Col>
        <Col xs={24} lg={8}>
          <Card title="近期异常流转" className="glass-card panel-tall" extra={<Button type="link">查看全部</Button>}>
            <div style={{ display: 'grid', placeItems: 'center', height: '300px', opacity: 0.5 }}>
              [异常处理时间线占位]
            </div>
          </Card>
        </Col>
      </Row>
    </>
  )
}

// 薪酬工作台 (Liquid Glass 质感)
function SalaryScaffold() {
  const salaryMetrics = [
    { label: '本月算薪人数', value: '86', desc: '含试用期', tone: 'blue', icon: <TeamOutlined /> },
    { label: '人力总成本', value: '***', desc: '万元', tone: 'yellow', icon: <DollarOutlined /> },
    { label: '薪酬异动调整', value: '14', desc: '人次', tone: 'mint', icon: <SwapOutlined /> },
    { label: '待审核批次', value: '2', desc: '需复核', tone: 'peach', icon: <AuditOutlined /> },
  ]

  return (
    <>
      <div className="scaffold-metrics-row">
        {salaryMetrics.map((item) => (
          <div className="glass-card decor-card" key={item.label} style={{ flex: 1, padding: '20px 24px', display: 'flex', alignItems: 'center', gap: 16 }}>
            <CardCorner1 className="card-corner-decor" />
            <div className={`icon-box-${item.tone}`} style={{ width: 48, height: 48, borderRadius: '16px', display: 'grid', placeItems: 'center', fontSize: 22 }}>
              {item.icon}
            </div>
            <div>
              <div style={{ fontSize: 13, opacity: 0.7, marginBottom: 4 }}>{item.label}</div>
              <div style={{ fontSize: 24, fontWeight: 700, fontFamily: 'Outfit' }}>
                {item.value} <span style={{ fontSize: 12, fontWeight: 400, opacity: 0.6, marginLeft: 8 }}>{item.desc}</span>
              </div>
            </div>
          </div>
        ))}
      </div>
      <Row gutter={[16, 16]} style={{ marginTop: 16 }}>
        <Col xs={24} lg={12}>
          <Card title="薪资结构分布" className="glass-card panel-tall">
            <div style={{ display: 'grid', placeItems: 'center', height: '300px', opacity: 0.5 }}>
              [结构饼图占位]
            </div>
          </Card>
        </Col>
        <Col xs={24} lg={12}>
          <Card title="算薪批次进度" className="glass-card panel-tall" extra={<Button type="link">处理</Button>}>
            <div style={{ display: 'grid', placeItems: 'center', height: '300px', opacity: 0.5 }}>
              [算薪批次时间轴视图占位]
            </div>
          </Card>
        </Col>
      </Row>
    </>
  )
}

// 全新系统设置中心总览 (还原原型图)
function SystemSettingsScaffold({ setActiveTab }: { setActiveTab: (tab: string) => void }) {
  const { themeMode } = useThemeStore()
  const navigate = useNavigate()

  // 6张核心配置卡片数据
  const configItems = [
    { name: '权限管理', desc: '配置角色权限、数据范围与访问控制', status: '打开角色权限', icon: <SettingOutlined />, color: '#687BFF', tone: 'blue', tab: '参数', path: '/system/roles' },
    { name: '角色与账户管理', desc: '管理角色、成员与账号生命周期', status: '打开用户管理', icon: <UsergroupAddOutlined />, color: '#A98BFF', tone: 'violet', tab: '参数', path: '/system/users' },
    { name: '菜单与模块配置', desc: '自定义系统菜单与功能模块', status: '16 类业务菜单', icon: <BookOutlined />, color: '#65B9FF', tone: 'sky', tab: '参数' },
    { name: '通知与流程设置', desc: '配置系统通知、审批流与提醒规则', status: '8 套活动模板', icon: <MailOutlined />, color: '#FF9B86', tone: 'peach', tab: '参数' },
    { name: '安全与审计日志', desc: '保障系统安全，追踪关键操作', status: '高强度安全级别', icon: <SafetyCertificateOutlined />, color: '#65D6BE', tone: 'mint', tab: '参数' },
    { name: '集成与 API 管理', desc: '管理第三方系统集成与 API 接入', status: '已连接 6 个系统', icon: <CustomerServiceOutlined />, color: '#F3C96B', tone: 'yellow', tab: '参数' },
  ]

  // 4个顶部核心指标卡数据
  const sysMetrics = [
    { label: '账户状态', value: '健康', desc: '所有系统服务运行正常', color: '#65D6BE', tone: 'mint', isTrend: true },
    { label: '角色权限', value: '28', desc: '个角色已配置', color: '#A98BFF', tone: 'violet' },
    { label: '安全健康', value: '良好', desc: '安全防护已启用', color: '#65B9FF', tone: 'sky' },
    { label: '集成状态', value: '6', desc: '个集成已连接', color: '#FF9B86', tone: 'peach' },
  ]

  // 触发 AI 优化提问
  const handleTriggerAI = () => {
    window.dispatchEvent(new CustomEvent('trigger-flora', { detail: '分析并优化系统角色和冗余业务字典' }))
  }

  return (
    <div style={{ animation: 'page-in 0.4s ease both' }}>
      {/* 1. 顶部 4 个横向指标卡 */}
      <Row gutter={[12, 12]} style={{ marginBottom: 20 }}>
        {sysMetrics.map((item, idx) => (
          <Col xs={12} lg={6} key={item.label}>
            <Card className={`glass-card metric-card-glow ${item.tone}`} style={{ height: '100%' }} bodyStyle={{ padding: '16px 20px' }}>
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start' }}>
                <div>
                  <div style={{ fontSize: '12px', opacity: 0.65, marginBottom: '6px' }}>{item.label}</div>
                  <div style={{ display: 'flex', alignItems: 'baseline', gap: '4px' }}>
                    <span style={{ fontSize: '24px', fontWeight: 700, color: item.tone === 'mint' ? '#269d81' : 'inherit' }}>{item.value}</span>
                    <span style={{ fontSize: '11px', opacity: 0.7 }}>{item.desc}</span>
                  </div>
                </div>
                <div className={`icon-box-${item.tone}`} style={{ width: '32px', height: '32px', borderRadius: '50%', display: 'grid', placeItems: 'center', fontSize: '14px' }}>
                  {idx === 0 ? <SyncOutlined /> : idx === 1 ? <UsergroupAddOutlined /> : idx === 2 ? <SafetyCertificateOutlined /> : <CustomerServiceOutlined />}
                </div>
              </div>
              {item.isTrend ? (
                <div style={{ height: '25px', marginTop: '10px' }}>
                  <MiniTrendChart data={[70, 72, 70, 75, 70, 71, 70, 73, 70]} color="#65D6BE" />
                </div>
              ) : (
                <div style={{ fontSize: '11px', opacity: 0.5, marginTop: '20px' }}>
                  配置在 2 小时前已更新
                </div>
              )}
            </Card>
          </Col>
        ))}
      </Row>

      {/* 2. 中间 3x2 网格功能卡片 */}
      <Row gutter={[16, 16]} style={{ marginBottom: 20 }}>
        {configItems.map((item, idx) => (
          <Col xs={24} md={12} lg={8} key={item.name}>
            <Card 
              className={`glass-card decor-card ${idx % 2 ? 'decor-card-2' : ''}`}
              style={{ cursor: 'pointer', height: '100%' }}
              bodyStyle={{ padding: '20px 24px', height: '100%', display: 'flex', flexDirection: 'column' }}
              onClick={() => item.path ? navigate(item.path) : setActiveTab(item.tab)}
            >
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 12 }}>
                <div className={`icon-box-${item.tone}`} style={{ width: '40px', height: '40px', borderRadius: '12px', display: 'grid', placeItems: 'center', fontSize: '18px' }}>
                  {item.icon}
                </div>
                <RightOutlined style={{ fontSize: '12px', opacity: 0.45 }} />
              </div>
              <h3 style={{ fontSize: '15px', fontWeight: 600, marginBottom: '6px', zIndex: 1 }}>{item.name}</h3>
              <p style={{ fontSize: '12px', opacity: 0.65, lineHeight: 1.5, marginBottom: '16px', flex: 1, zIndex: 1 }}>{item.desc}</p>
              <div style={{ zIndex: 1 }}>
                <span style={{ fontSize: '11px', fontWeight: 500, padding: '3px 8px', borderRadius: '10px', background: `rgba(${hexToRgb(item.color)}, 0.08)`, color: item.color }}>
                  {item.status}
                </span>
              </div>
            </Card>
          </Col>
        ))}
      </Row>

      {/* 3. 底部状态与建议 */}
      <Row gutter={[16, 16]}>
        {/* 系统健康度与运行状态 */}
        <Col xs={24} xl={10}>
          <Card id="system-health-section" title="系统运行状态" className="glass-card" style={{ height: '100%' }}>
            <Row align="middle" justify="space-around" style={{ height: '100%', padding: '10px 0' }}>
              <Col span={12} style={{ display: 'flex', flexDirection: 'column', alignItems: 'center' }}>
                <AntVG2Ring percent={99} color="#65D6BE" />
                <span style={{ fontSize: '12px', marginTop: '8px', opacity: 0.7 }}>服务可用率 (G2)</span>
              </Col>
              <Col span={12} style={{ display: 'flex', flexDirection: 'column', alignItems: 'center' }}>
                <AntVG2Ring percent={100} color="#687BFF" />
                <span style={{ fontSize: '12px', marginTop: '8px', opacity: 0.7 }}>今日任务成功率 (G2)</span>
              </Col>
            </Row>
            <div style={{ marginTop: '20px', padding: '12px', background: 'rgba(113, 132, 166, 0.05)', borderRadius: 12 }}>
              <Row gutter={[8, 8]} style={{ fontSize: '12px' }}>
                <Col span={12}>
                  <Space><SyncOutlined spin style={{ color: '#65D6BE' }} /> <span>状态：在线运行</span></Space>
                </Col>
                <Col span={12}>
                  <Space><ExclamationCircleOutlined style={{ color: '#F3C96B' }} /> <span>安全提醒：0 警告</span></Space>
                </Col>
                <Col span={24} style={{ marginTop: '6px' }}>
                  <span style={{ opacity: 0.6 }}>最近自动备份：今天 04:30:12 (AWS 华东区)</span>
                </Col>
              </Row>
            </div>
          </Card>
        </Col>

        {/* 最近配置变更 */}
        <Col xs={24} md={12} xl={7}>
          <Card title="最近配置变更" className="glass-card" style={{ height: '100%' }}>
            <div className="settings-timeline">
              {[
                { who: '林夏', time: '10:15', what: '修改了 通知模板-入职周年', check: '免审核', color: '#65D6BE' },
                { who: '张华', time: '09:30', what: '停用了 账户角色-考勤专员', check: '需要复核', color: '#F3C96B' },
                { who: '系统自动', time: '04:30', what: '执行了 定时任务-自动备份', check: '免审核', color: '#65B9FF' },
              ].map((item, idx) => (
                <div className="settings-timeline-item" key={idx}>
                  <div className="settings-timeline-line"></div>
                  <div className="settings-timeline-dot" style={{ background: item.color }}></div>
                  <div className="settings-timeline-content">
                    <strong>{item.who}</strong> <span style={{ opacity: 0.6 }}>({item.time})</span>
                    <p style={{ margin: '2px 0 0', fontSize: '11px', opacity: 0.8 }}>{item.what}</p>
                    <div className="settings-timeline-meta">
                      <Tag color={item.check === '免审核' ? 'success' : 'warning'} style={{ fontSize: '9px', padding: '0 4px', margin: 0 }}>
                        {item.check}
                      </Tag>
                    </div>
                  </div>
                </div>
              ))}
            </div>
          </Card>
        </Col>

        {/* AI 配置建议 */}
        <Col xs={24} md={12} xl={7}>
          <Card title="AI 配置优化建议" className="glass-card settings-ai-advice-card decor-card-3" style={{ height: '100%' }}>
            <CardCorner1 className="card-corner-decor" />
            <div style={{ display: 'flex', flexDirection: 'column', height: '100%' }}>
              <div className="settings-ai-advice-avatar-container" style={{ margin: '8px 0 12px', display: 'flex', justifyContent: 'flex-start' }}>
                <FloraAgent state="reminder" size={56} />
              </div>

              <p style={{ fontSize: '12.5px', lineHeight: 1.6, margin: '14px 0 20px', opacity: 0.85, zIndex: 1 }}>
                “检测到 3 个长期未分配用户的冗余权限角色，以及 2 条可合并的业务字典配置项目。”
              </p>
              <Button 
                type="primary" 
                block 
                onClick={handleTriggerAI}
                style={{ marginTop: 'auto', zIndex: 1 }}
              >
                查看优化建议
              </Button>
            </div>
          </Card>
        </Col>
      </Row>
    </div>
  )
}

// 辅助函数：十六进制颜色转 rgb 以设置透明 background
function hexToRgb(hex: string) {
  const clean = hex.replace('#', '')
  const r = parseInt(clean.substring(0, 2), 16)
  const g = parseInt(clean.substring(2, 4), 16)
  const b = parseInt(clean.substring(4, 6), 16)
  return `${r}, ${g}, ${b}`
}

// 系统设置下的非总览子页签骨架
function SystemSubtabScaffold({ tabName }: { tabName: string }) {
  const columns = [
    { title: '配置项 / 属性名', dataIndex: 'name' },
    { title: '唯一标识', dataIndex: 'code' },
    { title: '当前配置值', dataIndex: 'value', render: (val: string) => <Tag color="blue">{val}</Tag> },
    { title: '最新操作人', dataIndex: 'user' },
    { title: '操作', render: () => <Button type="link">配置变更</Button> }
  ]

  const data = tabName === '字典' ? [
    { key: '1', name: '部门层级字典', code: 'SYS_DEPT_LEVEL', value: '3 级架构', user: '林夏' },
    { key: '2', name: '员工在职状态', code: 'HR_WORK_STATUS', value: '在职/离职/试用', user: '张华' },
    { key: '3', name: '请假流程类型', code: 'SYS_LEAVE_TYPE', value: '年假/事假/病假', user: '系统自动' },
  ] : [
    { key: '1', name: '密码最少位数限制', code: 'SEC_PWD_MIN_LEN', value: '8 位', user: '林夏' },
    { key: '2', name: '备份存储路径限制', code: 'SYS_BACKUP_PATH', value: '/var/backup/flowora', user: '系统自动' },
    { key: '3', name: 'AI 交互智能深度', code: 'AI_MODEL_DEPTH', value: 'DeepSeek-Reasoning', user: '林夏' },
  ]

  return (
    <Card className="glass-card" title={`${tabName} 管理清单`} extra={<Button type="primary" icon={<PlusOutlined />}>新增属性</Button>}>
      <Table columns={columns} dataSource={data} pagination={false} size="small" />
    </Card>
  )
}

// 基础 KPI 行
function MetricRow() {
  return (
    <Row gutter={[12, 12]} className="metric-row">
      {metricItems.map((item, index) => (
        <Col xs={12} lg={6} key={item.label}>
          <Card className={`glass-card metric-card metric-${item.color}`}>
            <div className="metric-icon">
              {index === 0 ? (
                <TeamOutlined />
              ) : index === 1 ? (
                <UserOutlined />
              ) : index === 2 ? (
                <ClockCircleOutlined />
              ) : (
                <CheckCircleFilled />
              )}
            </div>
            <Statistic title={item.label} value={item.value} />
            <span>{item.trend}</span>
          </Card>
        </Col>
      ))}
    </Row>
  )
}

function WorkspaceScaffold({ page, showMetrics = false }: { page: PageDefinition; showMetrics?: boolean }) {
  const isFlowWorkspace = page.title === '人事流程'

  return (
    <div className={`scaffold-workspace ${isFlowWorkspace ? 'scaffold-workspace--flows' : ''}`}>
      {showMetrics && <MetricRow />}
      <section className={isFlowWorkspace ? 'scaffold-grid scaffold-grid--workspace' : ''}>
        <Card className="glass-card workspace-card" title="工作列表" extra={<Tag color="blue">已接入数据</Tag>}>
          <div className="toolbar" style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 16, flexWrap: 'wrap', gap: 12 }}>
            <Space wrap>
              <Input prefix={<SearchOutlined />} placeholder="搜索名称、编号或关键字" style={{ borderRadius: 8 }} />
              <Button icon={<FilterOutlined />} style={{ borderRadius: 8 }}>筛选</Button>
            </Space>
            <Space wrap>
              <Button style={{ borderRadius: 8 }}>导出</Button>
              <Button type="primary" icon={<PlusOutlined />} style={{ borderRadius: 8 }}>
                新增
              </Button>
            </Space>
          </div>
          <Table
            pagination={{ defaultPageSize: 5, total: 3, showSizeChanger: true, showQuickJumper: true }}
            dataSource={rows}
            columns={[
              { title: '名称 / 主题', dataIndex: 'name', render: (val) => <strong style={{ fontSize: '13px' }}>{val}</strong> },
              { title: '所属组织', dataIndex: 'owner' },
              {
                title: '状态',
                dataIndex: 'status',
                render: (value) => <Tag color={value === '待联调' ? 'processing' : 'default'} style={{ margin: 0 }}>{value}</Tag>,
              },
              { title: '更新时间', dataIndex: 'updated' },
              { title: '操作', render: () => <Button type="link" size="small" style={{ padding: 0 }}>查看 <ArrowRightOutlined /></Button> },
            ]}
          />
        </Card>
        {isFlowWorkspace && (
          <aside className="flow-workspace-aside" aria-label="人事流程快捷操作">
            <Card className="glass-card flow-pulse-card" title="流程节奏">
              <div className="flow-pulse-row"><span>待补充资料</span><strong>06</strong></div>
              <div className="flow-pulse-row"><span>本周待办</span><strong>12</strong></div>
              <div className="flow-pulse-row"><span>已完成归档</span><strong>24</strong></div>
            </Card>
            <Card className="glass-card flow-action-card" title="快捷发起">
              <Button type="primary" block>发起入职流程 <ArrowRightOutlined /></Button>
              <Button block>发起转正申请</Button>
              <Button block>发起岗位调动</Button>
            </Card>
          </aside>
        )}
      </section>
    </div>
  )
}

function FormScaffold({ page }: { page: PageDefinition }) {
  return (
    <Card className="glass-card form-card">
      <div className="form-progress">
        <span className="active">01 基础信息</span>
        <span>02 业务说明</span>
        <span>03 附件与确认</span>
      </div>
      <Row gutter={[24, 24]}>
        <Col xs={24} lg={16}>
          <div className="form-lines">
            <h3>基础资料</h3>
            <div className="field-grid">
              <span>申请人员</span>
              <span>所属组织</span>
              <span>生效日期</span>
              <span>业务原因</span>
            </div>
            <h3>补充说明</h3>
            <div className="text-area-placeholder" />
          </div>
        </Col>
        <Col xs={24} lg={8}>
          <aside className="form-aside">
            <span>FLOW GUIDE</span>
            <h3>流程说明</h3>
            <p>{page.description}</p>
            <Tag color="blue">尚未提交</Tag>
          </aside>
        </Col>
      </Row>
      <Space className="form-actions">
        {page.actions?.map((action, index) => (
          <Button key={action} type={index === page.actions!.length - 1 ? 'primary' : 'default'}>
            {action}
          </Button>
        ))}
      </Space>
    </Card>
  )
}

function DetailScaffold({ page }: { page: PageDefinition }) {
  return (
    <div style={{ animation: 'page-in 0.4s ease both' }}>
      <Row gutter={[16, 16]}>
        {/* 左栏：详情摘要与进度 */}
        <Col xs={24} lg={8}>
          <Card className="glass-card decor-card" title="详情摘要" style={{ height: '100%' }}>
            <CardCorner1 className="card-corner-decor" />
            <div style={{ display: 'flex', flexDirection: 'column', alignItems: 'center', textAlign: 'center', padding: '10px 0 20px' }}>
              <Progress
                type="circle"
                percent={35}
                size={86}
                strokeColor={{ '0%': '#687BFF', '100%': '#65D6BE' }}
                style={{ marginBottom: 16 }}
              />
              <span className="page-eyebrow" style={{ fontSize: '10px', letterSpacing: '1px' }}>流程进度：35%</span>
              <Typography.Title level={4} style={{ margin: '8px 0 4px', fontSize: '16px' }}>等待服务端详情数据</Typography.Title>
              <p style={{ fontSize: '12px', opacity: 0.7, margin: 0 }}>{page.description || '当前流程正在等待下级审批节点处理'}</p>
            </div>
            
            <div style={{ borderTop: '1px solid rgba(113, 132, 166, 0.12)', paddingTop: 16, display: 'flex', flexDirection: 'column', gap: 10, fontSize: '12px' }}>
              <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                <span style={{ opacity: 0.6 }}>流程发起人:</span>
                <strong>林夏 (产品设计中心)</strong>
              </div>
              <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                <span style={{ opacity: 0.6 }}>流程类型:</span>
                <Tag color="blue" style={{ margin: 0, fontSize: '10px' }}>业务申请</Tag>
              </div>
              <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                <span style={{ opacity: 0.6 }}>创建时间:</span>
                <span>2026-07-14 10:30</span>
              </div>
            </div>
          </Card>
        </Col>

        {/* 右栏：节点时间线与附件 */}
        <Col xs={24} lg={16}>
          <Card className="glass-card" title="审批流转记录" style={{ marginBottom: 16 }}>
            <div className="workflow-timeline" style={{ padding: '4px 0' }}>
              {[
                { title: '发起人林夏提交申请', time: '2026-07-14 10:30', status: 'done', color: '#65D6BE', desc: '提议进行下季度交互原型规范改版' },
                { title: '设计负责人确认', time: '2026-07-14 11:15', status: 'done', color: '#65D6BE', desc: '确认改版计划，无冗余配置项' },
                { title: 'HR 与组织部终审', time: '处理中...', status: 'current', color: '#687BFF', desc: '等待角色授权和团队编制审批' },
              ].map((item, idx) => (
                <div className="workflow-step" key={idx}>
                  <div className="workflow-step-line"></div>
                  <div className="workflow-step-bullet" style={{ background: item.color, color: '#fff' }}>
                    {item.status === 'done' ? '✓' : idx + 1}
                  </div>
                  <div className="workflow-step-content" style={{ paddingBottom: idx === 2 ? 0 : 20 }}>
                    <strong style={{ fontSize: '13px' }}>{item.title}</strong>
                    <div style={{ fontSize: '11px', opacity: 0.5, margin: '2px 0' }}>{item.time}</div>
                    <p style={{ margin: 0, fontSize: '12px', opacity: 0.75 }}>{item.desc}</p>
                  </div>
                </div>
              ))}
            </div>
          </Card>

          <Card className="glass-card" title="关联附件与文档">
            <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
              {[
                { name: 'Flowora_前端代理视觉改版设计提案.pdf', size: '4.2 MB', ext: 'PDF' },
                { name: '系统管理与数据洞察高保真原型.zip', size: '18.7 MB', ext: 'ZIP' },
              ].map((file) => (
                <div key={file.name} style={{ display: 'flex', alignItems: 'center', gap: 12, padding: '10px 14px', borderRadius: 10, background: 'rgba(255, 255, 255, 0.2)', border: '1px solid rgba(255, 255, 255, 0.3)' }}>
                  <div style={{ width: '36px', height: '36px', borderRadius: '8px', background: 'rgba(104, 123, 255, 0.12)', color: '#687BFF', display: 'grid', placeItems: 'center', fontWeight: 'bold', fontSize: '12px' }}>
                    {file.ext}
                  </div>
                  <div style={{ flex: 1, fontSize: '12.5px' }}>
                    <div style={{ fontWeight: 600 }}>{file.name}</div>
                    <span style={{ fontSize: '11px', opacity: 0.5 }}>{file.size} · 已通过病毒扫描</span>
                  </div>
                  <Button size="small" icon={<DownloadOutlined />} style={{ borderRadius: 6 }}>下载</Button>
                </div>
              ))}
            </div>
          </Card>
        </Col>
      </Row>
    </div>
  )
}

function ReportScaffold({ page }: { page: PageDefinition }) {
  const { themeMode } = useThemeStore()

  // 5指标数据
  const reportMetrics = [
    { label: '在职人数', value: '1,286', desc: '较上月 +2.3%', color: '#687BFF', tone: 'blue', data: [1200, 1220, 1210, 1230, 1250, 1260, 1286] },
    { label: '离职率', value: '8.7%', desc: '较上月 -0.6%', color: '#FF9B86', tone: 'peach', data: [9.5, 9.2, 9.0, 8.9, 8.8, 8.7] },
    { label: '招聘完成率', value: '68%', desc: '本月', color: '#65D6BE', tone: 'mint', isRing: true },
    { label: '考勤达标率', value: '96.3%', desc: '较上月 +1.8%', color: '#65B9FF', tone: 'sky', data: [95.0, 95.5, 96.0, 95.8, 96.3] },
    { label: '培训参与率', value: '72%', desc: '较上月 +6%', color: '#A98BFF', tone: 'violet', data: [65, 68, 70, 72] },
  ]

  const handleAskAI = () => {
    window.dispatchEvent(new CustomEvent('trigger-flora', { detail: '帮我分析一下目前的部门人效与招聘漏斗数据' }))
  }

  return (
    <div style={{ animation: 'page-in 0.4s ease both' }}>
      {/* 顶部统计周期筛选栏 */}
      <Card className="glass-card report-filter" style={{ marginBottom: 16 }} bodyStyle={{ padding: '12px 20px' }}>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 12 }}>
          <Space wrap>
            <span style={{ fontSize: '13px', fontWeight: 500, opacity: 0.7 }}>统计周期</span>
            <Button size="small" style={{ borderRadius: 8 }}>2026 年 07 月</Button>
            <Button size="small" icon={<FilterOutlined />} style={{ borderRadius: 8 }}>筛选范围</Button>
          </Space>
          <Button type="primary" size="small" icon={<DownloadOutlined />} style={{ borderRadius: 8 }}>
            {page.actions?.[0] || '导出报表'}
          </Button>
        </div>
      </Card>

      {/* 5指标卡片行 */}
      <Row gutter={[12, 12]} style={{ marginBottom: 16 }}>
        {reportMetrics.map((item) => (
          <Col xs={24} sm={12} lg={4} style={{ flex: '1 1 20%' }} key={item.label}>
            <Card className="glass-card" bodyStyle={{ padding: '14px 16px', height: '100%' }}>
              <div style={{ fontSize: '11.5px', opacity: 0.6, marginBottom: 4 }}>{item.label}</div>
              <div style={{ display: 'flex', alignItems: 'baseline', gap: 4, marginBottom: 6 }}>
                <span style={{ fontSize: '20px', fontWeight: 700 }}>{item.value}</span>
                <span style={{ fontSize: '9px', opacity: 0.7, color: item.desc.includes('+') ? '#269d81' : item.desc.includes('-') ? '#e47c6c' : 'inherit' }}>{item.desc}</span>
              </div>
              {item.isRing ? (
                <div style={{ display: 'flex', justifyContent: 'center', height: '32px', alignItems: 'center' }}>
                  <Progress type="circle" percent={68} size={30} strokeColor="#65D6BE" />
                </div>
              ) : (
                <MiniTrendChart data={item.data || []} color={item.color} />
              )}
            </Card>
          </Col>
        ))}
      </Row>

      {/* 3列图表区 */}
      <Row gutter={[12, 12]} style={{ marginBottom: 16 }}>
        <Col xs={24} lg={8}>
          <Card className="glass-card" title="部门人效对比 (本月)">
            <AntVG2BarChart themeMode={themeMode} />
          </Card>
        </Col>
        <Col xs={24} lg={8}>
          <Card className="glass-card" title="招聘漏斗 (本月)" bodyStyle={{ padding: '18px 24px' }}>
            <div style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
              {[
                { label: '简历投递', count: 1256, percent: 100, color: 'var(--accent-blue)' },
                { label: '简历筛选', count: 368, percent: 29.3, color: 'var(--accent-violet)' },
                { label: '面试阶段', count: 152, percent: 41.3, color: 'var(--accent-sky)' },
                { label: 'Offer 发放', count: 68, percent: 44.7, color: 'var(--accent-peach)' },
                { label: '入职就绪', count: 46, percent: 67.6, color: 'var(--accent-mint)' },
              ].map((item, idx) => (
                <div key={item.label} style={{ fontSize: '11.5px' }}>
                  <div style={{ display: 'flex', justifyContent: 'space-between', marginBottom: 2 }}>
                    <strong>{item.label}</strong>
                    <span>{item.count} <small style={{ opacity: 0.65 }}>({idx === 0 ? '基数' : `${item.percent}%`})</small></span>
                  </div>
                  <Progress percent={item.percent} showInfo={false} strokeColor={item.color} strokeWidth={6} style={{ margin: 0 }} />
                </div>
              ))}
            </div>
          </Card>
        </Col>
        <Col xs={24} lg={8}>
          <Card className="glass-card" title="人才成长与学习" bodyStyle={{ padding: '20px 24px' }}>
            <div style={{ display: 'flex', flexDirection: 'column', gap: 14 }}>
              {[
                { label: '内部晋升', val: '23 人', detail: '较上月 +15%', tone: 'violet', icon: <UsergroupAddOutlined /> },
                { label: '人均学习时长', val: '18.6 小时', detail: '较上月 +2.6h', tone: 'sky', icon: <BookOutlined /> },
                { label: '课程完成率', val: '78%', detail: '较上月 +5%', tone: 'mint', icon: <CheckCircleOutlined /> },
              ].map((item) => (
                <div key={item.label} style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between' }}>
                  <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
                    <div className={`icon-box-${item.tone}`} style={{ width: '32px', height: '32px', borderRadius: '50%', display: 'grid', placeItems: 'center', fontSize: '14px' }}>
                      {item.icon}
                    </div>
                    <div>
                      <div style={{ fontSize: '12px', fontWeight: 600 }}>{item.label}</div>
                      <div style={{ fontSize: '10px', opacity: 0.5 }}>已同步上周数据</div>
                    </div>
                  </div>
                  <div style={{ textAlign: 'right' }}>
                    <div style={{ fontSize: '14px', fontWeight: 700 }}>{item.val}</div>
                    <div style={{ fontSize: '10px', opacity: 0.7, color: '#269d81' }}>{item.detail}</div>
                  </div>
                </div>
              ))}
            </div>
          </Card>
        </Col>
      </Row>

      {/* AI 洞察摘要卡片 */}
      <Card className="glass-card decor-card" title="AI 数据洞察摘要">
            <CardCorner1 className="card-corner-decor" />
        <Row align="middle" gutter={[20, 20]}>
          <Col xs={24} md={18}>
            <div style={{ display: 'flex', gap: 12, alignItems: 'flex-start' }}>
              <FloraAgent state="happy" size={44} />
              <div>
                <p style={{ margin: 0, fontSize: '12.5px', lineHeight: 1.6, opacity: 0.9 }}>
                  本月离职率下降 0.6pp，研发团队流失控制良好。招聘漏斗显示简历筛选通过率较低 (29.3%)，可能与当前 JD 职责范围过于宽泛有关，建议优化前端与架构方向的专场招聘说明。
                </p>
                <div style={{ marginTop: 10, display: 'flex', gap: 8, flexWrap: 'wrap' }}>
                  <Tag color="success">整体健康度优秀</Tag>
                  <Tag color="processing">建议优化前端JD</Tag>
                </div>
              </div>
            </div>
          </Col>
          <Col xs={24} md={6} style={{ textAlign: 'right' }}>
            <Button type="primary" onClick={handleAskAI} style={{ borderRadius: 8 }}>
              与 AI 详细分析 <ArrowRightOutlined />
            </Button>
          </Col>
        </Row>
      </Card>
    </div>
  )
}

// 审批趋势图 (G2)
function ApprovalTrendChart() {
  const containerRef = useRef<HTMLDivElement>(null)

  useEffect(() => {
    if (!containerRef.current) return
    containerRef.current.innerHTML = ''

    const chart = new Chart({
      container: containerRef.current,
      autoFit: true,
      height: 140,
    })

    const data = [
      { date: '5/6', type: '提交数', value: 12 },
      { date: '5/6', type: '通过数', value: 8 },
      { date: '5/7', type: '提交数', value: 15 },
      { date: '5/7', type: '通过数', value: 12 },
      { date: '5/8', type: '提交数', value: 18 },
      { date: '5/8', type: '通过数', value: 14 },
      { date: '5/9', type: '提交数', value: 10 },
      { date: '5/9', type: '通过数', value: 9 },
      { date: '5/10', type: '提交数', value: 14 },
      { date: '5/10', type: '通过数', value: 13 },
      { date: '5/11', type: '提交数', value: 20 },
      { date: '5/11', type: '通过数', value: 16 },
      { date: '5/12', type: '提交数', value: 16 },
      { date: '5/12', type: '通过数', value: 15 },
    ]

    chart
      .line()
      .data(data)
      .encode('x', 'date')
      .encode('y', 'value')
      .encode('color', 'type')
      .scale('color', {
        range: ['#687BFF', '#65D6BE']
      })
      .style('lineWidth', 3)
      .animate('enter', { type: 'fadeIn' })

    chart.render()

    return () => {
      chart.destroy()
    }
  }, [])

  return <div ref={containerRef} style={{ width: '100%', height: 140 }} />
}

// 审批工作台 (还原审批中心原型图)
function ApprovalScaffold() {
  const [selectedRowKeys, setSelectedRowKeys] = useState<React.Key[]>([])
  
  const approvalItems = [
    { key: '1', name: '周雨怡', title: '请假申请', reason: '个人事务', date: '5月21日 (周二) 全天', urgency: '紧急', time: '今天 09:30', avatar: '周' },
    { key: '2', name: '吴明远', title: '差旅报销申请', reason: '客户拜访 · 报销金额 ¥1,280.00', date: '5月20日', urgency: '常规', time: '今天 09:15', avatar: '吴' },
    { key: '3', name: '李若彤', title: '加班申请', reason: '项目双周迭代 · 5月17日 18:00-21:00', date: '5月17日', urgency: '常规', time: '昨天 18:45', avatar: '李' },
  ]

  const handleAskAI = () => {
    window.dispatchEvent(new CustomEvent('trigger-flora', { detail: '帮我分析一下今天的紧急审批流程' }))
  }

  return (
    <div style={{ animation: 'page-in 0.4s ease both' }}>
      {/* 4指标行 */}
      <Row gutter={[12, 12]} style={{ marginBottom: 16 }}>
        {[
          { label: '待处理', val: '8', desc: '较昨日 +2', color: 'orange', tone: 'peach', icon: <HourglassOutlined /> },
          { label: '已通过', val: '24', desc: '较昨日 +6', color: 'green', tone: 'mint', icon: <CheckCircleOutlined /> },
          { label: '已驳回', val: '3', desc: '较昨日 -1', color: 'red', tone: 'peach', icon: <CloseCircleOutlined /> },
          { label: '最近提交', val: '12', desc: '较昨日 +3', color: 'blue', tone: 'sky', icon: <CalendarOutlined /> },
        ].map((item) => (
          <Col xs={12} lg={6} key={item.label}>
            <Card className={`glass-card metric-card-glow ${item.tone}`} bodyStyle={{ padding: '16px 20px' }}>
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start' }}>
                <div>
                  <div style={{ fontSize: '12px', opacity: 0.65, marginBottom: '6px' }}>{item.label}</div>
                  <div style={{ display: 'flex', alignItems: 'baseline', gap: '4px' }}>
                    <span style={{ fontSize: '24px', fontWeight: 700 }}>{item.val}</span>
                    <span style={{ fontSize: '11px', opacity: 0.7 }}>{item.desc}</span>
                  </div>
                </div>
                <div className={`icon-box-${item.tone}`} style={{ width: '32px', height: '32px', borderRadius: '50%', display: 'grid', placeItems: 'center', fontSize: '14px' }}>
                  {item.icon}
                </div>
              </div>
            </Card>
          </Col>
        ))}
      </Row>

      {/* 审批分类宫格 */}
      <div className="approval-category-grid">
        {[
          { label: '请假', count: '待处理 3', tone: 'sky', icon: <CalendarOutlined /> },
          { label: '报销', count: '待处理 2', tone: 'peach', icon: <DollarOutlined /> },
          { label: '加班', count: '待处理 1', tone: 'violet', icon: <FieldTimeOutlined /> },
          { label: '调岗', count: '待处理 1', tone: 'blue', icon: <UsergroupAddOutlined /> },
          { label: '转正', count: '待处理 1', tone: 'mint', icon: <CarryOutOutlined /> },
          { label: '薪资调整', count: '待处理 0', tone: 'yellow', icon: <ProfileOutlined /> },
        ].map((item) => (
          <div className="approval-category-btn" key={item.label}>
            <div className={`icon-wrapper icon-box-${item.tone}`}>{item.icon}</div>
            <span className="label">{item.label}</span>
            <span className="count">{item.count}</span>
          </div>
        ))}
      </div>

      {/* 左右分栏布局 */}
      <div className="scaffold-split-layout">
        {/* 左侧：列表与批量操作 */}
        <Card className="glass-card decor-card" title="审批列表" bodyStyle={{ padding: '16px 20px' }}>
            <CardCorner1 className="card-corner-decor" />
          <div style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
            {approvalItems.map((item) => (
              <div 
                key={item.key} 
                style={{ 
                  display: 'flex', 
                  alignItems: 'center', 
                  gap: 14, 
                  padding: '12px 16px', 
                  borderRadius: 12, 
                  background: 'rgba(255, 255, 255, 0.18)', 
                  border: '1px solid rgba(255, 255, 255, 0.3)' 
                }}
              >
                <Checkbox 
                  checked={selectedRowKeys.includes(item.key)}
                  onChange={(e) => {
                    if (e.target.checked) {
                      setSelectedRowKeys(prev => [...prev, item.key])
                    } else {
                      setSelectedRowKeys(prev => prev.filter(k => k !== item.key))
                    }
                  }}
                />
                <Avatar size={36} style={{ background: '#687BFF' }}>{item.avatar}</Avatar>
                <div style={{ flex: 1, fontSize: '12.5px' }}>
                  <div style={{ display: 'flex', justifyContent: 'space-between', marginBottom: 2 }}>
                    <strong>{item.name} · {item.title}</strong>
                    <span style={{ fontSize: '11px', opacity: 0.6 }}>提交时间: {item.time}</span>
                  </div>
                  <div style={{ opacity: 0.8, fontSize: '11.5px' }}>事由: {item.reason}</div>
                  <div style={{ display: 'flex', alignItems: 'center', gap: 8, marginTop: 4 }}>
                    <Tag color="blue" style={{ fontSize: '9px', padding: '0 4px' }}>时间: {item.date}</Tag>
                    {item.urgency === '紧急' && <Tag color="red" style={{ fontSize: '9px', padding: '0 4px' }}>紧急</Tag>}
                  </div>
                </div>
              </div>
            ))}
            
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginTop: 8, padding: '0 4px' }}>
              <span style={{ fontSize: '12px', opacity: 0.7 }}>已选择 {selectedRowKeys.length} 项</span>
              <Space>
                <Button size="small" style={{ borderRadius: 8 }}>批量驳回</Button>
                <Button type="primary" size="small" style={{ borderRadius: 8 }}>批量通过</Button>
              </Space>
            </div>
          </div>
        </Card>

        {/* 右侧：所选中的流程图 */}
        <Card className="glass-card" title="审批流程图" extra={<Tag color="processing">流转中</Tag>}>
          <div className="workflow-timeline">
            {[
              { title: '提交申请', desc: '周雨怡 · 5月20日 10:30', status: 'done', color: '#65D6BE' },
              { title: '直属上级审批', desc: '林夏 · 进行中', status: 'current', color: '#687BFF' },
              { title: '人事审核', desc: '未开始', status: 'pending', color: 'rgba(113, 132, 166, 0.25)' },
              { title: '最终审批', desc: '未开始', status: 'pending', color: 'rgba(113, 132, 166, 0.25)' },
            ].map((step, idx) => (
              <div className="workflow-step" key={idx}>
                <div className="workflow-step-line"></div>
                <div className="workflow-step-bullet" style={{ background: step.color, color: '#fff' }}>
                  {step.status === 'done' ? '✓' : idx + 1}
                </div>
                <div className="workflow-step-content">
                  <strong style={{ display: 'block', fontWeight: 600 }}>{step.title}</strong>
                  <span style={{ opacity: 0.65, fontSize: '11px' }}>{step.desc}</span>
                </div>
              </div>
            ))}
          </div>
        </Card>
      </div>

      {/* 底部审批趋势折线图 */}
      <Card className="glass-card" style={{ marginTop: 16 }} title="审批趋势 (近 15 天)" extra={<Button size="small" style={{ borderRadius: 8 }} onClick={handleAskAI}>AI 审批洞察</Button>}>
        <ApprovalTrendChart />
      </Card>
    </div>
  )
}

function ProfileScaffold() {
  const { themeMode } = useThemeStore()
  return (
    <div style={{ animation: 'page-in 0.4s ease both' }}>
      <Card className="glass-card profile-card decor-card" bodyStyle={{ padding: '24px 30px' }}>
            <CardCorner1 className="card-corner-decor" />
        <div style={{ display: 'flex', alignItems: 'center', gap: 24, flexWrap: 'wrap', width: '100%' }}>
          <Avatar size={86} style={{ border: '3px solid rgba(255, 255, 255, 0.6)', boxShadow: '0 8px 24px rgba(104, 123, 255, 0.15)' }}>林夏</Avatar>
          <div style={{ flex: 1 }}>
            <div style={{ display: 'flex', alignItems: 'center', gap: 12, marginBottom: 4 }}>
              <Typography.Title level={2} style={{ margin: 0, fontSize: '20px' }}>林夏</Typography.Title>
              <Tag color="blue" style={{ fontSize: '11px', margin: 0 }}>产品设计师</Tag>
              <div className="mood-pulse" style={{ display: 'inline-flex', alignItems: 'center', gap: 4, background: 'rgba(101, 214, 190, 0.12)', color: '#269d81', padding: '2px 8px', borderRadius: 99, fontSize: '10px' }}>
                <span style={{ display: 'inline-block', width: '6px', height: '6px', borderRadius: '50%', background: '#65D6BE' }} />
                <span>今日心情极佳</span>
              </div>
            </div>
            <Typography.Paragraph style={{ margin: 0, fontSize: '12.5px', opacity: 0.75 }}>产品设计中心 · 用户体验设计组</Typography.Paragraph>
            <div style={{ fontSize: '11px', opacity: 0.5, marginTop: 4 }}>加入 Flowora: 2022.03.21 · 杭州研发中心</div>
          </div>
          <div style={{ width: '180px', display: 'flex', flexDirection: 'column', gap: 6 }}>
            <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: '11px', opacity: 0.7 }}>
              <span>本月出勤率:</span>
              <strong>98.5%</strong>
            </div>
            <Progress percent={98.5} size="small" strokeColor="#65D6BE" showInfo={false} style={{ margin: 0 }} />
          </div>
          <Button style={{ borderRadius: 8 }}>编辑资料</Button>
        </div>
      </Card>

      <Row gutter={[12, 12]} style={{ marginTop: 16 }}>
        <Col xs={24} lg={14}>
          <Card title="我的成长里程碑" className="glass-card">
            <AntVG2LineChart themeMode={themeMode} />
          </Card>
        </Col>
        <Col xs={24} lg={10}>
          <Card title="专属关怀与任务" className="glass-card" style={{ height: '100%' }}>
            <TimelineList />
          </Card>
        </Col>
      </Row>
    </div>
  )
}

function TimelineList() {
  return (
    <div className="timeline-list">
      {['新人职前准备会', '团队周会同步', '季度 OKR 对齐'].map((item, index) => (
        <div key={item}>
          <i className={`timeline-icon timeline-${index}`} />
          <span>
            <strong>{item}</strong>
            <small>{index === 0 ? '今天 10:00' : index === 1 ? '明天 14:00' : '周五 09:30'}</small>
          </span>
        </div>
      ))}
    </div>
  )
}

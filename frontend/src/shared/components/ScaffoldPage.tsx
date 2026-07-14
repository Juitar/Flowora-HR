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
} from '@ant-design/icons'
import { Avatar, Button, Card, Col, Input, Progress, Row, Segmented, Space, Statistic, Table, Tag, Typography } from 'antd'
import type { PageDefinition } from '../../app/pageRegistry'
import { useThemeStore } from '../utils/themeStore'
import { Chart } from '@antv/g2'

import { FloraAgent } from './FloraAgent'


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
  const isForm = page.kind === 'form'
  const isDetail = page.kind === 'detail'
  const isReport = page.kind === 'reports'
  const isProfile = page.kind === 'profile'
  const isSystem = page.title === '系统设置'
  
  const heading = useMemo(() => page.title, [page.title])
  const [activeTab, setActiveTab] = useState(page.tabs ? page.tabs[0] : '')

  return (
    <div className="scaffold-page">
      {/* 系统设置定制 Hero 区 */}
      <section className="page-hero">
        <div className="hero-copy">
          <span className="page-eyebrow">{page.eyebrow}</span>
          <Typography.Title level={1}>{heading}</Typography.Title>
          <Typography.Paragraph>
            {isSystem ? '让规则清晰，也让管理更轻松。' : page.description}
          </Typography.Paragraph>
          {isSystem && (
            <Typography.Paragraph style={{ opacity: 0.7, fontSize: '12px', marginTop: '-10px', marginBottom: '18px' }}>
              集中管理参数、权限、安全策略与自动化任务。
            </Typography.Paragraph>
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
      ) : isForm ? (
        <FormScaffold page={page} />
      ) : isDetail ? (
        <DetailScaffold page={page} />
      ) : isReport ? (
        <ReportScaffold page={page} />
      ) : isProfile ? (
        <ProfileScaffold />
      ) : page.kind === 'overview' ? (
        <OverviewScaffold />
      ) : (
        <WorkspaceScaffold showMetrics={Boolean(page.tabs)} />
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
      <Row gutter={[12, 12]} className="prototype-grid">
        <Col xs={24} xl={10}>
          <Card title="组织与人员概览" extra={<Button type="link">查看详情</Button>} className="glass-card panel-tall">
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
        </Col>
        <Col xs={24} md={12} xl={7} >
          <Card title="即将到来" className="glass-card panel-tall">
            <TimelineList />
          </Card>
        </Col>
        <Col xs={24} md={12} xl={7}>
          <Card title="AI 洞察与建议" className="glass-card panel-tall ai-card">
            <div className="ai-badge-container" style={{ margin: '12px 0 16px', display: 'flex', justifyContent: 'center' }}>
              <FloraAgent state="happy" size={56} />
            </div>

            <Typography.Paragraph>本月组织状态平稳，有 3 项流程建议优先处理。</Typography.Paragraph>
            <Button type="link">
              查看建议 <ArrowRightOutlined />
            </Button>
          </Card>
        </Col>
        <Col xs={24} lg={14}>
          <Card title="成长趋势 (AntV G2 渲染)" className="glass-card chart-panel">
            <AntVG2LineChart themeMode={themeMode} />
          </Card>
        </Col>
        <Col xs={24} lg={10}>
          <Card title="快捷入口" className="glass-card">
            <div className="quick-grid">
              {['组织架构', '员工名录', '审批待办', '考勤月报'].map((item, index) => (
                <button key={item}>
                  <span>{index % 2 ? <CalendarOutlined /> : <ApartmentOutlined />}</span>
                  {item}
                </button>
              ))}
            </div>
          </Card>
        </Col>
      </Row>
    </>
  )
}

// 全新系统设置中心总览
function SystemSettingsScaffold({ setActiveTab }: { setActiveTab: (tab: string) => void }) {
  const { themeMode } = useThemeStore()

  // 8张配置卡片数据
  const configItems = [
    { name: '参数配置', desc: '全局功能开关及系统参数定制', status: '48 个活跃参数', icon: <SettingOutlined />, color: '#687BFF', tab: '参数' },
    { name: '业务字典', desc: '统一管理组织机构、职级等选项', status: '16 类业务字典', icon: <BookOutlined />, color: '#65D6BE', tab: '字典' },
    { name: '用户与角色', desc: '分配用户角色，隔离工作台数据', status: '5 个内置角色', icon: <UsergroupAddOutlined />, color: '#A98BFF', tab: '参数' },
    { name: '菜单与权限', desc: '配置各页面与按钮的底层授权', status: '所有模块已鉴权', icon: <KeyOutlined />, color: '#65B9FF', tab: '参数' },
    { name: '通知模板', desc: '定制系统邮件、审批及关怀通知样式', status: '8 套活动模板', icon: <MailOutlined />, color: '#FF9B86', tab: '参数' },
    { name: 'AI 辅助配置', desc: '调整智能助手 Flora 的模型与问候策略', status: '已接入 DeepSeek-V3', icon: <CustomerServiceOutlined />, color: '#F3C96B', tab: '参数' },
    { name: '文件与附件', desc: '设置附件大小上限与格式白名单', status: '已用 12.4 GB', icon: <FolderOpenOutlined />, color: '#65B9FF', tab: '参数' },
    { name: '安全策略', desc: '密码复杂度校验、登录超时与锁定', status: '高强度安全级别', icon: <SafetyCertificateOutlined />, color: '#FF9B86', tab: '参数' },
  ]

  // 触发 AI 优化提问
  const handleTriggerAI = () => {
    window.dispatchEvent(new CustomEvent('trigger-flora', { detail: '分析并优化系统角色和冗余业务字典' }))
  }

  return (
    <div style={{ animation: 'page-in 0.4s ease both' }}>
      {/* 2行错落宫格入口 */}
      <div className="config-grid-layout">
        {configItems.map((item) => (
          <Card 
            key={item.name}
            className="glass-card config-item-card"
            onClick={() => setActiveTab(item.tab)}
          >
            <div className="config-item-header">
              <div 
                className="config-item-icon-box"
                style={{ background: `rgba(${hexToRgb(item.color)}, 0.12)`, color: item.color }}
              >
                {item.icon}
              </div>
              <RightOutlined className="config-item-arrow" />
            </div>
            <h3>{item.name}</h3>
            <p className="config-item-desc">{item.desc}</p>
            <div className="config-item-footer">
              <span 
                className="config-item-badge"
                style={{ background: `rgba(${hexToRgb(item.color)}, 0.08)`, color: item.color }}
              >
                {item.status}
              </span>
            </div>
          </Card>
        ))}
      </div>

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
          <Card title="AI 配置优化建议" className="glass-card settings-ai-advice-card" style={{ height: '100%' }}>
            <div style={{ display: 'flex', flexDirection: 'column', height: '100%' }}>
              <div className="settings-ai-advice-avatar-container" style={{ margin: '8px 0 12px', display: 'flex', justifyContent: 'flex-start' }}>
                <FloraAgent state="reminder" size={56} />
              </div>

              <p style={{ fontSize: '12.5px', lineHeight: 1.6, margin: '14px 0 20px', opacity: 0.85 }}>
                “检测到 3 个长期未分配用户的冗余权限角色，以及 2 条可合并的业务字典配置项目。”
              </p>
              <Button 
                type="primary" 
                block 
                onClick={handleTriggerAI}
                style={{ marginTop: 'auto' }}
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

function WorkspaceScaffold({ showMetrics = false }: { showMetrics?: boolean }) {
  return (
    <>
      {showMetrics && <MetricRow />}
      <Card className="glass-card workspace-card" title="工作列表" extra={<Tag color="blue">开发预览</Tag>}>
        <div className="toolbar">
          <Space wrap>
            <Input prefix={<SearchOutlined />} placeholder="搜索名称、编号或关键字" />
            <Button icon={<FilterOutlined />}>筛选</Button>
          </Space>
          <Space wrap>
            <Button>导出</Button>
            <Button type="primary" icon={<PlusOutlined />}>
              新增
            </Button>
          </Space>
        </div>
        <Table
          pagination={{ total: 0, showSizeChanger: true, showQuickJumper: true }}
          dataSource={rows}
          columns={[
            { title: '名称 / 主题', dataIndex: 'name' },
            { title: '所属组织', dataIndex: 'owner' },
            {
              title: '状态',
              dataIndex: 'status',
              render: (value) => <Tag color={value === '待联调' ? 'processing' : 'default'}>{value}</Tag>,
            },
            { title: '更新时间', dataIndex: 'updated' },
            { title: '操作', render: () => <Button type="link">查看 <ArrowRightOutlined /></Button> },
          ]}
        />
      </Card>
      <Row gutter={[12, 12]} className="lower-grid">
        <Col xs={24} lg={15}>
          <Card title="流程动态" className="glass-card">
            <TimelineList />
          </Card>
        </Col>
        <Col xs={24} lg={9}>
          <Card title="待处理提醒" className="glass-card">
            <div className="notice-list">
              {['补卡待处理', '流程待审批', '资料待完善'].map((item, index) => (
                <div key={item}>
                  <span className={`notice-dot notice-${index}`} />
                  {item}
                  <b>{index * 5 + 3}</b>
                </div>
              ))}
            </div>
          </Card>
        </Col>
      </Row>
    </>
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
    <>
      <Card className="glass-card detail-summary">
        <div>
          <span className="page-eyebrow">CURRENT STATUS</span>
          <Typography.Title level={3}>等待服务端详情数据</Typography.Title>
          <Typography.Paragraph>{page.description}</Typography.Paragraph>
        </div>
        <Progress
          type="circle"
          percent={35}
          size={86}
          strokeColor={{ '0%': '#687BFF', '100%': '#65D6BE' }}
        />
      </Card>
      <WorkspaceScaffold />
    </>
  )
}

function ReportScaffold({ page }: { page: PageDefinition }) {
  const { themeMode } = useThemeStore()
  return (
    <>
      <MetricRow />
      <Card className="glass-card report-filter">
        <Space wrap>
          <span>统计周期</span>
          <Button>2026 年 07 月</Button>
          <Button icon={<FilterOutlined />}>筛选范围</Button>
          <Button type="primary" icon={<DownloadOutlined />}>
            {page.actions?.[0]}
          </Button>
        </Space>
      </Card>
      <Row gutter={[12, 12]}>
        <Col xs={24} lg={8}>
          <Card className="glass-card chart-placeholder" title="人力结构概览 (G2)">
            <div className="overview-split">
              <div className="ring-chart" style={{ width: 90, height: 90 }}>
                <AntVG2Ring percent={76} color="#687BFF" />
              </div>
              <div className="legend-list">
                <span>
                  <i className="dot blue" />管理 <b>24%</b>
                </span>
                <span>
                  <i className="dot green" />研发 <b>76%</b>
                </span>
              </div>
            </div>
          </Card>
        </Col>
        <Col xs={24} lg={8}>
          <Card className="glass-card chart-placeholder" title="部门人数对比 (AntV G2)">
            <AntVG2BarChart themeMode={themeMode} />
          </Card>
        </Col>
        <Col xs={24} lg={8}>
          <Card className="glass-card chart-placeholder" title="人员变化趋势 (AntV G2)">
            <AntVG2LineChart themeMode={themeMode} />
          </Card>
        </Col>
      </Row>
      <WorkspaceScaffold />
    </>
  )
}

function ProfileScaffold() {
  const { themeMode } = useThemeStore()
  return (
    <>
      <Card className="glass-card profile-card">
        <Avatar size={92}>林夏</Avatar>
        <div>
          <Typography.Title level={2}>
            林夏 <Tag color="blue">产品设计师</Tag>
          </Typography.Title>
          <Typography.Paragraph>产品设计中心 · 用户体验组</Typography.Paragraph>
          <span>加入 Flowora 2022.03.21 · 杭州</span>
        </div>
        <Button>编辑资料</Button>
      </Card>
      <MetricRow />
      <Row gutter={[12, 12]}>
        <Col xs={24} lg={14}>
          <Card title="我的成长旅程 (G2)" className="glass-card chart-panel">
            <AntVG2LineChart themeMode={themeMode} />
          </Card>
        </Col>
        <Col xs={24} lg={10}>
          <Card title="我的关怀提醒" className="glass-card">
            <TimelineList />
          </Card>
        </Col>
      </Row>
    </>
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

import {
  ArrowRightOutlined,
  BulbOutlined,
  CalendarOutlined,
  CheckCircleOutlined,
  HeartFilled,
  RightOutlined,
} from '@ant-design/icons'
import { Avatar, Button, Card, Typography } from 'antd'
import HeroArtwork from '../../../assets/illustrations/heroes/hero_main.svg?react'
import LeafBlue from '../../../assets/illustrations/elements/leaf-variants/leaf-blue.svg?react'
import LeafPurple from '../../../assets/illustrations/elements/leaf-variants/leaf-purple.svg?react'

const upcomingItems = [
  { time: '10:00', title: '待办与日程', detail: '日程服务接入后展示', tone: 'sky' },
  { time: '14:00', title: '团队协作', detail: '待同步团队日程', tone: 'mint' },
  { time: '09:30', title: '成长提醒', detail: '等待个人成长数据', tone: 'peach' },
]

const recommendations = [
  { title: '高效沟通工作坊', detail: '推荐内容等待同步', tone: 'yellow' },
  { title: '产品思维入门', detail: '推荐内容等待同步', tone: 'violet' },
  { title: '时间管理摘要', detail: '推荐内容等待同步', tone: 'mint' },
]

export default function DashboardPage() {
  const handleAskFlora = () => {
    window.dispatchEvent(new CustomEvent('trigger-flora', { detail: '帮我梳理今天的计划' }))
  }

  return (
    <main className="dashboard-page" aria-label="今日人事工作台">
      <section className="dashboard-hero glass-card">
        <div className="dashboard-hero-copy">
          <span className="dashboard-kicker"><BulbOutlined /> FLOWORA TODAY</span>
          <Typography.Title level={1}>早安，林夏 <span className="hero-status" aria-label="今日状态良好" /></Typography.Title>
          <Typography.Paragraph>今天的节奏，刚刚好。</Typography.Paragraph>
          <p className="dashboard-ai-copy">AI 洞察：你的个人工作摘要将在服务接入后展示。</p>
          <Button type="primary" className="dashboard-hero-action" onClick={handleAskFlora}>
            与 AI 聊聊今天的计划 <ArrowRightOutlined />
          </Button>
        </div>
        <div className="dashboard-hero-art" aria-hidden="true">
          <i className="hero-glass-orb orb-mint" />
          <i className="hero-glass-orb orb-violet" />
          <i className="hero-glass-orb orb-sky" />
          <HeroArtwork className="hero-artwork" />
          <LeafBlue className="hero-leaf leaf-blue" />
          <LeafPurple className="hero-leaf leaf-purple" />
        </div>
      </section>

      <section className="dashboard-grid" aria-label="今日摘要">
        <Card className="glass-card dashboard-card mood-card" bordered={false}>
          <DashboardCardLabel title="团队心情" subtitle="整体氛围" />
          <div className="mood-state">
            <div className="mood-aura"><span>●‿●</span></div>
            <div>
              <strong>等待同步</strong>
              <span>团队心情服务未接入</span>
            </div>
          </div>
          <div className="avatar-line" aria-label="团队成员占位">
            {['林', '周', '陈', '苏'].map((initial, index) => <Avatar size={25} key={initial} className={`team-avatar team-avatar-${index}`}>{initial}</Avatar>)}
            <span>+12</span>
          </div>
        </Card>

        <Card className="glass-card dashboard-card agenda-card" bordered={false}>
          <DashboardCardLabel title="即将到来" subtitle="TODAY'S RHYTHM" />
          <div className="agenda-list">
            {upcomingItems.map((item) => (
              <div className="agenda-item" key={item.title}>
                <span className={`agenda-icon ${item.tone}`}><CalendarOutlined /></span>
                <div><strong>{item.time} · {item.title}</strong><small>{item.detail}</small></div>
              </div>
            ))}
          </div>
          <button className="text-link" type="button">查看完整日历 <RightOutlined /></button>
        </Card>

        <Card className="glass-card dashboard-card spotlight-card" bordered={false}>
          <DashboardCardLabel title="本周之星" subtitle="PEOPLE SPOTLIGHT" />
          <div className="spotlight-person"><Avatar size={62}>周</Avatar><strong>等待同步</strong><span>员工信息接入后展示</span></div>
          <p>每一份认真与善意，都值得被温柔地看见。</p>
          <HeartFilled className="spotlight-heart" />
        </Card>

        <Card className="glass-card dashboard-card growth-card" bordered={false}>
          <DashboardCardLabel title="成长趋势" subtitle="学习时长（小时）" />
          <div className="growth-summary"><strong>—</strong><span>等待个人成长数据</span></div>
          <div className="growth-chart" aria-label="成长趋势占位图">
            <i /><i /><i /><i /><i />
            <svg viewBox="0 0 260 86" preserveAspectRatio="none" aria-hidden="true"><path d="M0 73 C24 68 35 39 56 43 S88 75 110 53 S139 23 162 42 S193 65 217 30 S244 25 260 10" /></svg>
          </div>
          <div className="growth-axis"><span>本周</span><span>下周</span><span>待同步</span></div>
        </Card>

        <Card className="glass-card dashboard-card recommendation-card" bordered={false}>
          <DashboardCardLabel title="为你推荐" subtitle="GROW AT YOUR OWN PACE" />
          <div className="recommendation-list">
            {recommendations.map((item) => (
              <button type="button" key={item.title}>
                <span className={`recommendation-icon ${item.tone}`}><CheckCircleOutlined /></span>
                <span><strong>{item.title}</strong><small>{item.detail}</small></span><RightOutlined />
              </button>
            ))}
          </div>
        </Card>

        <Card className="glass-card dashboard-card quote-card" bordered={false}>
          <DashboardCardLabel title="每日灵感" subtitle="A QUIET MOMENT" />
          <blockquote>“把每个微小的进步，连缀成更大的可能。”</blockquote>
          <span className="quote-author">— Flowora</span>
          <div className="quote-vessels" aria-hidden="true"><i /><i /></div>
        </Card>
      </section>

      <section className="company-ribbon glass-card" aria-label="公司动态">
        <div><span className="ribbon-label">公司动态</span><i /> <span>公告内容将在通知服务接入后展示</span></div>
        <button type="button">查看详情 <ArrowRightOutlined /></button>
      </section>
    </main>
  )
}

function DashboardCardLabel({ title, subtitle }: { title: string; subtitle: string }) {
  return <div className="dashboard-card-label"><h2>{title}</h2><span>{subtitle}</span></div>
}

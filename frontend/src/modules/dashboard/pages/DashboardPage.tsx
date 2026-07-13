import { Card, Col, Row, Statistic, Typography } from 'antd'

export default function DashboardPage() {
  return (
    <>
      <Typography.Title level={2}>工作台</Typography.Title>
      <Typography.Paragraph type="secondary">项目骨架已就绪，业务指标将在报表模块接入后展示。</Typography.Paragraph>
      <Row gutter={16}>
        {['员工总数', '待审批', '今日异常'].map((title) => (
          <Col xs={24} md={8} key={title}><Card><Statistic title={title} value="—" /></Card></Col>
        ))}
      </Row>
    </>
  )
}

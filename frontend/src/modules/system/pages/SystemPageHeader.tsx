import { Typography } from 'antd'

export function SystemPageHeader({ title, description }: { title: string; description: string }) {
  return <section className="system-hero glass-card"><div><span>SYSTEM MANAGEMENT</span><Typography.Title level={1}>{title}</Typography.Title><Typography.Text type="secondary">{description}</Typography.Text></div></section>
}

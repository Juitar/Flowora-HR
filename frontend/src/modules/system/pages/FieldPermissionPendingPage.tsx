import { Alert, Card, Empty } from 'antd'
import { SystemHeader } from './UserManagementPage'
import emptyNoConfig from '../../../assets/illustrations/empties/empty-no-config.svg?url'

export default function FieldPermissionPendingPage() {
  return <main className="system-page">
    <SystemHeader title="字段权限" description="字段策略将在后端读写契约确认后开放配置。" />
    <Card className="workspace-card system-pending-card">
      <Empty image={<img src={emptyNoConfig} alt="" />} description="字段权限能力待接入" />
      <Alert type="info" showIcon message="当前不展示字段矩阵或保存操作" description="后端尚未提供字段权限的查询与保存接口。为避免产生无法落库的配置，本页保持受控等待状态。" />
    </Card>
  </main>
}

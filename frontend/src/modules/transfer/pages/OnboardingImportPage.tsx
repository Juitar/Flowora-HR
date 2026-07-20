import { InboxOutlined } from '@ant-design/icons'
import { Alert, Button, Card, Descriptions, Upload, message } from 'antd'
import type { UploadProps } from 'antd'
import { useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { transferApi } from '../api'
import { TransferShell } from '../TransferShell'
import type { OnboardingImportTask } from '../types'

export default function OnboardingImportPage() {
  const navigate = useNavigate()
  const [task, setTask] = useState<OnboardingImportTask>()
  const [uploading, setUploading] = useState(false)
  const upload: UploadProps = {
    accept: '.xlsx', maxCount: 1, showUploadList: false,
    beforeUpload: async (file) => {
      setUploading(true)
      try { setTask(await transferApi.importOnboarding(file)); message.success('批量入职草稿已处理') }
      catch (error) { message.error(error instanceof Error ? error.message : '导入失败') }
      finally { setUploading(false) }
      return false
    },
  }
  return <TransferShell title="批量导入入职草稿" description="仅字段完整且校验通过的行会创建入职草稿；其他行不会创建，可下载结果文件查看原因。">
    <Card className="transfer-form-card"><Alert type="info" showIcon message="Excel 列" description="name、gender、phone、email、idCard、hireDate、departmentId、positionId、jobLevel、hireType、contractType、probationRatio、salaryAccountId、baseSalary" />
      <Upload.Dragger {...upload} disabled={uploading} style={{ marginTop: 16 }}><p className="ant-upload-drag-icon"><InboxOutlined /></p><p>上传 .xlsx 模板</p><p>每行会创建独立的入职草稿</p></Upload.Dragger>
      {task && <Descriptions style={{ marginTop: 20 }} bordered size="small" column={1} items={[{ key: 'task', label: '任务', children: task.taskId }, { key: 'status', label: '状态', children: task.status }, { key: 'total', label: '总行数', children: task.total }, { key: 'success', label: '已创建草稿', children: task.successCount }, { key: 'failure', label: '未创建', children: task.failureCount }, { key: 'message', label: '说明', children: task.message ?? '--' }]} />}
      <Button style={{ marginTop: 16 }} onClick={() => navigate('/hr/flows/onboarding/new')}>返回单人入职</Button>
    </Card>
  </TransferShell>
}

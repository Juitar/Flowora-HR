import { InboxOutlined } from '@ant-design/icons'
import { Alert, Button, Card, Descriptions, Upload, message } from 'antd'
import type { UploadProps } from 'antd'
import { useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { transferApi } from '../api'
import { fileApi } from '../../../shared/files/api'
import { TransferShell } from '../TransferShell'
import type { OnboardingImportTask } from '../types'
import { taskStatusLabel } from '../transferDisplay'

export default function OnboardingImportPage() {
  const navigate = useNavigate()
  const [task, setTask] = useState<OnboardingImportTask>()
  const [uploading, setUploading] = useState(false)
  const allFailed = !!task && task.total > 0 && task.successCount === 0 && task.failureCount > 0
  const hasFailures = !!task && task.failureCount > 0
  const failureDetails = task?.message?.split(/\r?\n/).map((item) => item.trim()).filter(Boolean) ?? []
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
  return <TransferShell title="批量导入入职草稿" description="仅字段完整且校验通过的行会创建入职草稿；未创建的行会在页面直接展示失败原因。">
    <Card className="transfer-form-card"><Alert type="info" showIcon message="Excel 中文表头" description="姓名、性别、手机号、邮箱、身份证号、预计入职日期、部门ID、职位ID、职级、录用类型、合同类型、合同到期日期、试用期工资比例、薪资账套ID、基本工资。固定期限合同必须填写合同到期日期；旧版英文表头仍然兼容。" />
      <Upload.Dragger {...upload} disabled={uploading} style={{ marginTop: 16 }}><p className="ant-upload-drag-icon"><InboxOutlined /></p><p>上传 .xlsx 模板</p><p>每行会创建独立的入职草稿</p></Upload.Dragger>
      {task && <><Descriptions style={{ marginTop: 20 }} bordered size="small" column={1} items={[{ key: 'task', label: '任务', children: task.taskId }, { key: 'status', label: '状态', children: allFailed ? '失败' : taskStatusLabel(task.status) }, { key: 'total', label: '总行数', children: task.total }, { key: 'success', label: '已创建草稿', children: task.successCount }, { key: 'failure', label: '未创建', children: task.failureCount }, { key: 'message', label: '说明', children: hasFailures ? '失败原因已在下方按行展开；请下载完整结果核对。' : task.message ?? '--' }]} />{hasFailures && <Alert style={{ marginTop: 16 }} type={allFailed ? 'error' : 'warning'} showIcon message={allFailed ? '未创建任何入职草稿' : '部分数据行未创建'} description={failureDetails.length > 0 ? <ul style={{ margin: '8px 0 0', paddingLeft: 20 }}>{failureDetails.map((detail, index) => <li key={`${index}-${detail}`}>{detail}</li>)}</ul> : '系统未返回逐行原因，请下载完整结果文件。'} />}{task.attachmentId && <Button style={{ marginTop: 12 }} onClick={async () => window.open(await fileApi.downloadUrl(task.attachmentId!), '_blank', 'noopener,noreferrer')}>下载完整导入结果</Button>}</>}
      <Button style={{ marginTop: 16 }} onClick={() => navigate('/hr/flows/onboarding/new')}>返回单人入职</Button>
    </Card>
  </TransferShell>
}

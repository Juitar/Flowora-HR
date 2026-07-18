import { DeleteOutlined, DownloadOutlined, EyeOutlined, PaperClipOutlined, UploadOutlined } from '@ant-design/icons'
import { Button, List, Upload, message } from 'antd'
import type { UploadProps } from 'antd'
import { useState } from 'react'
import { fileApi } from './fileApi'
import type { AttachmentMeta, FileScope } from './types'

export function AttachmentField({ scope, value = [], onChange, disabled, maxCount, allowRemove = false }: { scope: FileScope; value?: AttachmentMeta[]; onChange?: (value: AttachmentMeta[]) => void; disabled?: boolean; maxCount?: number; allowRemove?: boolean }) {
  const [uploading, setUploading] = useState(false)
  const [removingId, setRemovingId] = useState<string | null>(null)
  const upload: UploadProps['customRequest'] = async ({ file, onSuccess, onError }) => {
    if (!(file instanceof File)) return
    setUploading(true)
    try {
      const attachment = await fileApi.upload(file, scope)
      onChange?.(maxCount ? [...value.slice(0, Math.max(0, maxCount - 1)), attachment] : [...value, attachment])
      onSuccess?.(attachment)
    } catch (error) {
      message.error(error instanceof Error ? error.message : '附件上传失败')
      onError?.(error as Error)
    } finally {
      setUploading(false)
    }
  }
  const remove = async (id: string) => {
    setRemovingId(id)
    try {
      await fileApi.remove(id)
      onChange?.(value.filter((item) => item.id !== id))
      message.success('附件已移除')
    } catch (error) {
      message.error(error instanceof Error ? error.message : '附件移除失败')
    } finally { setRemovingId(null) }
  }
  const open = async (id: string, mode: 'preview' | 'download') => {
    try {
      const url = mode === 'preview' ? await fileApi.previewUrl(id) : await fileApi.downloadUrl(id)
      window.open(url, '_blank', 'noopener,noreferrer')
    } catch (error) {
      message.error(error instanceof Error ? error.message : '无法获取文件授权地址')
    }
  }
  return <div className="attachment-field">
    <Upload customRequest={upload} showUploadList={false} disabled={disabled || uploading || (maxCount !== undefined && value.length >= maxCount)} multiple={!maxCount || maxCount > 1}>
      <Button icon={<UploadOutlined />} loading={uploading} disabled={disabled || (maxCount !== undefined && value.length >= maxCount)}>上传附件</Button>
    </Upload>
    <List size="small" dataSource={value} locale={{ emptyText: '暂无附件' }} renderItem={(item) => <List.Item actions={[
      <Button key="preview" type="link" size="small" icon={<EyeOutlined />} onClick={() => open(item.id, 'preview')}>预览</Button>,
      <Button key="download" type="link" size="small" icon={<DownloadOutlined />} onClick={() => open(item.id, 'download')}>下载</Button>,
      ...(allowRemove ? [<Button key="remove" type="link" danger size="small" icon={<DeleteOutlined />} loading={removingId === item.id} onClick={() => void remove(item.id)}>移除</Button>] : []),
    ]}><PaperClipOutlined /> <span>{item.originalName}</span></List.Item>} />
  </div>
}

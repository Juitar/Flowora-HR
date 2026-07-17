import { DeleteOutlined, DownloadOutlined, EyeOutlined, ReloadOutlined } from '@ant-design/icons'
import { Alert, Button, Empty, List, Popconfirm, Space, Spin, Tag, Typography, message } from 'antd'
import { useCallback, useEffect, useState } from 'react'
import { fileApi } from './api'
import { formatFileSize } from './FileUploadField'
import type { AttachmentMeta, FileScope } from './types'
import emptyNoData from '../../assets/illustrations/empties/empty-no-data.svg?url'

type AttachmentListProps = {
  scope: Required<Pick<FileScope, 'businessType' | 'businessId'>>
  allowPreview?: boolean
  allowDownload?: boolean
  allowDelete?: boolean
}

export function AttachmentList({ scope, allowPreview = true, allowDownload = true, allowDelete = false }: AttachmentListProps) {
  const [attachments, setAttachments] = useState<AttachmentMeta[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [pendingId, setPendingId] = useState<string | null>(null)

  const reload = useCallback(async () => {
    setLoading(true)
    setError(null)
    try {
      setAttachments(await fileApi.list(scope))
    } catch (error) {
      setError(error instanceof Error ? error.message : '附件加载失败')
    } finally {
      setLoading(false)
    }
  }, [scope])

  useEffect(() => { void reload() }, [reload])

  const openAuthorizedUrl = async (id: string, action: 'preview' | 'download') => {
    setPendingId(id)
    try {
      const url = action === 'preview' ? await fileApi.previewUrl(id) : await fileApi.downloadUrl(id)
      window.open(url, action === 'preview' ? '_blank' : '_self', 'noopener,noreferrer')
    } catch (error) {
      message.error(error instanceof Error ? error.message : '文件访问失败')
    } finally {
      setPendingId(null)
    }
  }

  const remove = async (id: string) => {
    setPendingId(id)
    try {
      await fileApi.remove(id)
      setAttachments((current) => current.filter((attachment) => attachment.id !== id))
      message.success('附件已删除')
    } catch (error) {
      message.error(error instanceof Error ? error.message : '附件删除失败')
    } finally {
      setPendingId(null)
    }
  }

  if (loading) return <div className="attachment-list-loading"><Spin /></div>
  if (error) return <Alert type="error" showIcon message="附件加载失败" description={error} action={<Button size="small" icon={<ReloadOutlined />} onClick={() => void reload()}>重试</Button>} />
  if (!attachments.length) return <Empty image={<img src={emptyNoData} alt="" />} description="暂无附件" />

  return <List
    size="small"
    dataSource={attachments}
    renderItem={(attachment) => <List.Item actions={[
      ...(allowPreview ? [<Button key="preview" type="text" icon={<EyeOutlined />} aria-label={`预览 ${attachment.originalName}`} loading={pendingId === attachment.id} onClick={() => void openAuthorizedUrl(attachment.id, 'preview')} />] : []),
      ...(allowDownload ? [<Button key="download" type="text" icon={<DownloadOutlined />} aria-label={`下载 ${attachment.originalName}`} loading={pendingId === attachment.id} onClick={() => void openAuthorizedUrl(attachment.id, 'download')} />] : []),
      ...(allowDelete ? [<Popconfirm key="delete" title="删除附件" description="删除后无法继续从当前业务记录访问此附件。" onConfirm={() => remove(attachment.id)}><Button danger type="text" icon={<DeleteOutlined />} aria-label={`删除 ${attachment.originalName}`} loading={pendingId === attachment.id} /></Popconfirm>] : []),
    ]}>
      <List.Item.Meta
        title={<Space><Typography.Text ellipsis>{attachment.originalName}</Typography.Text><Tag>{attachment.fileStatus}</Tag></Space>}
        description={`${attachment.fileExt || attachment.contentType} · ${formatFileSize(attachment.fileSize)}`}
      />
    </List.Item>}
  />
}

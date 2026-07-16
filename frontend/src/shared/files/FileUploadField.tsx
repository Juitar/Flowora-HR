import { UploadOutlined } from '@ant-design/icons'
import { Button, Upload, message } from 'antd'
import type { UploadFile, UploadProps } from 'antd'
import type { UploadRequestOption } from 'rc-upload/lib/interface'
import { useMemo, useState } from 'react'
import { fileApi } from './api'
import type { AttachmentMeta, FileScope } from './types'

type FileUploadFieldProps = {
  scope: FileScope
  accept?: string
  maxCount?: number
  maxSizeBytes?: number
  disabled?: boolean
  onUploaded?: (attachment: AttachmentMeta) => void
}

export function FileUploadField({ scope, accept, maxCount, maxSizeBytes, disabled, onUploaded }: FileUploadFieldProps) {
  const [fileList, setFileList] = useState<UploadFile[]>([])
  const acceptText = useMemo(() => accept?.split(',').map((item) => item.trim()).filter(Boolean), [accept])

  const beforeUpload: UploadProps['beforeUpload'] = (file) => {
    if (maxSizeBytes && file.size > maxSizeBytes) {
      message.error(`文件不能超过 ${formatFileSize(maxSizeBytes)}`)
      return Upload.LIST_IGNORE
    }
    if (acceptText?.length && !matchesAccept(file, acceptText)) {
      message.error('文件类型不符合当前业务要求')
      return Upload.LIST_IGNORE
    }
    return true
  }

  const customRequest = async (options: UploadRequestOption) => {
    try {
      const attachment = await fileApi.upload(options.file as File, scope)
      options.onSuccess?.(attachment, new XMLHttpRequest())
      onUploaded?.(attachment)
    } catch (error) {
      options.onError?.(error instanceof Error ? error : new Error('文件上传失败'))
    }
  }

  return <Upload
    accept={accept}
    beforeUpload={beforeUpload}
    customRequest={customRequest}
    disabled={disabled}
    fileList={fileList}
    maxCount={maxCount}
    onChange={({ fileList: next }) => setFileList(next)}
    onRemove={() => true}
  >
    <Button icon={<UploadOutlined />} disabled={disabled}>上传附件</Button>
  </Upload>
}

function matchesAccept(file: File, accepts: string[]): boolean {
  const lowerName = file.name.toLowerCase()
  return accepts.some((rule) => {
    const lowerRule = rule.toLowerCase()
    if (lowerRule.startsWith('.')) return lowerName.endsWith(lowerRule)
    if (lowerRule.endsWith('/*')) return file.type.startsWith(lowerRule.slice(0, -1))
    return file.type === lowerRule
  })
}

export function formatFileSize(size: number): string {
  if (size < 1024) return `${size} B`
  if (size < 1024 * 1024) return `${(size / 1024).toFixed(1)} KB`
  return `${(size / 1024 / 1024).toFixed(1)} MB`
}

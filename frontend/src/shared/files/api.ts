import { httpClient } from '../http/client'
import type { Result } from '../types/api'
import type { AttachmentMeta, FileScope } from './types'

function requestId(): string {
  return crypto.randomUUID()
}

export const fileApi = {
  async upload(file: File, scope: FileScope): Promise<AttachmentMeta> {
    const form = new FormData()
    form.append('file', file)
    if (scope.businessType) form.append('businessType', scope.businessType)
    if (scope.businessId !== undefined) form.append('businessId', String(scope.businessId))
    if (scope.visibility) form.append('visibility', scope.visibility)
    const response = await httpClient.post<Result<AttachmentMeta>>('/files/upload', form, {
      headers: { 'X-Request-Id': requestId() },
    })
    return response.data.data
  },
  async get(id: string): Promise<AttachmentMeta> {
    const response = await httpClient.get<Result<AttachmentMeta>>(`/files/${id}`)
    return response.data.data
  },
  async list(scope: Required<Pick<FileScope, 'businessType' | 'businessId'>>): Promise<AttachmentMeta[]> {
    const response = await httpClient.get<Result<AttachmentMeta[]>>('/files', { params: scope })
    return response.data.data
  },
  async bind(id: string, scope: Required<Pick<FileScope, 'businessType' | 'businessId'>>): Promise<AttachmentMeta> {
    const response = await httpClient.post<Result<AttachmentMeta>>(`/files/${id}/bind`, undefined, { params: scope })
    return response.data.data
  },
  async previewUrl(id: string): Promise<string> {
    const response = await httpClient.get<Result<string>>(`/files/${id}/preview-url`)
    return response.data.data
  },
  async downloadUrl(id: string): Promise<string> {
    const response = await httpClient.get<Result<string>>(`/files/${id}/download-url`)
    return response.data.data
  },
  async remove(id: string): Promise<void> {
    await httpClient.delete<Result<null>>(`/files/${id}`)
  },
}

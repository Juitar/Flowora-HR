import { httpClient } from '../http/client'
import type { Result } from '../types/api'
import type { AttachmentMeta, FileScope } from './types'

function unwrap<T>(request: Promise<{ data: Result<T> }>) {
  return request.then((response) => response.data.data)
}

export const fileApi = {
  upload(file: File, scope: FileScope) {
    const body = new FormData()
    body.append('file', file)
    if (scope.businessType) body.append('businessType', scope.businessType)
    if (scope.businessId) body.append('businessId', String(scope.businessId))
    body.append('visibility', scope.visibility ?? 'PRIVATE')
    return unwrap(httpClient.post<Result<AttachmentMeta>>('/files/upload', body, { headers: { 'X-Request-Id': crypto.randomUUID() } }))
  },
  list(scope: Required<Pick<FileScope, 'businessType' | 'businessId'>>) {
    return unwrap(httpClient.get<Result<AttachmentMeta[]>>('/files', { params: scope }))
  },
  bind(id: string, scope: Required<Pick<FileScope, 'businessType' | 'businessId'>>) {
    return unwrap(httpClient.post<Result<AttachmentMeta>>(`/files/${id}/bind`, undefined, { params: scope }))
  },
  previewUrl(id: string) {
    return unwrap(httpClient.get<Result<string>>(`/files/${id}/preview-url`))
  },
  downloadUrl(id: string) {
    return unwrap(httpClient.get<Result<string>>(`/files/${id}/download-url`))
  },
  remove(id: string) {
    return unwrap(httpClient.delete<Result<null>>(`/files/${id}`))
  },
}

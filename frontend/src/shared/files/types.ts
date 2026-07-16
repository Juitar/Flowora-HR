export interface AttachmentMeta {
  id: string
  requestId: string
  originalName: string
  fileExt: string
  contentType: string
  fileSize: number
  businessType?: string | null
  businessId?: string | null
  visibility: string
  fileStatus: string
}

export interface FileScope {
  businessType: string
  businessId?: string
  visibility?: 'PRIVATE' | 'PROCESS' | 'DEPARTMENT'
}

export type AttachmentStatus = 'AVAILABLE' | 'FAILED' | 'DELETED' | 'PURGED' | string
export type AttachmentVisibility = 'PRIVATE' | 'PROCESS' | 'DEPARTMENT' | string

export type AttachmentMeta = {
  id: string
  requestId: string
  originalName: string
  fileExt: string
  contentType: string
  fileSize: number
  businessType?: string | null
  businessId?: string | number | null
  visibility: AttachmentVisibility
  fileStatus: AttachmentStatus
}

export type FileScope = {
  businessType?: string
  businessId?: string | number
  visibility?: AttachmentVisibility
}

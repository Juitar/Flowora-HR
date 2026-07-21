export interface DownloadWindow {
  location: { href: string }
  opener: unknown
  close: () => void
}

export async function downloadReportFile(
  fileId: string,
  resolveDownloadUrl: (fileId: string) => Promise<string>,
  openWindow: () => DownloadWindow | null = () => window.open('', '_blank'),
) {
  const target = openWindow()
  if (!target) throw new Error('浏览器拦截了下载窗口，请允许弹窗后重试')

  try {
    const downloadUrl = await resolveDownloadUrl(fileId)
    target.opener = null
    target.location.href = downloadUrl
  } catch (error) {
    target.close()
    throw error
  }
}

import { describe, expect, it, vi } from 'vitest'
import { downloadReportFile, type DownloadWindow } from './reportFileDownload'

function target(): DownloadWindow {
  return { location: { href: '' }, opener: {}, close: vi.fn() }
}

describe('report file download', () => {
  it('opens a window before waiting for the controlled download URL', async () => {
    let resolveUrl: (value: string) => void = () => undefined
    const windowTarget = target()
    const openWindow = vi.fn(() => windowTarget)
    const pending = downloadReportFile('file-1', () => new Promise((resolve) => { resolveUrl = resolve }), openWindow)

    expect(openWindow).toHaveBeenCalledOnce()
    resolveUrl('https://download.example/report.xlsx')
    await pending

    expect(windowTarget.opener).toBeNull()
    expect(windowTarget.location.href).toBe('https://download.example/report.xlsx')
  })

  it('reports a blocked download window and closes it when URL resolution fails', async () => {
    await expect(downloadReportFile('file-1', vi.fn(), () => null))
      .rejects.toThrow('浏览器拦截了下载窗口')

    const windowTarget = target()
    await expect(downloadReportFile('file-1', async () => { throw new Error('已过期') }, () => windowTarget))
      .rejects.toThrow('已过期')
    expect(windowTarget.close).toHaveBeenCalledOnce()
  })
})

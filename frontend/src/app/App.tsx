import { ConfigProvider, theme } from 'antd'
import zhCN from 'antd/locale/zh_CN'
import { BrowserRouter } from 'react-router-dom'
import { AppRouter } from './router'
import { AppErrorBoundary } from '../shared/components/AppErrorBoundary'
import { renderFloworaEmpty } from '../shared/components/FloworaEmptyState'
import { useThemeStore } from '../shared/utils/themeStore'

export function App() {
  const { themeMode } = useThemeStore()

  return (
    <ConfigProvider
      locale={zhCN}
      renderEmpty={renderFloworaEmpty}
      theme={{
        algorithm: themeMode === 'light' ? theme.defaultAlgorithm : theme.darkAlgorithm,
        token: {
          colorBgBase: themeMode === 'light' ? '#f6f7fc' : '#081421',
          colorTextBase: themeMode === 'light' ? '#172238' : '#f4f7fb',
        },
      }}
    >
      <div className={`flowora-app-container flowora-${themeMode} flowora-root-shell`}>
        <AppErrorBoundary scope="app">
          <BrowserRouter>
            <AppRouter />
          </BrowserRouter>
        </AppErrorBoundary>
      </div>
    </ConfigProvider>
  )
}

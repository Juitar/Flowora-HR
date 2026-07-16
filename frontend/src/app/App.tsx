import { ConfigProvider } from 'antd'
import zhCN from 'antd/locale/zh_CN'
import { BrowserRouter } from 'react-router-dom'
import { AppRouter } from './router'
import { AppErrorBoundary } from '../shared/components/AppErrorBoundary'
import { renderFloworaEmpty } from '../shared/components/FloworaEmptyState'

export function App() {
  return (
    <ConfigProvider locale={zhCN} renderEmpty={renderFloworaEmpty}>
      <AppErrorBoundary scope="app">
        <BrowserRouter>
          <AppRouter />
        </BrowserRouter>
      </AppErrorBoundary>
    </ConfigProvider>
  )
}

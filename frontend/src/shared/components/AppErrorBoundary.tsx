import { HomeOutlined, ReloadOutlined } from '@ant-design/icons'
import { Button, Result } from 'antd'
import { Component, type ErrorInfo, type ReactNode } from 'react'
import error500 from '../../assets/illustrations/erros/500.svg?url'

type Props = {
  children: ReactNode
  scope: 'app' | 'page'
}

type State = { hasError: boolean; error?: Error }

export class AppErrorBoundary extends Component<Props, State> {
  state: State = { hasError: false }

  static getDerivedStateFromError(error: Error): State {
    return { hasError: true, error }
  }

  componentDidCatch(_error: Error, _info: ErrorInfo): void {
    // Rendering failures stay in the browser; do not put page data into client logs.
  }

  private retry = () => {
    this.setState({ hasError: false })
  }

  render(): ReactNode {
    if (!this.state.hasError) return this.props.children

    return <section className={`error-boundary error-boundary-${this.props.scope}`}>
      <Result
        status="info"
        icon={<img className="status-illustration" src={error500} alt="500 服务器错误" />}
        title="页面暂时无法显示"
        subTitle={<>页面渲染发生异常。可以重试，或返回工作台继续操作。<br/><code style={{color:'red'}}>{this.state.error?.message}</code></>}
        extra={[
          <Button key="retry" type="primary" icon={<ReloadOutlined />} onClick={this.retry}>重试</Button>,
          <Button key="home" icon={<HomeOutlined />} onClick={() => { window.location.assign('/dashboard') }}>返回工作台</Button>,
        ]}
      />
    </section>
  }
}

import React from 'react'
import FloraShell from '../../assets/flora/flora-shell.svg'
import FloraHandLeft from '../../assets/flora/flora-hand-left.svg'
import FloraHandRight from '../../assets/flora/flora-hand-right.svg'
import FloraGlow from '../../assets/flora/flora-glow.svg'

import FaceIdle from '../../assets/flora/flora-face-idle.svg'
import FaceThinking from '../../assets/flora/flora-face-thinking.svg'
import FaceListening from '../../assets/flora/flora-face-listening.svg'
import FaceHappy from '../../assets/flora/flora-face-happy.svg'
import FaceConcerned from '../../assets/flora/flora-face-concerned.svg'
import FaceReminder from '../../assets/flora/flora-face-reminder.svg'
import FaceBlocked from '../../assets/flora/flora-face-blocked.svg'

export type FloraState = 'idle' | 'thinking' | 'listening' | 'happy' | 'concerned' | 'reminder' | 'blocked'

interface FloraAgentProps {
  state?: FloraState
  size?: number
  onClick?: (e: React.MouseEvent<HTMLDivElement>) => void
  style?: React.CSSProperties
  className?: string
}

export const FloraAgent: React.FC<FloraAgentProps> = ({
  state = 'idle',
  size = 72,
  onClick,
  style,
  className = '',
}) => {
  const getFaceIcon = () => {
    switch (state) {
      case 'thinking':
        return FaceThinking
      case 'listening':
        return FaceListening
      case 'happy':
        return FaceHappy
      case 'concerned':
        return FaceConcerned
      case 'reminder':
        return FaceReminder
      case 'blocked':
        return FaceBlocked
      case 'idle':
      default:
        return FaceIdle
    }
  }

  return (
    <div
      className={`flora-agent-wrapper flora-state-${state} ${className}`}
      onClick={onClick}
      style={{
        width: size,
        height: size * 1.1,
        position: 'relative',
        cursor: onClick ? 'pointer' : 'default',
        userSelect: 'none',
        ...style,
      }}
    >
      {/* 底部悬浮光晕与阴影 */}
      <div className="flora-layer-glow" style={{ position: 'absolute', width: '100%', bottom: 0, left: 0, pointerEvents: 'none' }}>
        <img src={FloraGlow} alt="" style={{ width: '100%', display: 'block' }} />
      </div>

      {/* 悬浮小手 - 左手 */}
      <div className="flora-layer-hand left-hand" style={{ position: 'absolute', left: '-12%', top: '38%', width: '16%', height: '32%', pointerEvents: 'none' }}>
        <img src={FloraHandLeft} alt="" style={{ width: '100%', height: '100%', display: 'block' }} />
      </div>

      {/* 悬浮小手 - 右手 */}
      <div className="flora-layer-hand right-hand" style={{ position: 'absolute', right: '-12%', top: '38%', width: '16%', height: '32%', pointerEvents: 'none' }}>
        <img src={FloraHandRight} alt="" style={{ width: '100%', height: '100%', display: 'block' }} />
      </div>

      {/* 核心躯体 */}
      <div className="flora-layer-body" style={{ position: 'absolute', width: '80%', height: '72%', left: '10%', top: '8%' }}>
        <img src={FloraShell} alt="" style={{ width: '100%', height: '100%', display: 'block' }} />
        <img
          src={getFaceIcon()}
          alt={`Flora face ${state}`}
          className="flora-face-screen"
          style={{
            position: 'absolute',
            left: 0,
            top: 0,
            width: '100%',
            height: '100%',
            display: 'block',
          }}
        />
      </div>
    </div>
  )
}

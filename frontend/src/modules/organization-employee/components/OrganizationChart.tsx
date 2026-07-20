import { MinusOutlined, PlusOutlined, LoadingOutlined, AimOutlined, ZoomInOutlined, ZoomOutOutlined } from '@ant-design/icons'
import React, { useCallback, useEffect, useRef, useState } from 'react'

export interface OrganizationChartNodeData {
  key: string;
  title: React.ReactNode;
  isLeaf?: boolean;
  children?: OrganizationChartNodeData[];
  raw?: any; // To hold the original node data if needed
}

export interface OrganizationChartProps {
  nodes: OrganizationChartNodeData[];
  selectedKeys?: string[];
  expandedKeys?: string[];
  onExpand?: (keys: string[]) => void;
  onSelect?: (keys: string[], node: OrganizationChartNodeData) => void;
  loadData?: (node: OrganizationChartNodeData) => Promise<void>;
}

// ----------------------------------------------------------------------
// ZoomPanCanvas
// ----------------------------------------------------------------------
function ZoomPanCanvas({ children }: { children: React.ReactNode }) {
  const containerRef = useRef<HTMLDivElement>(null)
  const [transform, setTransform] = useState({ x: 0, y: 0, scale: 1 })
  const isDragging = useRef(false)
  const lastMousePos = useRef({ x: 0, y: 0 })

  const handleMouseDown = (e: React.MouseEvent) => {
    // Only left click
    if (e.button !== 0) return
    // Prevent dragging if clicking on interactive elements
    if ((e.target as HTMLElement).closest('button, .org-tree-card-node')) return

    isDragging.current = true
    lastMousePos.current = { x: e.clientX, y: e.clientY }
    if (containerRef.current) {
      containerRef.current.style.cursor = 'grabbing'
    }
  }

  const handleMouseMove = (e: React.MouseEvent) => {
    if (!isDragging.current) return
    const dx = e.clientX - lastMousePos.current.x
    const dy = e.clientY - lastMousePos.current.y
    setTransform((prev) => ({
      ...prev,
      x: prev.x + dx,
      y: prev.y + dy
    }))
    lastMousePos.current = { x: e.clientX, y: e.clientY }
  }

  const handleMouseUp = () => {
    isDragging.current = false
    if (containerRef.current) {
      containerRef.current.style.cursor = 'grab'
    }
  }

  useEffect(() => {
    const container = containerRef.current
    if (!container) return

    const handleWheel = (e: WheelEvent) => {
      e.preventDefault()
      const delta = e.deltaY * -0.001
      setTransform((prev) => {
        const newScale = Math.min(Math.max(0.1, prev.scale + delta), 3)
        // Zooming towards center can be complex, for simplicity we just scale
        // A more advanced math involves cursor position but this is sufficient for now.
        return { ...prev, scale: newScale }
      })
    }

    container.addEventListener('wheel', handleWheel, { passive: false })
    return () => container.removeEventListener('wheel', handleWheel)
  }, [])

  const handleZoomIn = (e: React.MouseEvent) => {
    e.stopPropagation()
    setTransform((prev) => ({ ...prev, scale: Math.min(3, prev.scale + 0.2) }))
  }
  
  const handleZoomOut = (e: React.MouseEvent) => {
    e.stopPropagation()
    setTransform((prev) => ({ ...prev, scale: Math.max(0.1, prev.scale - 0.2) }))
  }

  const handleLocate = (e: React.MouseEvent) => {
    e.stopPropagation()
    const container = containerRef.current
    if (!container) return

    // 优先寻找被选中的节点，否则寻找树的根节点
    const target = (container.querySelector('.is-selected') || container.querySelector('.org-tree-node-content')) as HTMLElement
    if (!target) {
      setTransform({ x: 0, y: 0, scale: 1 })
      return
    }

    const containerRect = container.getBoundingClientRect()
    const targetRect = target.getBoundingClientRect()

    const cx = containerRect.left + containerRect.width / 2
    // 稍微往上偏一点，视觉体验更好
    const cy = containerRect.top + containerRect.height * 0.4
    
    const tx = targetRect.left + targetRect.width / 2
    const ty = targetRect.top + targetRect.height / 2
    
    const dx = cx - tx
    const dy = cy - ty
    
    setTransform(prev => ({
      ...prev,
      x: prev.x + dx,
      y: prev.y + dy
    }))
  }

  return (
    <div
      ref={containerRef}
      className="organization-zoom-pan-container"
      onMouseDown={handleMouseDown}
      onMouseMove={handleMouseMove}
      onMouseUp={handleMouseUp}
      onMouseLeave={handleMouseUp}
      style={{ cursor: 'grab', width: '100%', height: '100%', overflow: 'hidden', position: 'relative' }}
    >
      <div
        className="organization-zoom-pan-content"
        style={{
          transform: `translate(${transform.x}px, ${transform.y}px) scale(${transform.scale})`,
          transformOrigin: '50% 10%', 
          transition: isDragging.current ? 'none' : 'transform 0.25s cubic-bezier(0.2, 0.8, 0.2, 1)',
          width: 'max-content',
          minWidth: '100%',
          display: 'flex',
          justifyContent: 'center'
        }}
      >
        {children}
      </div>

      <div className="organization-chart-controls" onMouseDown={(e) => e.stopPropagation()}>
        <button onClick={handleZoomIn} title="放大" type="button"><ZoomInOutlined /></button>
        <button onClick={handleLocate} title="智能定位" type="button"><AimOutlined /></button>
        <button onClick={handleZoomOut} title="缩小" type="button"><ZoomOutOutlined /></button>
      </div>
    </div>
  )
}

// ----------------------------------------------------------------------
// OrganizationChartNodeComponent
// ----------------------------------------------------------------------
interface NodeProps {
  node: OrganizationChartNodeData;
  selectedKeys: string[];
  expandedKeys: string[];
  onExpand: (keys: string[]) => void;
  onSelect: (keys: string[], node: OrganizationChartNodeData) => void;
  loadData?: (node: OrganizationChartNodeData) => Promise<void>;
}

function OrganizationChartNodeComponent({
  node,
  selectedKeys,
  expandedKeys,
  onExpand,
  onSelect,
  loadData
}: NodeProps) {
  const [loading, setLoading] = useState(false)
  const isExpanded = expandedKeys.includes(node.key)
  const isSelected = selectedKeys.includes(node.key)

  const hasChildrenNode = !node.isLeaf

  const handleExpandToggle = async (e: React.MouseEvent) => {
    e.stopPropagation()
    
    if (isExpanded) {
      // Collapse
      onExpand(expandedKeys.filter(k => k !== node.key))
    } else {
      // Expand
      if ((!node.children || node.children.length === 0) && loadData) {
        setLoading(true)
        try {
          await loadData(node)
          onExpand([...expandedKeys, node.key])
        } catch (error) {
          // Handled externally typically, or could show error
        } finally {
          setLoading(false)
        }
      } else {
        onExpand([...expandedKeys, node.key])
      }
    }
  }

  const handleSelect = (e: React.MouseEvent) => {
    e.stopPropagation()
    onSelect([node.key], node)
  }

  return (
    <li>
      <div className="org-tree-node-wrapper">
        <div 
          className={`org-tree-node-content ${isSelected ? 'is-selected' : ''}`}
          onClick={handleSelect}
        >
          {node.title}
        </div>
        {hasChildrenNode && (
          <button 
            className="org-tree-expand-btn" 
            onClick={handleExpandToggle}
            aria-label={isExpanded ? "收起" : "展开"}
          >
            {loading ? <LoadingOutlined /> : (isExpanded ? <MinusOutlined /> : <PlusOutlined />)}
          </button>
        )}
      </div>

      {isExpanded && node.children && node.children.length > 0 && (
        <ul className="org-tree-children">
          {node.children.map((child) => (
            <OrganizationChartNodeComponent
              key={child.key}
              node={child}
              selectedKeys={selectedKeys}
              expandedKeys={expandedKeys}
              onExpand={onExpand}
              onSelect={onSelect}
              loadData={loadData}
            />
          ))}
        </ul>
      )}
    </li>
  )
}

// ----------------------------------------------------------------------
// OrganizationChart Main Component
// ----------------------------------------------------------------------
export function OrganizationChart({
  nodes,
  selectedKeys = [],
  expandedKeys = [],
  onExpand = () => {},
  onSelect = () => {},
  loadData
}: OrganizationChartProps) {
  return (
    <ZoomPanCanvas>
      <div className="organization-chart-tree-root">
        <ul className="org-tree-children">
          {nodes.map(node => (
            <OrganizationChartNodeComponent
              key={node.key}
              node={node}
              selectedKeys={selectedKeys}
              expandedKeys={expandedKeys}
              onExpand={onExpand}
              onSelect={onSelect}
              loadData={loadData}
            />
          ))}
        </ul>
      </div>
    </ZoomPanCanvas>
  )
}

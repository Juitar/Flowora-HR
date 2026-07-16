import { ReloadOutlined, SaveOutlined } from '@ant-design/icons'
import { Alert, Button, Card, Empty, Modal, Space, Spin, Tag, Tree, Typography, message } from 'antd'
import type { DataNode } from 'antd/es/tree'
import { useCallback, useEffect, useMemo, useState } from 'react'
import { useNavigate, useParams } from 'react-router-dom'
import { isConflictError } from '../../../shared/http/client'
import { permissionApi, type PermissionNode, type Role, type RoleDetail } from '../permissionApi'
import { SystemHeader } from './UserManagementPage'

export default function RoleManagementPage() {
  const navigate = useNavigate(); const { roleId } = useParams(); const [roles, setRoles] = useState<Role[]>([]); const [loading, setLoading] = useState(true)
  const load = useCallback(async () => { setLoading(true); try { setRoles(await permissionApi.roles()) } catch (cause) { message.error(cause instanceof Error ? cause.message : '角色列表加载失败') } finally { setLoading(false) } }, [])
  useEffect(() => { void load() }, [load])
  if (roleId) return <RoleDetailPage roleId={roleId} onBack={() => navigate('/system/roles')} />
  return <main className="system-page"><SystemHeader title="角色与权限" description="固定六类角色的菜单与按钮权限配置。" /><section className="role-list-grid">{loading ? <Spin size="large" /> : roles.map((role) => <button type="button" className="role-list-card" key={role.id} onClick={() => navigate(`/system/roles/${role.id}`)}><strong>{role.roleName}</strong><span>{role.roleCode}</span><Tag>{role.dataScope}</Tag><small>{role.description ?? '暂无角色说明'}</small></button>)}</section></main>
}

function RoleDetailPage({ roleId, onBack }: { roleId: string; onBack: () => void }) {
  const [detail, setDetail] = useState<RoleDetail | null>(null); const [tree, setTree] = useState<PermissionNode[]>([]); const [checked, setChecked] = useState<string[]>([]); const [loading, setLoading] = useState(true); const [saving, setSaving] = useState(false)
  const load = useCallback(async () => { setLoading(true); try { const [nextDetail, nextTree] = await Promise.all([permissionApi.role(roleId), permissionApi.permissionTree()]); setDetail(nextDetail); setTree(nextTree); setChecked(nextDetail.permissionIds) } catch (cause) { message.error(cause instanceof Error ? cause.message : '角色详情加载失败') } finally { setLoading(false) } }, [roleId])
  useEffect(() => { void load() }, [load])
  const nodes = useMemo<DataNode[]>(() => toTreeNodes(tree), [tree])
  const save = async () => { if (!detail) return; setSaving(true); try { await permissionApi.saveRolePermissions(roleId, checked, detail.role.permissionVersion); message.success('角色权限已保存，受影响账号会按后端规则重新认证'); await load() } catch (cause) { if (isConflictError(cause)) message.warning('角色权限已变化，请刷新后重新确认'); else message.error(cause instanceof Error ? cause.message : '权限保存失败') } finally { setSaving(false) } }
  if (loading || !detail) return <main className="system-page"><Spin size="large" /></main>
  return <main className="system-page"><SystemHeader title="角色详情与权限配置" description="保存后由后端统一处理受影响会话失效。" /><section className="role-detail-hero glass-card"><div><Typography.Title level={3}>{detail.role.roleName}</Typography.Title><Typography.Text type="secondary">{detail.role.roleCode} · 数据范围：{detail.role.dataScope}</Typography.Text><Typography.Paragraph>{detail.role.description}</Typography.Paragraph></div><Space><Button onClick={onBack}>返回角色列表</Button><Button icon={<ReloadOutlined />} onClick={() => void load()}>刷新</Button><Button type="primary" icon={<SaveOutlined />} loading={saving} onClick={() => Modal.confirm({ title: '确认保存角色权限？', content: '保存后相关用户的旧会话可能失效，需要重新登录。', onOk: save })}>保存变更</Button></Space></section><section className="role-detail-grid"><Card className="workspace-card" title="菜单与按钮权限"><Tree checkable checkStrictly checkedKeys={checked} treeData={nodes} onCheck={(keys) => setChecked((Array.isArray(keys) ? keys : keys.checked).map(String))} /></Card><Card className="workspace-card" title="字段权限"><Alert type="info" showIcon message="字段权限接口待接入" description="当前后端未提供字段策略读取与保存契约，因此不展示伪矩阵或伪保存按钮。" /></Card><Card className="workspace-card" title="数据范围"><DescriptionsSafe value={detail.role.dataScope} /></Card></section></main>
}

function DescriptionsSafe({ value }: { value: string }) { return <Typography.Text>后端返回的数据范围：{value}</Typography.Text> }
function toTreeNodes(nodes: PermissionNode[]): DataNode[] { return nodes.map((node) => ({ key: node.id, title: <Space size={6}><span>{node.permissionName}</span><Tag>{node.permissionType}</Tag></Space>, children: toTreeNodes(node.children ?? []) })) }

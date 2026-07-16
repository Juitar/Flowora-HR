import { DeleteOutlined, EditOutlined, MergeCellsOutlined, PlusOutlined, ReloadOutlined, RetweetOutlined } from '@ant-design/icons'
import { Alert, Button, Drawer, Form, Input, InputNumber, Modal, Popconfirm, Select, Space, Tree, message } from 'antd'
import type { DataNode } from 'antd/es/tree'
import { useMemo, useState } from 'react'
import { useAuthStore } from '../../auth/store'
import { organizationApi } from '../api'
import { OrganizationShell } from '../OrganizationShell'
import { OrganizationState } from '../OrganizationState'
import { useOrganizationQuery } from '../useOrganizationQuery'
import type { Department, OrganizationNode } from '../types'

const toNode = (item: OrganizationNode): DataNode => ({ key: item.nodeId, title: <span><strong>{item.name}</strong>{item.nodeType === 'EMPLOYEE' && <small> {item.positionName ?? '员工'}</small>}</span>, isLeaf: !item.hasChildren, children: item.children?.map(toNode) })
const flatten = (items: Department[]): Department[] => items.flatMap((item) => [item, ...flatten(item.children ?? [])])
const flattenNodes = (items: OrganizationNode[]): OrganizationNode[] => items.flatMap((item) => [item, ...flattenNodes(item.children ?? [])])
const replaceChildren = (items: OrganizationNode[], key: string, children: OrganizationNode[]): OrganizationNode[] => items.map((item) => item.nodeId === key ? { ...item, children } : { ...item, children: replaceChildren(item.children ?? [], key, children) })

export default function OrganizationTreePage() {
  const permissions = useAuthStore((state) => state.permissions)
  const canManageDepartments = permissions.includes('org:dept:manage')
  const canMoveDepartments = permissions.includes('org:department:move')
  const canMergeDepartments = permissions.includes('org:dept:merge')
  const treeQuery = useOrganizationQuery((signal) => organizationApi.tree(signal), [])
  const departmentsQuery = useOrganizationQuery((signal) => organizationApi.departments(signal), [])
  const [nodes, setNodes] = useState<OrganizationNode[]>()
  const [selected, setSelected] = useState<OrganizationNode>()
  const [drawer, setDrawer] = useState<'create' | 'edit' | 'move'>()
  const [mergeOpen, setMergeOpen] = useState(false)
  const [preview, setPreview] = useState<{ sourceDept: { id: string; name: string }; targetDept: { id: string; name: string }; affectedEmployeeCount: number; childDeptCount: number; warnings: string[] }>()
  const [saving, setSaving] = useState(false)
  const [form] = Form.useForm()
  const [mergeForm] = Form.useForm()
  const sourceNodes = nodes ?? treeQuery.state.data?.nodes ?? []
  const departments = useMemo(() => flatten(departmentsQuery.state.data ?? []), [departmentsQuery.state.data])
  const ready = treeQuery.state.status === 'success' && departmentsQuery.state.status === 'success'
  const reload = () => { setNodes(undefined); treeQuery.retry(); departmentsQuery.retry() }

  const openDrawer = (type: 'create' | 'edit' | 'move') => {
    setDrawer(type)
    form.resetFields()
    if (type === 'create') form.setFieldsValue({ parentId: selected?.nodeType === 'DEPARTMENT' ? selected.businessId : undefined, sortOrder: 0 })
    if (type === 'edit' && selected) form.setFieldsValue({ name: selected.name, sortOrder: selected.sortOrder ?? 0 })
    if (type === 'move') form.setFieldsValue({ targetParentDepartmentId: undefined, sortOrder: selected?.sortOrder ?? 0 })
  }
  const saveDepartment = async () => {
    const values = await form.validateFields()
    setSaving(true)
    try {
      if (drawer === 'create') await organizationApi.createDepartment(values)
      if (drawer === 'edit' && selected) await organizationApi.updateDepartment(selected.businessId, values)
      if (drawer === 'move' && selected) await organizationApi.moveDepartment(selected.businessId, { ...values, version: treeQuery.state.data?.dataVersion ?? '' })
      message.success('组织结构已更新')
      setDrawer(undefined)
      reload()
    } catch (error) { message.error(error instanceof Error ? error.message : '保存失败') } finally { setSaving(false) }
  }
  const loadChildren = async (node: DataNode) => {
    try { const children = await organizationApi.children(String(node.key)); setNodes((current) => replaceChildren(current ?? sourceNodes, String(node.key), children.records)) } catch (error) { message.error(error instanceof Error ? error.message : '加载子节点失败') }
  }
  const remove = async () => {
    if (!selected) return
    try { await organizationApi.deleteDepartment(selected.businessId); message.success('部门已删除'); setSelected(undefined); reload() } catch (error) { message.error(error instanceof Error ? error.message : '删除失败') }
  }
  const previewMerge = async () => {
    if (!selected) return
    try { setPreview(await organizationApi.previewMerge(selected.businessId, (await mergeForm.validateFields()).targetId)) } catch (error) { message.error(error instanceof Error ? error.message : '无法预检合并') }
  }
  const confirmMerge = async () => {
    if (!selected || !preview) return
    setSaving(true)
    try { await organizationApi.merge(selected.businessId, preview.targetDept.id); message.success('部门已合并'); setMergeOpen(false); setPreview(undefined); setSelected(undefined); reload() } catch (error) { message.error(error instanceof Error ? error.message : '部门合并失败') } finally { setSaving(false) }
  }

  return <OrganizationShell title="组织架构" description="部门层级和成员节点以服务端组织快照为准。" extra={<Button icon={<ReloadOutlined />} onClick={reload}>刷新组织树</Button>}><section className="organization-workspace"><div className="organization-toolbar"><Space wrap><Button type="primary" icon={<PlusOutlined />} disabled={!ready || !canManageDepartments} onClick={() => openDrawer('create')}>新增部门</Button><Button icon={<EditOutlined />} disabled={!ready || !canManageDepartments || selected?.nodeType !== 'DEPARTMENT'} onClick={() => openDrawer('edit')}>编辑</Button><Button icon={<RetweetOutlined />} disabled={!ready || !canMoveDepartments || selected?.nodeType !== 'DEPARTMENT'} onClick={() => openDrawer('move')}>移动</Button><Button icon={<MergeCellsOutlined />} disabled={!ready || !canMergeDepartments || selected?.nodeType !== 'DEPARTMENT'} onClick={() => { setMergeOpen(true); mergeForm.resetFields(); setPreview(undefined) }}>合并</Button><Popconfirm title="确认删除当前部门？" description="后端会校验部门及子部门是否仍有在职员工。" onConfirm={remove}><Button danger icon={<DeleteOutlined />} disabled={!ready || !canManageDepartments || selected?.nodeType !== 'DEPARTMENT'}>删除</Button></Popconfirm></Space><span>{selected ? `已选择：${selected.name}` : '选择一个部门节点以维护组织结构'}</span></div><OrganizationState status={treeQuery.state.status} message={treeQuery.state.message} onRetry={reload}><Tree showLine blockNode treeData={sourceNodes.map(toNode)} selectedKeys={selected ? [selected.nodeId] : []} onSelect={(_, info) => setSelected(flattenNodes(sourceNodes).find((item) => item.nodeId === String(info.node.key)))} loadData={loadChildren} /></OrganizationState></section><Drawer title={drawer === 'create' ? '新增部门' : drawer === 'move' ? '移动部门' : '编辑部门'} width={520} open={Boolean(drawer)} onClose={() => setDrawer(undefined)} extra={<Button type="primary" loading={saving} onClick={saveDepartment}>保存</Button>}><Form form={form} layout="vertical"><Form.Item name="name" label="部门名称" rules={[{ required: true, max: 64 }]}><Input /></Form.Item>{drawer === 'create' && <><Form.Item name="code" label="部门编码" rules={[{ required: true, max: 8 }]}><Input /></Form.Item><Form.Item name="parentId" label="上级部门"><Select allowClear options={departments.map((item) => ({ value: item.id, label: item.name }))} /></Form.Item></>}{drawer === 'move' && <Form.Item name="targetParentDepartmentId" label="目标上级部门"><Select allowClear options={departments.filter((item) => item.id !== selected?.businessId).map((item) => ({ value: item.id, label: item.name }))} /></Form.Item>}<Form.Item name="sortOrder" label="排序值" rules={[{ required: true }]}><InputNumber min={0} max={1000000} /></Form.Item><Form.Item name="description" label="说明"><Input.TextArea rows={4} maxLength={256} /></Form.Item></Form></Drawer><Modal title="合并部门" open={mergeOpen} onCancel={() => setMergeOpen(false)} onOk={preview ? confirmMerge : previewMerge} confirmLoading={saving} okText={preview ? '确认合并' : '预检合并'}><Form form={mergeForm} layout="vertical"><Form.Item label="源部门"><Input disabled value={selected?.name} /></Form.Item><Form.Item name="targetId" label="目标部门" rules={[{ required: true, message: '请选择目标部门' }]}><Select options={departments.filter((item) => item.id !== selected?.businessId).map((item) => ({ value: item.id, label: item.name }))} /></Form.Item></Form>{preview && <Alert type="warning" showIcon message={`将转移 ${preview.affectedEmployeeCount} 名员工和 ${preview.childDeptCount} 个子部门`} description={preview.warnings.join('；') || `目标部门：${preview.targetDept.name}`} />}</Modal></OrganizationShell>
}

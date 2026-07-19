import { DeleteOutlined, EditOutlined, PlusOutlined, ReloadOutlined } from '@ant-design/icons'
import { Button, Descriptions, Drawer, Form, Input, InputNumber, Modal, Popconfirm, Select, Space, Table, message } from 'antd'
import { useEffect, useMemo, useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import { organizationApi } from '../api'
import { OrganizationShell } from '../OrganizationShell'
import { OrganizationState } from '../OrganizationState'
import { useOrganizationQuery } from '../useOrganizationQuery'
import type { Department, Position } from '../types'

const flattenDepartments = (items: Department[], prefix = ''): Array<Department & { path: string }> => items.flatMap((item) => {
  const path = prefix ? `${prefix} / ${item.name}` : item.name
  return [{ ...item, path }, ...flattenDepartments(item.children ?? [], path)]
})
const emptyPosition = (): Partial<Position> => ({ name: '', sequence: 'P', levelRange: '', defaultProbation: 3, description: '' })

export default function PositionsPage() {
  const [searchParams, setSearchParams] = useSearchParams()
  const [keyword, setKeyword] = useState('')
  const [submitted, setSubmitted] = useState('')
  const [editing, setEditing] = useState<Position>()
  const [open, setOpen] = useState(false)
  const [saving, setSaving] = useState(false)
  const [form] = Form.useForm()
  const query = useOrganizationQuery((signal) => organizationApi.positions({ keyword: submitted || undefined }, signal), [submitted])
  const departmentsQuery = useOrganizationQuery((signal) => organizationApi.departments(signal), [])
  const departments = useMemo(() => flattenDepartments(departmentsQuery.state.data ?? []), [departmentsQuery.state.data])
  const requestedPositionId = searchParams.get('positionId')
  const closeLinkedPosition = () => {
    if (!searchParams.has('positionId')) return
    const next = new URLSearchParams(searchParams)
    next.delete('positionId')
    setSearchParams(next, { replace: true })
  }
  useEffect(() => {
    if (!requestedPositionId || query.state.status !== 'success') return
    if (!/^\d{1,20}$/.test(requestedPositionId) || requestedPositionId === '0') {
      message.error('职位详情链接无效')
      closeLinkedPosition()
      return
    }
    const position = (query.state.data ?? []).find((item) => item.id === requestedPositionId)
    if (!position) {
      message.error('职位不存在或当前无权查看')
      closeLinkedPosition()
      return
    }
    const modal = Modal.info({
      title: '职位详情',
      width: 520,
      content: <Descriptions bordered size="small" column={1} items={[
        { key: 'name', label: '职位名称', children: position.name },
        { key: 'sequence', label: '职位序列', children: position.sequence },
        { key: 'department', label: '所属部门', children: position.departmentName ?? '总公司' },
        { key: 'level', label: '职级范围', children: position.levelRange },
        { key: 'probation', label: '默认试用期', children: `${position.defaultProbation} 个月` },
        { key: 'description', label: '说明', children: position.description ?? '--' },
      ]} />,
      onOk: closeLinkedPosition,
    })
    return () => modal.destroy()
  }, [query.state.data, query.state.status, requestedPositionId])
  const openForm = (position?: Position) => { form.resetFields(); setEditing(position); form.setFieldsValue(position ?? emptyPosition()); setOpen(true) }
  const closeForm = () => { form.resetFields(); setEditing(undefined); setOpen(false) }
  const save = async () => {
    const values = await form.validateFields()
    setSaving(true)
    try { if (editing?.id) await organizationApi.updatePosition(editing.id, values); else await organizationApi.createPosition(values); message.success('职位已保存'); closeForm(); query.retry() } catch (error) { message.error(error instanceof Error ? error.message : '保存失败') } finally { setSaving(false) }
  }
  const departmentOptions = departments.map((item) => ({ value: item.id, label: `${item.path} (${item.code})` }))
  const parentOptions = (query.state.data ?? []).filter((item) => item.id !== editing?.id).map((item) => ({ value: item.id, label: `${item.name} (${item.sequence} ${item.levelRange})` }))
  return <OrganizationShell title="职位管理" description="职位目录与职级范围由组织模块维护。" extra={<Button type="primary" icon={<PlusOutlined />} onClick={() => openForm()}>新增职位</Button>}><section className="organization-workspace"><div className="organization-toolbar"><Space><Input value={keyword} onChange={(event) => setKeyword(event.target.value)} onPressEnter={() => setSubmitted(keyword.trim())} placeholder="搜索职位名称" /><Button onClick={() => setSubmitted(keyword.trim())}>查询</Button></Space><Button icon={<ReloadOutlined />} onClick={query.retry} aria-label="刷新职位列表" /></div><OrganizationState status={query.state.status} message={query.state.message} onRetry={query.retry}><Table<Position> rowKey="id" dataSource={query.state.data ?? []} scroll={{ x: 900 }} pagination={{ pageSize: 20 }} columns={[{ title: '职位', dataIndex: 'name' }, { title: '序列', dataIndex: 'sequence' }, { title: '所属部门', dataIndex: 'departmentName', render: (value) => value ?? '总公司' }, { title: '职级范围', dataIndex: 'levelRange' }, { title: '默认试用期', dataIndex: 'defaultProbation', render: (value) => `${value} 个月` }, { title: '操作', render: (_: unknown, row: Position) => <Space><Button type="link" icon={<EditOutlined />} onClick={() => openForm(row)}>编辑</Button><Popconfirm title="确认删除该职位？" onConfirm={async () => { try { await organizationApi.deletePosition(row.id); message.success('职位已删除'); query.retry() } catch (error) { message.error(error instanceof Error ? error.message : '删除失败') } }}><Button type="link" danger icon={<DeleteOutlined />}>删除</Button></Popconfirm></Space> }]} /></OrganizationState></section><Drawer title={editing?.id ? '编辑职位' : '新增职位'} width={520} open={open} onClose={closeForm} extra={<Button type="primary" loading={saving} onClick={save}>保存</Button>}><Form form={form} layout="vertical"><Form.Item name="name" label="职位名称" rules={[{ required: true, max: 64 }]}><Input /></Form.Item><Form.Item name="sequence" label="职位序列" rules={[{ required: true }]}><Select options={[{ value: 'P', label: 'P' }, { value: 'M', label: 'M' }, { value: 'S', label: 'S' }]} /></Form.Item><Form.Item name="levelRange" label="职级范围" rules={[{ required: true, min: 4, max: 32 }]}><Input placeholder="例如 P4-P6" /></Form.Item><Form.Item name="defaultProbation" label="默认试用期（月）" rules={[{ required: true }]}><InputNumber min={1} max={24} /></Form.Item><Form.Item name="departmentId" label="所属部门"><Select allowClear showSearch optionFilterProp="label" options={departmentOptions} /></Form.Item><Form.Item name="parentPositionId" label="上级职位"><Select allowClear showSearch optionFilterProp="label" options={parentOptions} /></Form.Item><Form.Item name="description" label="说明"><Input.TextArea rows={4} maxLength={256} /></Form.Item></Form></Drawer></OrganizationShell>
}

import { useState } from 'react'
import { Alert, Button, Drawer, Form, Input, InputNumber, message, Select, Space, Switch, Table, Tag } from 'antd'
import { ArrowLeftOutlined, EditOutlined, PlusOutlined, ReloadOutlined, SearchOutlined } from '@ant-design/icons'
import { Link, useParams } from 'react-router-dom'
import { SalaryShell } from '../components/SalaryShell'
import { SalaryState } from '../components/SalaryState'
import { salaryApi, SalaryApiError } from '../api/salaryApi'
import { useSalaryQuery } from '../hooks/useSalaryQuery'
import type { SalaryItem, SalaryItemPayload } from '../types/salary'
import { useAuthStore } from '../../auth/store'
import { hasAnySalaryPermission, salaryPermissions } from '../permissions'

interface ItemFormValues {
  itemCode: string
  itemName: string
  itemType: string
  formulaExpression?: string
  defaultAmount?: number
  editable: boolean
  sortOrder: number
  status: string
}

const typeLabel: Record<string, string> = { EARNING: '应发', DEDUCTION: '扣减', TAX: '个税', NET: '实发' }

export default function SalaryItemsPage() {
  const permissions = useAuthStore((state) => state.permissions)
  const canReturnToAccounts = hasAnySalaryPermission(permissions, salaryPermissions.accountManage)
  const { accountId = '' } = useParams()
  const [page, setPage] = useState(1)
  const [keyword, setKeyword] = useState('')
  const [submittedKeyword, setSubmittedKeyword] = useState('')
  const [status, setStatus] = useState<string>()
  const [editorOpen, setEditorOpen] = useState(false)
  const [editing, setEditing] = useState<SalaryItem>()
  const [saving, setSaving] = useState(false)
  const [form] = Form.useForm<ItemFormValues>()
  const itemType = Form.useWatch('itemType', form)
  const systemGenerated = itemType === 'TAX' || itemType === 'NET'
  const query = useSalaryQuery((signal) => salaryApi.items({ accountId, page, size: 20, status, keyword: submittedKeyword || undefined }, signal), [accountId, page, status, submittedKeyword])

  const openCreate = () => { setEditing(undefined); setEditorOpen(true); form.resetFields(); form.setFieldsValue({ itemType: 'EARNING', editable: true, sortOrder: 0, status: 'ENABLED' }) }
  const openEdit = (item: SalaryItem) => { setEditing(item); setEditorOpen(true); form.setFieldsValue({ itemCode: item.itemCode, itemName: item.itemName, itemType: item.itemType, formulaExpression: item.formulaExpression ?? undefined, defaultAmount: item.defaultAmount ?? undefined, editable: item.editable, sortOrder: item.sortOrder, status: item.status }) }
  const save = async () => {
    const values = await form.validateFields()
    const payload: SalaryItemPayload = {
      accountId,
      ...values,
      itemCode: values.itemCode.trim().toUpperCase(),
      formulaExpression: systemGenerated || !values.formulaExpression?.trim() ? null : values.formulaExpression.trim(),
      defaultAmount: systemGenerated ? null : values.defaultAmount ?? null,
      editable: systemGenerated ? false : values.editable,
    }
    if (!systemGenerated && Boolean(payload.formulaExpression) === (payload.defaultAmount !== null)) {
      message.error('应发/扣减项必须且只能填写公式或固定金额之一')
      return
    }
    setSaving(true)
    try {
      if (editing) await salaryApi.updateItem(editing.id, payload)
      else await salaryApi.createItem(payload)
      message.success(editing ? '薪资项已更新' : '薪资项已创建')
      setEditorOpen(false); query.retry()
    } catch (error) { message.error(error instanceof SalaryApiError ? error.message : '保存失败') }
    finally { setSaving(false) }
  }
  return <SalaryShell title="薪资项配置" description="维护当前账套下的应发、扣减、个税与实发项，公式白名单由后端校验。" extra={<Space><Button icon={<ArrowLeftOutlined />}><Link to={canReturnToAccounts ? '/salary/accounts' : '/salary'}>{canReturnToAccounts ? '返回账套' : '返回总览'}</Link></Button><Button type="primary" icon={<PlusOutlined />} onClick={openCreate}>新建薪资项</Button></Space>}>
    <section className="salary-workspace-card">
      <Alert className="salary-inline-notice" showIcon type="info" message={`当前账套 ID：${accountId}`} description="TAX 和 NET 由后端系统生成。薪资项停用后不参与后续计算，历史批次仍保留原薪资项，因此不提供删除操作。" />
      <div className="salary-toolbar"><Space wrap><Input allowClear prefix={<SearchOutlined />} value={keyword} placeholder="搜索编码或名称" onChange={(event) => setKeyword(event.target.value)} onPressEnter={() => { setPage(1); setSubmittedKeyword(keyword.trim()) }} /><Select allowClear placeholder="状态" value={status} onChange={(value) => { setStatus(value); setPage(1) }} options={[{ value: 'ENABLED', label: '启用' }, { value: 'DISABLED', label: '停用' }]} /><Button onClick={() => { setPage(1); setSubmittedKeyword(keyword.trim()) }}>查询</Button></Space><Button icon={<ReloadOutlined />} onClick={query.retry} /></div>
      <SalaryState status={query.state.status} message={query.state.message} onRetry={query.retry}><Table<SalaryItem> rowKey={(row) => String(row.id)} dataSource={query.state.data?.records ?? []} columns={[
        { title: '顺序', dataIndex: 'sortOrder', width: 76 },
        { title: '薪资项', fixed: 'left', render: (_, row) => <div><strong>{row.itemName}</strong><small className="salary-cell-note">{row.itemCode}</small></div> },
        { title: '类型', dataIndex: 'itemType', render: (value) => <Tag>{typeLabel[value] ?? value}</Tag> },
        { title: '计算方式', render: (_, row) => row.itemType === 'TAX' || row.itemType === 'NET' ? '系统生成' : row.formulaExpression ? <code className="salary-formula">{row.formulaExpression}</code> : `固定 ¥${Number(row.defaultAmount ?? 0).toFixed(2)}` },
        { title: '允许调整', dataIndex: 'editable', render: (value) => value ? '是' : '否' },
        { title: '状态', dataIndex: 'status', render: (value) => <Tag color={value === 'ENABLED' ? 'success' : 'default'}>{value === 'ENABLED' ? '启用' : '停用'}</Tag> },
        { title: '操作', fixed: 'right', render: (_, row) => <Button type="link" icon={<EditOutlined />} onClick={() => openEdit(row)}>编辑</Button> },
      ]} pagination={{ current: page, pageSize: 20, total: query.state.data?.total ?? 0, showSizeChanger: false, onChange: setPage }} scroll={{ x: 1000 }} /></SalaryState>
    </section>
    <Drawer title={editing ? '编辑薪资项' : '新建薪资项'} width={560} open={editorOpen} onClose={() => setEditorOpen(false)} extra={<Button type="primary" loading={saving} onClick={save}>保存</Button>}><Form form={form} layout="vertical"><div className="salary-form-grid"><Form.Item name="itemCode" label="薪资项编码" rules={[{ required: true }, { pattern: /^[A-Z][A-Z0-9_]{0,49}$/, message: '使用大写字母、数字和下划线' }]}><Input disabled={Boolean(editing)} maxLength={50} onChange={(event) => form.setFieldValue('itemCode', event.target.value.toUpperCase())} /></Form.Item><Form.Item name="itemName" label="薪资项名称" rules={[{ required: true }]}><Input maxLength={100} /></Form.Item><Form.Item name="itemType" label="类型" rules={[{ required: true }]}><Select options={Object.entries(typeLabel).map(([value, label]) => ({ value, label }))} /></Form.Item><Form.Item name="sortOrder" label="排序" rules={[{ required: true }]}><InputNumber min={0} /></Form.Item></div><Form.Item name="formulaExpression" label="公式表达式" tooltip="变量白名单与语法由后端验证"><Input.TextArea disabled={systemGenerated} rows={4} maxLength={1000} /></Form.Item><Form.Item name="defaultAmount" label="固定金额"><InputNumber disabled={systemGenerated} precision={2} style={{ width: '100%' }} /></Form.Item><Form.Item name="editable" label="允许人工调整" valuePropName="checked"><Switch disabled={systemGenerated} /></Form.Item><Form.Item name="status" label="状态" rules={[{ required: true }]}><Select options={[{ value: 'ENABLED', label: '启用' }, { value: 'DISABLED', label: '停用' }]} /></Form.Item></Form></Drawer>
  </SalaryShell>
}

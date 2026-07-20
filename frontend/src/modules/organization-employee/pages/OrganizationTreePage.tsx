import { DeleteOutlined, EditOutlined, MergeCellsOutlined, PlusOutlined, ReloadOutlined, RetweetOutlined, UserSwitchOutlined } from '@ant-design/icons'
import { Alert, Button, Descriptions, Drawer, Form, Input, InputNumber, Modal, Popconfirm, Select, Space, Radio, Tree, message } from 'antd'
import type { DataNode } from 'antd/es/tree'
import type { Key } from 'react'
import { OrganizationChart, type OrganizationChartNodeData } from '../components/OrganizationChart'
import { useEffect, useMemo, useRef, useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import { useAuthStore } from '../../auth/store'
import { organizationApi } from '../api'
import { OrganizationShell } from '../OrganizationShell'
import { OrganizationState } from '../OrganizationState'
import { useOrganizationQuery } from '../useOrganizationQuery'
import type { Department, DepartmentManagerCandidate, OrganizationNode, Position, RemoteStatus } from '../types'

const LEVEL_RANGE = /^([MPS])(\d+)-\1(\d+)$/

function isJobLevelCompatible(jobLevel: string | null | undefined, position: Position): boolean {
  const range = LEVEL_RANGE.exec(position.levelRange.trim())
  const level = /^([MPS])(\d+)$/.exec(jobLevel ?? '')
  return range != null && level != null && range[1] === level[1]
    && Number(level[2]) >= Number(range[2]) && Number(level[2]) <= Number(range[3])
}

const toNode = (item: OrganizationNode): any => ({
  key: item.nodeId,
  title: (
    <span
      className={`organization-tree-card-node ${item.nodeType === "DEPARTMENT" ? "is-department" : "is-employee"}`}
    >
      <span className="organization-tree-card-avatar">
        {item.name.slice(0, 1)}
      </span>
      <span>
        <strong>{item.name}</strong>
        {item.nodeType === "DEPARTMENT" && (
          <small>负责人：{item.managerName ?? "未设置负责人"}</small>
        )}
        {item.nodeType === "EMPLOYEE" && (
          <small>{item.positionName ?? "员工"}</small>
        )}
      </span>
      {item.nodeType === "DEPARTMENT" && (
        <em>{item.hasChildren ? "可展开" : "末级部门"}</em>
      )}
    </span>
  ),
  isLeaf: item.nodeType === "EMPLOYEE" || !item.hasChildren,
  children: item.children?.map(toNode),
});
const flatten = (
  items: Department[],
  prefix = "",
): Array<Department & { path: string }> =>
  items.flatMap((item) => {
    const path = prefix ? `${prefix} / ${item.name}` : item.name;
    return [{ ...item, path }, ...flatten(item.children ?? [], path)];
  });
const flattenNodes = (items: OrganizationNode[]): OrganizationNode[] =>
  items.flatMap((item) => [item, ...flattenNodes(item.children ?? [])]);
const replaceChildren = (
  items: OrganizationNode[],
  key: string,
  children: OrganizationNode[],
): OrganizationNode[] =>
  items.map((item) =>
    item.nodeId === key
      ? { ...item, children }
      : {
          ...item,
          children: replaceChildren(item.children ?? [], key, children),
        },
  );

export default function OrganizationTreePage() {
  const permissions = useAuthStore((state) => state.permissions)
  const [searchParams, setSearchParams] = useSearchParams()
  const canManageDepartments = permissions.includes('org:dept:manage')
  const canMoveDepartments = permissions.includes('org:department:move')
  const canMergeDepartments = permissions.includes('org:dept:merge')
  const treeQuery = useOrganizationQuery((signal) => organizationApi.tree(signal), [])
  const departmentsQuery = useOrganizationQuery((signal) => organizationApi.departments(signal), [])
  const [nodes, setNodes] = useState<OrganizationNode[]>()
  const [departmentNodes, setDepartmentNodes] = useState<Department[]>()
  const [organizationVersion, setOrganizationVersion] = useState<string>()
  const [selected, setSelected] = useState<OrganizationNode>()
  const [viewMode, setViewMode] = useState<'list' | 'chart'>(() => (localStorage.getItem('flowora_org_tree_view') as 'list' | 'chart') || 'chart')
  const [expandedKeys, setExpandedKeys] = useState<Key[]>([])
  const [loadedKeys, setLoadedKeys] = useState<Key[]>([])
  const [drawer, setDrawer] = useState<'create' | 'edit' | 'manager' | 'move'>()
  const [mergeOpen, setMergeOpen] = useState(false)
  const [preview, setPreview] = useState<{
    sourceDept: { id: string; name: string }
    targetDept: { id: string; name: string }
    affectedEmployeeCount: number
    childDeptCount: number
    warnings: string[]
    affectedEmployees: Array<{
      employeeId: string
      employeeNo: string
      name: string
      sourcePositionId?: string | null
      sourcePositionName?: string | null
      jobLevel?: string | null
    }>
  }>()
  const [mergePositions, setMergePositions] = useState<Position[]>([])
  const [employeePositionMappings, setEmployeePositionMappings] = useState<Record<string, string>>({})
  const [saving, setSaving] = useState(false)
  const [refreshing, setRefreshing] = useState(false)
  const refreshSequence = useRef(0)
  const [managerCandidates, setManagerCandidates] = useState<DepartmentManagerCandidate[]>([])
  const [managerCandidatesLoading, setManagerCandidatesLoading] = useState(false)
  const [managerCandidatesMessage, setManagerCandidatesMessage] = useState<string>()
  const [departmentForm] = Form.useForm()
  const [moveForm] = Form.useForm()
  const [mergeForm] = Form.useForm()
  const sourceNodes = nodes ?? treeQuery.state.data?.nodes ?? []
  const departments = useMemo(() => flatten(departmentNodes ?? departmentsQuery.state.data ?? []), [departmentNodes, departmentsQuery.state.data])
  const ready = treeQuery.state.status === 'success' && departmentsQuery.state.status === 'success'
  const pageStatus: RemoteStatus = [treeQuery.state.status, departmentsQuery.state.status].some((status) => status === 'idle' || status === 'loading') ? 'loading' : !ready ? (treeQuery.state.status !== 'success' ? treeQuery.state.status : departmentsQuery.state.status) : 'success'
  const pageMessage = treeQuery.state.status !== 'success' ? treeQuery.state.message : departmentsQuery.state.message
  const isDepartmentSelected = selected?.nodeType === 'DEPARTMENT'
  const requestedDepartmentId = searchParams.get('departmentId')
  const departmentOptions = departments.map((item) => ({ value: item.id, label: `${item.path} (${item.code})` }))
  const activeOrganizationVersion = organizationVersion ?? treeQuery.state.data?.dataVersion

  const closeLinkedDepartment = () => {
    if (!searchParams.has('departmentId')) return
    const next = new URLSearchParams(searchParams)
    next.delete('departmentId')
    setSearchParams(next, { replace: true })
  }

  useEffect(() => {
    if (!requestedDepartmentId) return
    if (!/^\d{1,20}$/.test(requestedDepartmentId) || requestedDepartmentId === '0') {
      message.error('部门详情链接无效')
      closeLinkedDepartment()
      return
    }
    let disposed = false
    let closeModal: (() => void) | undefined
    organizationApi.department(requestedDepartmentId)
      .then((department) => {
        if (disposed) return
        const modal = Modal.info({
          title: '部门详情',
          width: 520,
          content: <Descriptions bordered size="small" column={1} items={[
            { key: 'name', label: '部门名称', children: department.name },
            { key: 'code', label: '部门编码', children: department.code },
            { key: 'parent', label: '上级部门', children: department.parentName ?? '--' },
            { key: 'manager', label: '负责人', children: department.managerName ?? '--' },
            { key: 'count', label: '员工数', children: department.employeeCount },
            { key: 'description', label: '说明', children: department.description ?? '--' },
          ]} />,
          onOk: closeLinkedDepartment,
        })
        closeModal = modal.destroy
      })
      .catch((error) => { if (!disposed) message.error(error instanceof Error ? error.message : '无法读取部门详情') })
    return () => { disposed = true; closeModal?.() }
  }, [requestedDepartmentId])

  const reload = async () => {
    if (refreshing) return;
    const refreshId = ++refreshSequence.current;
    setRefreshing(true);
    const previousNodes = sourceNodes;
    const requestedExpanded = new Set(expandedKeys.map(String));
    const previousSelectedId = selected?.nodeId;
    try {
      const [tree, departmentTree] = await Promise.all([
        organizationApi.tree(),
        organizationApi.departments(),
      ]);
      let restored = tree.nodes;
      const previousById = new Map(
        flattenNodes(previousNodes).map((node) => [node.nodeId, node]),
      );
      const orderedExpanded = [...requestedExpanded]
        .map((nodeId) => previousById.get(nodeId))
        .filter((node): node is OrganizationNode =>
          Boolean(node && node.nodeType === "DEPARTMENT" && node.hasChildren),
        )
        .sort(
          (left, right) =>
            (left.parentNodeId ? 1 : 0) - (right.parentNodeId ? 1 : 0),
        );
      const restoredKeys: string[] = [];
      for (const previous of orderedExpanded) {
        const current = flattenNodes(restored).find(
          (node) => node.nodeId === previous.nodeId,
        );
        if (
          !current ||
          current.nodeType !== "DEPARTMENT" ||
          !current.hasChildren
        )
          continue;
        const children = await organizationApi.children(current.nodeId);
        restored = replaceChildren(restored, current.nodeId, children.records);
        restoredKeys.push(current.nodeId);
      }
      if (refreshId !== refreshSequence.current) return;
      setNodes(restored);
      setDepartmentNodes(departmentTree);
      setOrganizationVersion(tree.dataVersion);
      setExpandedKeys(restoredKeys);
      setLoadedKeys(restoredKeys);
      setSelected(
        previousSelectedId
          ? flattenNodes(restored).find(
              (node) => node.nodeId === previousSelectedId,
            )
          : undefined,
      );
    } catch (error) {
      message.error(error instanceof Error ? error.message : "刷新组织树失败");
    } finally {
      if (refreshId === refreshSequence.current) setRefreshing(false);
    }
  };

  const openDrawer = (type: "create" | "edit" | "manager" | "move") => {
    departmentForm.resetFields();
    moveForm.resetFields();
    setDrawer(type);
    if (type === "create")
      departmentForm.setFieldsValue({
        parentId: isDepartmentSelected ? selected.businessId : undefined,
        sortOrder: 0,
      });
    if (type === "edit" && selected)
      departmentForm.setFieldsValue({
        name: selected.name,
        sortOrder: selected.sortOrder ?? 0,
      });
    if (type === "manager" && selected) {
      departmentForm.setFieldsValue({
        managerId: selected.managerEmployeeId ?? undefined,
      });
      setManagerCandidates([]);
      setManagerCandidatesMessage(undefined);
      setManagerCandidatesLoading(true);
      organizationApi
        .managerCandidates(selected.businessId)
        .then(setManagerCandidates)
        .catch((error) =>
          setManagerCandidatesMessage(
            error instanceof Error ? error.message : "负责人候选加载失败",
          ),
        )
        .finally(() => setManagerCandidatesLoading(false));
    }
    if (type === "move")
      moveForm.setFieldsValue({
        targetParentDepartmentId: undefined,
        sortOrder: selected?.sortOrder ?? 0,
      });
  };
  const saveDepartment = async () => {
    try {
      const values = await (
        drawer === "move" ? moveForm : departmentForm
      ).validateFields();
      setSaving(true);
      if (drawer === "create") await organizationApi.createDepartment(values);
      if (drawer === "edit" && selected)
        await organizationApi.updateDepartment(selected.businessId, values);
      if (drawer === "manager" && selected)
        await organizationApi.setDepartmentManager(
          selected.businessId,
          values.managerId,
        );
      if (drawer === "move" && selected) {
        const currentDepartment = departments.find(
          (item) => item.id === selected.businessId,
        );
        const targetParentDepartmentId =
          values.targetParentDepartmentId ?? null;
        const currentParentDepartmentId = currentDepartment?.parentId ?? null;
        if (targetParentDepartmentId === currentParentDepartmentId) {
          message.info("目标上级部门未发生变化");
          return;
        }
        if (!activeOrganizationVersion)
          throw new Error("组织快照尚未加载完成，请刷新后重试");
        await organizationApi.moveDepartment(selected.businessId, {
          targetParentDepartmentId,
          sortOrder: values.sortOrder,
          version: activeOrganizationVersion,
        });
      }
      message.success("组织架构已更新");
      setDrawer(undefined);
      await reload();
    } catch (error) {
      message.error(error instanceof Error ? error.message : "保存失败");
    } finally {
      setSaving(false);
    }
  };
  const loadChildren = async (node: OrganizationChartNodeData) => {
    const current = flattenNodes(sourceNodes).find(
      (item) => item.nodeId === String(node.key),
    );
    if (!current || current.nodeType !== "DEPARTMENT" || !current.hasChildren)
      return;
    try {
      const children = await organizationApi.children(current.nodeId);
      setNodes((value) =>
        replaceChildren(value ?? sourceNodes, current.nodeId, children.records),
      );
    } catch (error) {
      message.error(error instanceof Error ? error.message : "加载子节点失败");
    }
  };
  const remove = async () => {
    if (!isDepartmentSelected || !selected) return;
    try {
      await organizationApi.deleteDepartment(selected.businessId);
      message.success("部门已删除");
      await reload();
    } catch (error) {
      message.error(error instanceof Error ? error.message : "删除失败");
    }
  };
  const previewMerge = async () => {
    if (!selected) return;
    try {
      const result = await organizationApi.previewMerge(
        selected.businessId,
        (await mergeForm.validateFields()).targetId,
      );
      const positions = await organizationApi.positions({
        departmentId: result.targetDept.id,
      });
      setPreview(result);
      setMergePositions(positions);
      setEmployeePositionMappings({});
    } catch (error) {
      message.error(error instanceof Error ? error.message : "无法预检合并");
    }
  };
  const confirmMerge = async () => {
    if (!selected || !preview) return;
    const mappings = preview.affectedEmployees.map((employee) => ({
      employeeId: employee.employeeId,
      targetPositionId: employeePositionMappings[employee.employeeId],
    }));
    if (mappings.some((mapping) => !mapping.targetPositionId)) {
      message.warning("请为每位员工选择目标部门职位");
      return;
    }
    setSaving(true);
    setSaving(true);
    try {
      await organizationApi.merge(
        selected.businessId,
        preview.targetDept.id,
        mappings as Array<{ employeeId: string; targetPositionId: string }>,
      );
      message.success("部门已合并");
      setMergeOpen(false);
      setPreview(undefined);
      setMergePositions([]);
      setEmployeePositionMappings({});
      await reload();
    } catch (error) {
      message.error(error instanceof Error ? error.message : "部门合并失败");
    } finally {
      setSaving(false);
    }
  };

  return (
    <OrganizationShell
      title="组织架构"
      description="部门层级和成员节点以服务端组织快照为准。"
      extra={
        <Button icon={<ReloadOutlined />} onClick={reload}>
          刷新组织树
        </Button>
      }
    >
      <section className="organization-workspace">
        <OrganizationState
          status={pageStatus}
          message={pageMessage}
          onRetry={reload}
        >
          <div className="organization-toolbar">
            <Space wrap>
              <Button
                type="primary"
                icon={<PlusOutlined />}
                disabled={!ready || !canManageDepartments}
                onClick={() => openDrawer("create")}
              >
                新增部门
              </Button>
              <Button
                icon={<EditOutlined />}
                disabled={
                  !ready || !canManageDepartments || !isDepartmentSelected
                }
                onClick={() => openDrawer("edit")}
              >
                编辑
              </Button>
              <Button
                icon={<UserSwitchOutlined />}
                disabled={
                  !ready || !canManageDepartments || !isDepartmentSelected
                }
                onClick={() => openDrawer("manager")}
              >
                设置负责人
              </Button>
              <Button
                icon={<RetweetOutlined />}
                disabled={
                  !ready || !canMoveDepartments || !isDepartmentSelected
                }
                onClick={() => openDrawer("move")}
              >
                移动
              </Button>
              <Button
                icon={<MergeCellsOutlined />}
                disabled={
                  !ready || !canMergeDepartments || !isDepartmentSelected
                }
                onClick={() => {
                  mergeForm.resetFields();
                  setPreview(undefined);
                  setMergePositions([]);
                  setEmployeePositionMappings({});
                  setMergeOpen(true);
                }}
              >
                合并
              </Button>
              <Popconfirm title="确认删除当前部门？" onConfirm={remove}>
                <Button
                  danger
                  icon={<DeleteOutlined />}
                  disabled={
                    !ready || !canManageDepartments || !isDepartmentSelected
                  }
                >
                  删除
                </Button>
              </Popconfirm>
            </Space>
            <div style={{ display: 'flex', justifyContent: 'flex-end', alignItems: 'center', gap: 16, flexShrink: 0 }}>
              <span className="organization-field-note" style={{ maxWidth: 200, overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }}>
                {selected
                  ? `已选择：${selected.name}`
                  : "选择一个部门节点以维护"}
              </span>
              <Radio.Group
                options={[
                  { label: '列表视图', value: 'list' },
                  { label: '族谱画布', value: 'chart' }
                ]}
                value={viewMode}
                onChange={(e) => {
                  setViewMode(e.target.value)
                  localStorage.setItem('flowora_org_tree_view', e.target.value)
                }}
                optionType="button"
                buttonStyle="solid"
              />
            </div>
          </div>
          {viewMode === 'chart' ? (
            <div style={{ height: 600, marginTop: 12 }}>
              <OrganizationChart
                nodes={sourceNodes.map(toNode)}
                selectedKeys={selected ? [selected.nodeId] : []}
                expandedKeys={expandedKeys.map(String)}
                onExpand={(keys) => {
                  setExpandedKeys(keys);
                  setLoadedKeys([...new Set([...loadedKeys.map(String), ...keys])]);
                }}
                onSelect={(keys) =>
                  setSelected(
                    flattenNodes(sourceNodes).find(
                      (item) => item.nodeId === keys[0]
                    )
                  )
                }
                loadData={loadChildren}
              />
            </div>
          ) : (
            <Tree
              showLine
              blockNode
              treeData={sourceNodes.map(toNode)}
              selectedKeys={selected ? [selected.nodeId] : []}
              expandedKeys={expandedKeys}
              loadedKeys={loadedKeys}
              onExpand={setExpandedKeys}
              onLoad={setLoadedKeys}
              onSelect={(_, info) =>
                setSelected(
                  flattenNodes(sourceNodes).find(
                    (item) => item.nodeId === String(info.node.key),
                  ),
                )
              }
              loadData={loadChildren}
            />
          )}
        </OrganizationState>
      </section>
      <Drawer
        title={
          drawer === "create"
            ? "新增部门"
            : drawer === "manager"
              ? "设置部门负责人"
              : drawer === "move"
                ? "移动部门"
                : "编辑部门"
        }
        width={520}
        open={Boolean(drawer)}
        onClose={() => {
          departmentForm.resetFields();
          moveForm.resetFields();
          setDrawer(undefined);
        }}
        extra={
          <Button type="primary" loading={saving} onClick={saveDepartment}>
            保存
          </Button>
        }
      >
        {drawer === "move" ? (
          <Form form={moveForm} layout="vertical">
            <Form.Item name="targetParentDepartmentId" label="目标上级部门">
              <Select
                allowClear
                showSearch
                optionFilterProp="label"
                options={departmentOptions.filter(
                  (item) => item.value !== selected?.businessId,
                )}
              />
            </Form.Item>
            <Form.Item
              name="sortOrder"
              label="排序值"
              rules={[{ required: true }]}
            >
              <InputNumber min={0} max={1000000} />
            </Form.Item>
          </Form>
        ) : (
          <Form form={departmentForm} layout="vertical">
            {drawer !== "manager" && (
              <Form.Item
                name="name"
                label="部门名称"
                rules={[{ required: true, max: 64 }]}
              >
                <Input />
              </Form.Item>
            )}
            {drawer === "create" && (
              <>
                <Form.Item label="部门编码">
                  <Input disabled value="保存后由系统自动生成" />
                </Form.Item>
                <Form.Item name="parentId" label="上级部门">
                  <Select
                    allowClear
                    showSearch
                    optionFilterProp="label"
                    options={departmentOptions}
                  />
                </Form.Item>
              </>
            )}
            {drawer === "manager" && (
              <>
                <Form.Item
                  name="managerId"
                  label="部门负责人"
                  extra="请先将员工调入本部门后再设置负责人；清空选择可移除负责人。"
                >
                  <Select
                    allowClear
                    loading={managerCandidatesLoading}
                    options={managerCandidates.map((item) => ({
                      value: item.employeeId,
                      label: `${item.name} (${item.employeeNo})${item.positionName ? ` - ${item.positionName}` : ""}`,
                    }))}
                  />
                </Form.Item>
                {managerCandidatesMessage && (
                  <Alert
                    type="warning"
                    showIcon
                    message="负责人候选加载失败"
                    description={managerCandidatesMessage}
                  />
                )}
              </>
            )}
            {drawer !== "manager" && (
              <>
                <Form.Item
                  name="sortOrder"
                  label="排序值"
                  rules={[{ required: true }]}
                >
                  <InputNumber min={0} max={1000000} />
                </Form.Item>
                <Form.Item name="description" label="说明">
                  <Input.TextArea rows={4} maxLength={256} />
                </Form.Item>
              </>
            )}
          </Form>
        )}
      </Drawer>
      <Modal
        title="合并部门"
        open={mergeOpen}
        onCancel={() => {
          setMergeOpen(false);
          setPreview(undefined);
          setMergePositions([]);
          setEmployeePositionMappings({});
        }}
        onOk={preview ? confirmMerge : previewMerge}
        confirmLoading={saving}
        okText={preview ? "确认合并" : "预检合并"}
      >
        <Form form={mergeForm} layout="vertical">
          <Form.Item label="源部门">
            <Input disabled value={selected?.name} />
          </Form.Item>
          <Form.Item
            name="targetId"
            label="目标部门"
            rules={[{ required: true, message: "请选择目标部门" }]}
          >
            <Select
              showSearch
              optionFilterProp="label"
              options={departmentOptions.filter(
                (item) => item.value !== selected?.businessId,
              )}
            />
          </Form.Item>
        </Form>
        {preview && (
          <>
            <Alert
              type="warning"
              showIcon
              message={`将迁移 ${preview.affectedEmployeeCount} 名直属员工和 ${preview.childDeptCount} 个子部门`}
              description={
                preview.warnings.join("；") ||
                `目标部门：${preview.targetDept.name}`
              }
            />
            {preview.affectedEmployees.length > 0 && (
              <div className="organization-merge-position-mappings">
                <p>请为每位直属员工选择目标部门的职位：</p>
                {preview.affectedEmployees.map((employee) => (
                  <Form.Item
                    key={employee.employeeId}
                    label={`${employee.name}（${employee.employeeNo}）${employee.sourcePositionName ? ` · 原职位：${employee.sourcePositionName}` : ""}${employee.jobLevel ? ` · ${employee.jobLevel}` : ""}`}
                    required
                  >
                    <Select
                      value={employeePositionMappings[employee.employeeId]}
                      placeholder="请选择目标职位"
                      showSearch
                      optionFilterProp="label"
                      options={mergePositions.filter((position) => isJobLevelCompatible(employee.jobLevel, position)).map((position) => ({
                        value: position.id,
                        label: position.name,
                      }))}
                      onChange={(value) =>
                        setEmployeePositionMappings((current) => ({
                          ...current,
                          [employee.employeeId]: value,
                        }))
                      }
                    />
                  </Form.Item>
                ))}
              </div>
            )}
          </>
        )}
      </Modal>
    </OrganizationShell>
  );
}

import { Alert } from 'antd'
import type { ReactNode } from 'react'
import { Navigate, Route, Routes } from 'react-router-dom'
import SalaryOverviewPage from './SalaryOverviewPage'
import SalaryAccountsPage from './SalaryAccountsPage'
import SalaryItemsPage from './SalaryItemsPage'
import SalaryBatchesPage from './SalaryBatchesPage'
import SalaryBatchDetailPage from './SalaryBatchDetailPage'
import '../styles/salary.css'
import { useAuthStore } from '../../auth/store'
import { SalaryShell } from '../components/SalaryShell'
import { hasAnySalaryPermission, salaryPermissions } from '../permissions'
import { AmountPrivacyProvider } from '../components/AmountPrivacy'

function PermissionRoute({ anyOf, children }: { anyOf: readonly string[]; children: ReactNode }) {
  const permissions = useAuthStore((state) => state.permissions)
  if (hasAnySalaryPermission(permissions, anyOf)) return children
  return <SalaryShell title="无权访问" description="该薪资二级页面未授予当前账号。权限为空或不匹配时，页面会按安全默认拒绝访问。">
    <Alert showIcon type="warning" message="缺少页面权限" description="请联系权限负责人分配对应权限，执行新迁移并重新登录后再访问。" />
  </SalaryShell>
}

export default function SalaryPage() {
  return <AmountPrivacyProvider><Routes>
    <Route index element={<SalaryOverviewPage />} />
    <Route path="accounts" element={<PermissionRoute anyOf={salaryPermissions.accountManage}><SalaryAccountsPage /></PermissionRoute>} />
    <Route path="accounts/:accountId/items" element={<PermissionRoute anyOf={salaryPermissions.itemManage}><SalaryItemsPage /></PermissionRoute>} />
    <Route path="batches" element={<PermissionRoute anyOf={salaryPermissions.batchList}><SalaryBatchesPage /></PermissionRoute>} />
    <Route path="batches/:batchId" element={<PermissionRoute anyOf={salaryPermissions.batchDetails}><SalaryBatchDetailPage /></PermissionRoute>} />
    <Route path="*" element={<Navigate to="/salary" replace />} />
  </Routes></AmountPrivacyProvider>
}

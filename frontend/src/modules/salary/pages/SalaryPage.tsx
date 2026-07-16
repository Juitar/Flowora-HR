import { Navigate, Route, Routes } from 'react-router-dom'
import SalaryOverviewPage from './SalaryOverviewPage'
import SalaryAccountsPage from './SalaryAccountsPage'
import SalaryItemsPage from './SalaryItemsPage'
import SalaryBatchesPage from './SalaryBatchesPage'
import SalaryBatchDetailPage from './SalaryBatchDetailPage'
import { AccessGuard } from '../../../shared/components/AccessGuard'
import '../styles/salary.css'

export default function SalaryPage() {
  return <Routes>
    <Route index element={<SalaryOverviewPage />} />
    <Route path="accounts" element={<AccessGuard anyOf={['salary:account:manage']}><SalaryAccountsPage /></AccessGuard>} />
    <Route path="accounts/:accountId/items" element={<AccessGuard anyOf={['salary:item:manage']}><SalaryItemsPage /></AccessGuard>} />
    <Route path="batches" element={<AccessGuard anyOf={['salary:batch:create', 'salary:batch:calculate', 'salary:batch:submit', 'salary:batch:audit']}><SalaryBatchesPage /></AccessGuard>} />
    <Route path="batches/:batchId" element={<AccessGuard anyOf={['salary:batch:create', 'salary:batch:calculate', 'salary:batch:submit', 'salary:batch:audit']}><SalaryBatchDetailPage /></AccessGuard>} />
    <Route path="*" element={<Navigate to="/salary" replace />} />
  </Routes>
}

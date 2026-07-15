import { Navigate, Route, Routes } from 'react-router-dom'
import SalaryOverviewPage from './SalaryOverviewPage'
import SalaryAccountsPage from './SalaryAccountsPage'
import SalaryItemsPage from './SalaryItemsPage'
import SalaryBatchesPage from './SalaryBatchesPage'
import SalaryBatchDetailPage from './SalaryBatchDetailPage'
import '../styles/salary.css'

export default function SalaryPage() {
  return <Routes>
    <Route index element={<SalaryOverviewPage />} />
    <Route path="accounts" element={<SalaryAccountsPage />} />
    <Route path="accounts/:accountId/items" element={<SalaryItemsPage />} />
    <Route path="batches" element={<SalaryBatchesPage />} />
    <Route path="batches/:batchId" element={<SalaryBatchDetailPage />} />
    <Route path="*" element={<Navigate to="/salary" replace />} />
  </Routes>
}

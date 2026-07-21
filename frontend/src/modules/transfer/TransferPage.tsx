import { Navigate, Route, Routes } from 'react-router-dom'
import type { ReactNode } from 'react'
import './transfer.css'
import TransferOverviewPage from './pages/TransferOverviewPage'
import TransferDetailPage from './pages/TransferDetailPage'
import { JobTransferFormPage, OnboardingFormPage, RegularizationFormPage, ResignationFormPage } from './pages/TransferForms'
import OnboardingImportPage from './pages/OnboardingImportPage'
import { useAuthStore } from '../auth/store'

function PermissionRoute({ permission, children }: { permission: string; children: ReactNode }) {
  const permissions = useAuthStore((state) => state.permissions)
  return permissions.includes(permission) ? children : <Navigate to="/hr/flows" replace />
}

export default function TransferPage() { return <Routes><Route index element={<TransferOverviewPage />} /><Route path="onboarding/new" element={<PermissionRoute permission="emp-flow:onboarding:create"><OnboardingFormPage /></PermissionRoute>} /><Route path="onboarding/import" element={<PermissionRoute permission="emp-flow:onboarding:create"><OnboardingImportPage /></PermissionRoute>} /><Route path="regularization/new" element={<PermissionRoute permission="emp-flow:regularization:create"><RegularizationFormPage /></PermissionRoute>} /><Route path="transfer/new" element={<PermissionRoute permission="emp-flow:job-transfer:create"><JobTransferFormPage /></PermissionRoute>} /><Route path="resignation/new" element={<PermissionRoute permission="emp-flow:resignation:create"><ResignationFormPage /></PermissionRoute>} /><Route path=":processId" element={<TransferDetailPage />} /><Route path="*" element={<Navigate to="/hr/flows" replace />} /></Routes> }

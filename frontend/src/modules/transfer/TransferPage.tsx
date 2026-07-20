import { Navigate, Route, Routes } from 'react-router-dom'
import './transfer.css'
import TransferOverviewPage from './pages/TransferOverviewPage'
import TransferDetailPage from './pages/TransferDetailPage'
import { JobTransferFormPage, OnboardingFormPage, RegularizationFormPage, ResignationFormPage } from './pages/TransferForms'
import OnboardingImportPage from './pages/OnboardingImportPage'
export default function TransferPage() { return <Routes><Route index element={<TransferOverviewPage />} /><Route path="onboarding/new" element={<OnboardingFormPage />} /><Route path="onboarding/import" element={<OnboardingImportPage />} /><Route path="regularization/new" element={<RegularizationFormPage />} /><Route path="transfer/new" element={<JobTransferFormPage />} /><Route path="resignation/new" element={<ResignationFormPage />} /><Route path=":processId" element={<TransferDetailPage />} /><Route path="*" element={<Navigate to="/hr/flows" replace />} /></Routes> }

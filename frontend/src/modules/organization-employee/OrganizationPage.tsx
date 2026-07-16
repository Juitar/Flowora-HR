import { Navigate, Route, Routes } from 'react-router-dom'
import './organization.css'
import OrganizationHomePage from './pages/OrganizationHomePage'
import OrganizationTreePage from './pages/OrganizationTreePage'
import EmployeesPage from './pages/EmployeesPage'
import PositionsPage from './pages/PositionsPage'
export default function OrganizationPage() { return <Routes><Route index element={<OrganizationHomePage />} /><Route path="tree" element={<OrganizationTreePage />} /><Route path="employees" element={<EmployeesPage />} /><Route path="positions" element={<PositionsPage />} /><Route path="*" element={<Navigate to="/organization" replace />} /></Routes> }

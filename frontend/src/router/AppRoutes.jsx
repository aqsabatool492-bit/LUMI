import { Navigate, Route, Routes } from 'react-router-dom';
import ProtectedRoute from './ProtectedRoute';
import AdminRoute from './AdminRoute';
import PublicOnlyRoute from './PublicOnlyRoute';
import UserLayout from '../layouts/UserLayout';
import AdminLayout from '../layouts/AdminLayout';
import LoginPage from '../pages/auth/LoginPage';
import RegisterPage from '../pages/auth/RegisterPage';
import ForgotPasswordPage from '../pages/auth/ForgotPasswordPage';
import ResetPasswordPage from '../pages/auth/ResetPasswordPage';
import DashboardPage from '../pages/user/DashboardPage';
import AssistantPage from '../pages/user/AssistantPage';
import ServicesPage from '../pages/user/ServicesPage';
import TicketsPage from '../pages/user/TicketsPage';
import HistoryPage from '../pages/user/HistoryPage';
import FeedbackPage from '../pages/user/FeedbackPage';
import ProfilePage from '../pages/user/ProfilePage';
import AdminAnalyticsPage from '../pages/admin/AdminAnalyticsPage';
import AdminUsersPage from '../pages/admin/AdminUsersPage';
import AdminContentPage from '../pages/admin/AdminContentPage';
import AdminDialogflowPage from '../pages/admin/AdminDialogflowPage';
import AdminTicketsPage from '../pages/admin/AdminTicketsPage';
import AdminReportsPage from '../pages/admin/AdminReportsPage';
import NotFoundPage from '../pages/NotFoundPage';

export default function AppRoutes() {
  return (
    <Routes>
      <Route element={<PublicOnlyRoute />}>
        <Route path="/login" element={<LoginPage />} />
        <Route path="/register" element={<RegisterPage />} />
        <Route path="/forgot-password" element={<ForgotPasswordPage />} />
        <Route path="/reset-password" element={<ResetPasswordPage />} />
      </Route>

      <Route element={<ProtectedRoute />}>
        <Route path="/app" element={<UserLayout />}>
          <Route index element={<DashboardPage />} />
          <Route path="assistant" element={<AssistantPage />} />
          <Route path="services" element={<ServicesPage />} />
          <Route path="tickets" element={<TicketsPage />} />
          <Route path="history" element={<HistoryPage />} />
          <Route path="feedback" element={<FeedbackPage />} />
          <Route path="profile" element={<ProfilePage />} />
        </Route>

        <Route element={<AdminRoute />}>
          <Route path="/admin" element={<AdminLayout />}>
            <Route index element={<AdminAnalyticsPage />} />
            <Route path="users" element={<AdminUsersPage />} />
            <Route path="content" element={<AdminContentPage />} />
            <Route path="dialogflow" element={<AdminDialogflowPage />} />
            <Route path="tickets" element={<AdminTicketsPage />} />
            <Route path="reports" element={<AdminReportsPage />} />
          </Route>
        </Route>
      </Route>

      <Route path="/" element={<Navigate to="/app" replace />} />
      <Route path="*" element={<NotFoundPage />} />
    </Routes>
  );
}

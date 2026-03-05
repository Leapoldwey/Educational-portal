import { Routes, Route, Navigate } from 'react-router-dom'
import { useAuth } from '@/modules/auth/api/useAuth';
import { MainLayout } from '@/shared/layouts/MainLayout'
import { ProtectedRoute } from '@/shared/routes/ProtectedRoute'
import { AdminRoute } from '@/shared/routes/AdminRoute'
import { HomePage } from '@/shared/pages/HomePage'
import { LoginPage } from '@/modules/auth/pages/LoginPage'
import { RegisterPage } from '@/modules/auth/pages/RegisterPage'
import { TutorsPage } from '@/modules/tutor/pages/TutorsPage'
import { TutorPage } from '@/modules/tutor/pages/TutorPage'
import { SubjectsPage } from '@/modules/tutor/pages/SubjectsPage'
import { UserProfile } from '@/modules/auth/pages/UserProfile'
import { ProfileCreatePage } from '@/modules/auth/pages/ProfileCreatePage'
import { BookingsPage } from '@/modules/schedule/pages/BookingsPage'
import { SchedulePage } from '@/modules/schedule/pages/SchedulePage'
import { ChatPage } from '@/modules/chat/pages/ChatPage'
import { ChatConversationPage } from '@/modules/chat/pages/ChatConversationPage'
import { AdminPanel } from '@/modules/auth/pages/AdminPanel'
import { UserDetailPage } from '@/modules/auth/pages/UserDetailPage'
import { CreateUserPage } from '@/modules/auth/pages/CreateUserPage'
import { EditUserPage } from '@/modules/auth/pages/EditUserPage'
import { RoleCreatePage } from '@/modules/auth/pages/RoleCreatePage'
import { RoleEditPage } from '@/modules/auth/pages/RoleEditPage'
import { AdminSubjectsPage } from '@/modules/auth/pages/AdminSubjectsPage'
import { AdminStudentsPage } from '@/modules/auth/pages/AdminStudentsPage'
import { StudentDetailPage } from '@/modules/auth/pages/StudentDetailPage'

function App() {
  const { isAuthenticated, isLoading } = useAuth()

  if (isLoading) {
    return (
      <div className="min-h-screen flex items-center justify-center">
        <span className="text-gray-500">Загрузка...</span>
      </div>
    )
  }

  return (
    <Routes>
      <Route element={<MainLayout />}>
        <Route path="/" element={<HomePage />} />
        <Route path="/tutors" element={<TutorsPage />} />
        <Route path="/subjects" element={<SubjectsPage />} />
        <Route path="/tutors/:id" element={<TutorPage />} />
        <Route
          path="/login"
          element={
            isAuthenticated ? <Navigate to="/profile" replace /> : <LoginPage />
          }
        />
        <Route
          path="/register"
          element={
            isAuthenticated ? <Navigate to="/profile" replace /> : <RegisterPage />
          }
        />
        <Route path="/profile" element={
          <ProtectedRoute>
              <UserProfile />
          </ProtectedRoute>
        } />
        <Route path="/profile/create" element={
          <ProtectedRoute>
              <ProfileCreatePage />
          </ProtectedRoute>
        } />
        <Route
          path="/bookings"
          element={
            <ProtectedRoute>
              <BookingsPage />
            </ProtectedRoute>
          }
        />
        <Route
          path="/schedule"
          element={
            <ProtectedRoute>
              <SchedulePage />
            </ProtectedRoute>
          }
        />
        <Route
          path="/chat"
          element={
            <ProtectedRoute>
              <ChatPage />
            </ProtectedRoute>
          }
        />
        <Route
          path="/chat/:id"
          element={
            <ProtectedRoute>
              <ChatConversationPage />
            </ProtectedRoute>
          }

        />
         <Route path="/admin" element={
          <AdminRoute>
            <AdminPanel />
          </AdminRoute>
        } />

        <Route path="/admin/users" element={
          <AdminRoute>
              <AdminPanel />
          </AdminRoute>
        } /> 
        
        <Route path="/admin/users/create" element={
          <AdminRoute>
              <CreateUserPage />
          </AdminRoute>
        } /> 

        <Route path="/admin/users/:id" element={
          <AdminRoute>
              <UserDetailPage />
          </AdminRoute>
        } /> 

        <Route path="/admin/users/:id/edit" element={
          <AdminRoute>
              <EditUserPage />
          </AdminRoute>
        } /> 

        <Route path="/admin/roles" element={
          <AdminRoute requireSuperAdmin>
              <AdminPanel />
          </AdminRoute>
        } /> 

        <Route path="/admin/roles/create" element={
          <AdminRoute requireSuperAdmin>
              <RoleCreatePage />
          </AdminRoute>
        } /> 

        <Route path="/admin/roles/:id" element={
          <AdminRoute requireSuperAdmin>
              <RoleEditPage />
          </AdminRoute>
        } />
        <Route path="/admin/subjects" element={
          <AdminRoute requireSuperAdmin>
            <AdminSubjectsPage />
          </AdminRoute>
        } />
        <Route path="/admin/students" element={
          <AdminRoute>
            <AdminStudentsPage />
          </AdminRoute>
        } />
        <Route path="/admin/students/:id" element={
          <AdminRoute>
            <StudentDetailPage />
          </AdminRoute>
        } />
      </Route>
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  )
}

export default App

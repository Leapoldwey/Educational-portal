import { Outlet, useLocation } from 'react-router-dom'
import { Header } from '@/shared/components/Header'
import { Footer } from '@/shared/components/Footer'

export function MainLayout() {
  const location = useLocation()
  const isChatPage = location.pathname.startsWith('/chat')
  return (
    <div className="relative min-h-screen flex flex-col bg-white overflow-x-hidden">
      <Header />
      <main className={`relative flex-1 container mx-auto px-4 ${isChatPage ? 'py-3 overflow-hidden' : 'py-6'}`}>
        <Outlet />
      </main>
      {!isChatPage && <Footer />}
    </div>
  )
}

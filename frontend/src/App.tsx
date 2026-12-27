import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom'
import { DeskProvider, Shell, ToastStack } from './desk'
import { DashboardPage, NewOrderPage, OrdersPage, TrackPage } from './pages'

export default function App() {
  return (
    <BrowserRouter>
      <DeskProvider>
        <Routes>
          <Route element={<Shell />}>
            <Route index element={<Navigate to="/dashboard" replace />} />
            <Route path="/dashboard" element={<DashboardPage />} />
            <Route path="/orders" element={<OrdersPage />} />
            <Route path="/new" element={<NewOrderPage />} />
            <Route path="/orders/:orderId" element={<TrackPage />} />
          </Route>
        </Routes>
        <ToastStack />
      </DeskProvider>
    </BrowserRouter>
  )
}

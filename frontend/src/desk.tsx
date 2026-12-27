import { createContext, useCallback, useContext, useMemo, useState, type ReactNode } from 'react'
import { NavLink, Outlet } from 'react-router-dom'

interface Toast {
  id: number
  tone: 'success' | 'error' | 'info'
  text: string
}

interface DeskState {
  orderId: string | null
  remember: (orderId: string) => void
  toasts: Toast[]
  notify: (tone: Toast['tone'], text: string) => void
  dismiss: (id: number) => void
}

const DeskContext = createContext<DeskState | null>(null)

export function useDesk(): DeskState {
  const value = useContext(DeskContext)
  if (!value) {
    throw new Error('Order desk is missing')
  }
  return value
}

export function DeskProvider({ children }: { children: ReactNode }) {
  const [orderId, setOrderId] = useState<string | null>(sessionStorage.getItem('shopstream-order'))
  const [toasts, setToasts] = useState<Toast[]>([])

  const dismiss = useCallback((id: number) => {
    setToasts((current) => current.filter((toast) => toast.id !== id))
  }, [])

  const notify = useCallback((tone: Toast['tone'], text: string) => {
    const id = Date.now() + Math.random()
    setToasts((current) => [...current, { id, tone, text }])
    window.setTimeout(() => dismiss(id), 4600)
  }, [dismiss])

  const remember = useCallback((nextOrderId: string) => {
    sessionStorage.setItem('shopstream-order', nextOrderId)
    setOrderId(nextOrderId)
  }, [])

  const value = useMemo(
    () => ({ orderId, remember, toasts, notify, dismiss }),
    [orderId, remember, toasts, notify, dismiss],
  )

  return (
    <DeskContext.Provider value={value}>
      {children}
    </DeskContext.Provider>
  )
}

export function Shell() {
  const desk = useDesk()
  return (
    <div className="app">
      <aside>
        <div className="brand">
          <p className="eyebrow">Orders</p>
          <strong>ShopStream</strong>
        </div>
        <nav>
          <NavLink to="/dashboard" className={({ isActive }) => isActive ? 'active' : ''}>Dashboard</NavLink>
          <NavLink to="/orders" className={({ isActive }) => isActive ? 'active' : ''}>Orders</NavLink>
          <NavLink to="/new" className={({ isActive }) => isActive ? 'active' : ''}>New order</NavLink>
          {desk.orderId && (
            <NavLink to={`/orders/${desk.orderId}`} className={({ isActive }) => isActive ? 'active' : ''}>Current order</NavLink>
          )}
        </nav>
      </aside>
      <main>
        <Outlet />
      </main>
    </div>
  )
}

export function ToastStack() {
  const desk = useDesk()
  return (
    <div className="toasts" aria-live="polite">
      {desk.toasts.map((toast) => (
        <button key={toast.id} type="button" className={`toast ${toast.tone}`} onClick={() => desk.dismiss(toast.id)}>
          {toast.text}
        </button>
      ))}
    </div>
  )
}

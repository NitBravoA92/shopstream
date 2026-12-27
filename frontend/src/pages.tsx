import { useEffect, useRef, useState } from 'react'
import { useNavigate, useParams } from 'react-router-dom'
import { getNotice, getOrder, listOrders, loadCatalog, loadDashboard, loadStages, placeOrder, type CatalogItem, type CodedLabel, type Notice, type Order, type OrderSummary } from './api'
import { Badge } from './badge'
import { useDesk } from './desk'

export function NewOrderPage() {
  const desk = useDesk()
  const notify = desk.notify
  const navigate = useNavigate()
  const [catalog, setCatalog] = useState<CatalogItem[]>([])
  const [sku, setSku] = useState('')
  const [quantity, setQuantity] = useState('1')
  const [unitPrice, setUnitPrice] = useState('10.00')

  useEffect(() => {
    void loadCatalog().then((items) => {
      setCatalog(items)
      setSku((current) => current || items[0]?.sku || '')
    }).catch((error: unknown) => {
      notify('error', error instanceof Error ? error.message : 'The catalog is not available.')
    })
  }, [notify])

  async function submit() {
    const unitPriceMinor = Math.round(Number(unitPrice) * 100)
    try {
      const placed = await placeOrder(sku, Number(quantity), unitPriceMinor)
      desk.remember(placed.orderId)
      notify('success', `The order is ${placed.statusLabel.toLowerCase()}.`)
      navigate(`/orders/${placed.orderId}`)
    } catch (error) {
      notify('error', error instanceof Error ? error.message : 'The order was not accepted.')
    }
  }

  return (
    <>
      <header className="page-head">
        <p className="eyebrow">Checkout</p>
        <h1>New order</h1>
      </header>
      <form className="card stack" onSubmit={(event) => { event.preventDefault(); void submit() }}>
        <label>Item
          <select value={sku} onChange={(event) => setSku(event.target.value)}>
            {catalog.map((item) => <option key={item.sku} value={item.sku}>{item.label}</option>)}
          </select>
        </label>
        <label>Quantity <input value={quantity} onChange={(event) => setQuantity(event.target.value)} /></label>
        <label>Unit price <input value={unitPrice} onChange={(event) => setUnitPrice(event.target.value)} /></label>
        <button type="submit">Place order</button>
      </form>
    </>
  )
}

export function TrackPage() {
  const notify = useDesk().notify
  const { orderId = '' } = useParams()
  const [order, setOrder] = useState<Order | null>(null)
  const [stages, setStages] = useState<CodedLabel[]>([])
  const [catalog, setCatalog] = useState<CatalogItem[]>([])
  const [notice, setNotice] = useState<Notice | null>(null)
  const announced = useRef('')
  const told = useRef(false)

  useEffect(() => {
    void loadStages().then(setStages).catch((error: unknown) => {
      notify('error', error instanceof Error ? error.message : 'The order stages are not available.')
    })
    void loadCatalog().then(setCatalog).catch(() => undefined)
  }, [notify])

  useEffect(() => {
    if (!orderId) {
      return
    }
    let stopped = false
    async function tick() {
      try {
        const next = await getOrder(orderId)
        if (!stopped) {
          setOrder(next)
        }
        return next.status
      } catch (error) {
        if (!stopped) {
          notify('error', error instanceof Error ? error.message : 'The order could not be read.')
        }
        return 'CANCELLED'
      }
    }
    void tick()
    const timer = window.setInterval(() => {
      void tick().then((status) => {
        if (status === 'CONFIRMED' || status === 'CANCELLED') {
          window.clearInterval(timer)
        }
      })
    }, 1000)
    return () => {
      stopped = true
      window.clearInterval(timer)
    }
  }, [notify, orderId])

  useEffect(() => {
    if (!order || order.status !== 'CONFIRMED') {
      return
    }
    const timer = window.setInterval(() => {
      void getNotice(order.orderId).then((found) => {
        if (found) {
          setNotice(found)
        }
      }).catch(() => undefined)
    }, 1000)
    return () => window.clearInterval(timer)
  }, [order])

  useEffect(() => {
    if (!order) {
      return
    }
    if ((order.status === 'CONFIRMED' || order.status === 'CANCELLED') && announced.current !== order.status) {
      announced.current = order.status
      notify(order.status === 'CONFIRMED' ? 'success' : 'error', `The order is ${order.statusLabel.toLowerCase()}.`)
    }
  }, [notify, order])

  useEffect(() => {
    if (notice && !told.current) {
      told.current = true
      notify('info', notice.message)
    }
  }, [notify, notice])

  if (!order) {
    return <p className="muted">Reading the order.</p>
  }

  const currentIndex = stages.findIndex((stage) => stage.code === order.status)
  const cancelled = order.status === 'CANCELLED'

  return (
    <>
      <header className="page-head">
        <p className="eyebrow">Order</p>
        <h1>{order.orderId}</h1>
      </header>
      <section className="card stack">
        <div className="page-head">
          <p>{catalog.find((item) => item.sku === order.sku)?.label ?? order.sku} × {order.quantity} · {(order.unitPriceMinor / 100).toFixed(2)}</p>
          <Badge code={order.status} label={order.statusLabel} />
        </div>
        <ol className="steps">
          {stages.map((stage, index) => (
            <li key={stage.code} className={stageClass(index, currentIndex, cancelled || order.status === 'CONFIRMED')}>{stage.label}</li>
          ))}
        </ol>
        {notice && <p>{notice.message}</p>}
      </section>
    </>
  )
}

export function DashboardPage() {
  const notify = useDesk().notify
  const navigate = useNavigate()
  const [summary, setSummary] = useState<OrderSummary | null>(null)
  useEffect(() => {
    void loadDashboard().then(setSummary).catch((error: unknown) => {
      notify('error', error instanceof Error ? error.message : 'The dashboard is not available.')
    })
  }, [notify])
  const buckets = summary?.ordersByStatus ?? []
  const largest = Math.max(...buckets.map((bucket) => bucket.count), 1)
  return (
    <>
      <header className="page-head">
        <div>
          <p className="eyebrow">Desk</p>
          <h1>Dashboard</h1>
        </div>
        <button type="button" onClick={() => navigate('/new')}>New order</button>
      </header>
      <section className="metrics">
        <article className="card metric"><p className="eyebrow">Orders</p><strong>{summary?.orderCount ?? 0}</strong></article>
      </section>
      <article className="card">
        <h2>Orders by stage</h2>
        {buckets.map((bucket) => (
          <div className="bar-row" key={bucket.code}>
            <span>{bucket.label}</span>
            <div className="bar-track"><div className="bar" style={{ width: `${bucket.count === 0 ? 0 : Math.max(6, (bucket.count / largest) * 100)}%` }} /></div>
            <span>{bucket.count}</span>
          </div>
        ))}
      </article>
    </>
  )
}

export function OrdersPage() {
  const notify = useDesk().notify
  const navigate = useNavigate()
  const [orders, setOrders] = useState<Order[]>([])
  const [catalog, setCatalog] = useState<CatalogItem[]>([])
  useEffect(() => {
    void listOrders().then(setOrders).catch((error: unknown) => {
      notify('error', error instanceof Error ? error.message : 'Orders are not available.')
    })
    void loadCatalog().then(setCatalog).catch(() => undefined)
  }, [notify])
  return (
    <>
      <header className="page-head">
        <div>
          <p className="eyebrow">History</p>
          <h1>Orders</h1>
        </div>
        <button type="button" onClick={() => navigate('/new')}>New order</button>
      </header>
      <div className="table-wrap">
        <table>
          <thead><tr><th>Item</th><th>Quantity</th><th>Amount</th><th>Status</th><th></th></tr></thead>
          <tbody>
            {orders.map((order) => (
              <tr key={order.orderId}>
                <td>{catalog.find((item) => item.sku === order.sku)?.label ?? order.sku}</td>
                <td>{order.quantity}</td>
                <td>{(order.unitPriceMinor * order.quantity / 100).toFixed(2)}</td>
                <td><Badge code={order.status} label={order.statusLabel} /></td>
                <td><button type="button" className="ghost" onClick={() => navigate(`/orders/${order.orderId}`)}>Track</button></td>
              </tr>
            ))}
            {orders.length === 0 && <tr><td colSpan={5} className="empty">No orders yet.</td></tr>}
          </tbody>
        </table>
      </div>
    </>
  )
}

function stageClass(index: number, currentIndex: number, settled: boolean): string {
  if (currentIndex < 0) {
    return ''
  }
  if (settled && index <= currentIndex) {
    return 'done'
  }
  if (index < currentIndex) {
    return 'done'
  }
  if (index === currentIndex) {
    return 'current'
  }
  return ''
}

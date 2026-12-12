import { useEffect, useState } from 'react'
import { getNotice, getOrder, placeOrder, type Notice, type Order } from './api'

const steps = ['PENDING', 'STOCK_RESERVED', 'CONFIRMED']

export default function App() {
  const [sku, setSku] = useState('MUG')
  const [quantity, setQuantity] = useState('1')
  const [unitPrice, setUnitPrice] = useState('10.00')
  const [order, setOrder] = useState<Order | null>(null)
  const [notice, setNotice] = useState<Notice | null>(null)
  const [message, setMessage] = useState('')

  useEffect(() => {
    if (!order || order.status === 'CONFIRMED' || order.status === 'CANCELLED') {
      return
    }
    const timer = window.setInterval(() => {
      void getOrder(order.orderId).then(setOrder).catch((error: unknown) => {
        setMessage(error instanceof Error ? error.message : 'Status check failed.')
      })
    }, 1000)
    return () => window.clearInterval(timer)
  }, [order])

  useEffect(() => {
    if (!order || order.status !== 'CONFIRMED' || notice) {
      return
    }
    const timer = window.setInterval(() => {
      void getNotice(order.orderId).then((found) => {
        if (found) {
          setNotice(found)
        }
      }).catch((error: unknown) => {
        setMessage(error instanceof Error ? error.message : 'The confirmation log is not reachable.')
      })
    }, 1000)
    return () => window.clearInterval(timer)
  }, [order, notice])

  async function submitOrder() {
    setMessage('')
    setNotice(null)
    const unitPriceMinor = Math.round(Number(unitPrice) * 100)
    try {
      const placed = await placeOrder(sku, Number(quantity), unitPriceMinor)
      setOrder(placed)
    } catch (error) {
      setMessage(error instanceof Error ? error.message : 'The order was not accepted.')
    }
  }

  return (
    <div className="shell">
      <header>
        <p className="eyebrow">Order desk</p>
        <h1>ShopStream</h1>
        <p className="lede">Place a MUG under 50.00 and the saga should confirm. A price over 50.00, or more RARE mugs than are in stock, should cancel.</p>
      </header>
      {message && <p className="notice">{message}</p>}
      <section className="card">
        <label>SKU
          <select value={sku} onChange={(event) => setSku(event.target.value)}>
            <option value="MUG">MUG · 10 in stock</option>
            <option value="RARE">RARE · 1 in stock</option>
          </select>
        </label>
        <label>Quantity <input value={quantity} onChange={(event) => setQuantity(event.target.value)} /></label>
        <label>Unit price <input value={unitPrice} onChange={(event) => setUnitPrice(event.target.value)} /></label>
        <button type="button" onClick={() => void submitOrder()}>Place order</button>
      </section>
      {order && (
        <section className="card">
          <h2>{order.orderId}</h2>
          <p>{order.sku} × {order.quantity} · {(order.unitPriceMinor / 100).toFixed(2)}</p>
          <ol className="steps">
            {steps.map((step) => (
              <li key={step} className={order.status === step || (step !== 'CONFIRMED' && order.status === 'CONFIRMED') || (step === 'PENDING' && order.status !== 'CANCELLED') ? 'done' : ''}>
                {step}
              </li>
            ))}
            {order.status === 'CANCELLED' && <li className="cancelled">CANCELLED</li>}
          </ol>
          {notice && <p className="confirm">{notice.message}</p>}
        </section>
      )}
    </div>
  )
}

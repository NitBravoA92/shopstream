export interface CodedLabel {
  code: string
  label: string
}

export interface CatalogItem {
  sku: string
  label: string
}

export interface CountBucket {
  code: string
  label: string
  count: number
}

export interface OrderSummary {
  ordersByStatus: CountBucket[]
  orderCount: number
}

export interface Order {
  orderId: string
  status: string
  statusLabel: string
  sku: string
  quantity: number
  unitPriceMinor: number
}

export interface Notice {
  orderId: string
  message: string
}

const buyerAuthorization = `Basic ${btoa('buyer:buyer-secret')}`
const readerAuthorization = `Basic ${btoa('reader:reader-secret')}`

async function readFailure(response: Response): Promise<string> {
  const body = await response.json().catch(() => null) as { detail?: string } | null
  return body?.detail ?? 'The order desk could not complete that.'
}

export async function loadCatalog(): Promise<CatalogItem[]> {
  const response = await fetch('/order-api/api/v1/desk/catalog', { headers: { Authorization: buyerAuthorization } })
  if (!response.ok) {
    throw new Error(await readFailure(response))
  }
  return response.json() as Promise<CatalogItem[]>
}

export async function loadStages(): Promise<CodedLabel[]> {
  const response = await fetch('/order-api/api/v1/desk/stages', { headers: { Authorization: buyerAuthorization } })
  if (!response.ok) {
    throw new Error(await readFailure(response))
  }
  return response.json() as Promise<CodedLabel[]>
}

export async function placeOrder(sku: string, quantity: number, unitPriceMinor: number): Promise<Order> {
  const response = await fetch('/order-api/api/v1/orders', {
    method: 'POST',
    headers: { Authorization: buyerAuthorization, 'Content-Type': 'application/json' },
    body: JSON.stringify({ sku, quantity, unitPriceMinor }),
  })
  if (!response.ok) {
    throw new Error(await readFailure(response))
  }
  return response.json() as Promise<Order>
}

export async function listOrders(): Promise<Order[]> {
  const response = await fetch('/order-api/api/v1/desk/orders', { headers: { Authorization: buyerAuthorization } })
  if (!response.ok) {
    throw new Error(await readFailure(response))
  }
  return response.json() as Promise<Order[]>
}

export async function loadDashboard(): Promise<OrderSummary> {
  const response = await fetch('/order-api/api/v1/desk/dashboard', { headers: { Authorization: buyerAuthorization } })
  if (!response.ok) {
    throw new Error(await readFailure(response))
  }
  return response.json() as Promise<OrderSummary>
}

export async function getOrder(orderId: string): Promise<Order> {
  const response = await fetch(`/order-api/api/v1/orders/${orderId}`, {
    headers: { Authorization: buyerAuthorization },
  })
  if (!response.ok) {
    throw new Error(await readFailure(response))
  }
  return response.json() as Promise<Order>
}

export async function getNotice(orderId: string): Promise<Notice | null> {
  const response = await fetch(`/notice-api/api/v1/notifications/${orderId}`, {
    headers: { Authorization: readerAuthorization },
  })
  if (response.status === 404) {
    return null
  }
  if (!response.ok) {
    throw new Error(await readFailure(response))
  }
  return response.json() as Promise<Notice>
}

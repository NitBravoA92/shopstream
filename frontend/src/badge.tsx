const tones: Record<string, string> = {
  PENDING: 'info',
  STOCK_RESERVED: 'progress',
  CONFIRMED: 'good',
  CANCELLED: 'alert',
}

export function Badge({ code, label }: { code: string; label: string }) {
  return <span className="badge" data-tone={tones[code] ?? 'muted'}>{label}</span>
}

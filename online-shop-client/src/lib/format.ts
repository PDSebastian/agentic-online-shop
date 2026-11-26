const numberFormat = new Intl.NumberFormat('ro-RO', {
  minimumFractionDigits: 2,
  maximumFractionDigits: 2,
})

export function formatPrice(value: number) {
  return `${numberFormat.format(value)} lei`
}

export function formatDate(value: string) {
  return new Date(value).toLocaleString('ro-RO')
}

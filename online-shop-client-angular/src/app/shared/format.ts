const numberFormat = new Intl.NumberFormat('ro-RO', {
  minimumFractionDigits: 2,
  maximumFractionDigits: 2,
});

export function formatPrice(value: number): string {
  return `${numberFormat.format(value)} lei`;
}

export function formatDate(value: string): string {
  return new Date(value).toLocaleString('ro-RO');
}

const statusLabels: Record<string, string> = {
  NEW: 'Nouă',
  PAID: 'Plătită',
  SHIPPED: 'Expediată',
  CANCELLED: 'Anulată',
};

export function orderStatusLabel(status: string): string {
  return statusLabels[status] ?? status;
}

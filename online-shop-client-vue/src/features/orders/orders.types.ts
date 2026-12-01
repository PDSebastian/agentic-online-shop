export interface OrderItem {
  productId: number | null;
  productName: string;
  unitPrice: number;
  quantity: number;
  lineTotal: number;
}

export interface Order {
  id: number;
  status: string;
  total: number;
  createdAt: string;
  customerEmail: string;
  items: OrderItem[];
}

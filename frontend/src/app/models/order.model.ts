/** Matches backend OrderDTO.OrderItemDTO */
export interface OrderItem {
  orderItemId?: number;
  productId: number;
  productName?: string;
  productImageURL?: string;
  price: number;
  quantity: number;
  subtotal?: number;
  totalPrice?: number; // alias
}

/** Matches backend OrderDTO */
export interface Order {
  orderId: number;
  customerId?: number;
  userId?: number; // alias for customerId
  customerName?: string;
  customerEmail?: string;
  customerPhone?: string;
  addressId?: number;
  orderDate?: string;
  createdAt?: string;
  totalAmount: number;
  orderStatus: string;
  paymentMethod?: string;
  paymentStatus?: string;
  shippingAddress?: string;
  items?: OrderItem[];
  trackingNumber?: string;
  estimatedDelivery?: string;
}

/** Matches backend CheckoutRequest / CartController.checkout response */
export interface CheckoutRequest {
  customerId: number;
  addressId: number;
  paymentMethod?: string;
  couponCode?: string;
}

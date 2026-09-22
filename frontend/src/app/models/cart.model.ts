export interface CartItem {
  cartItemId?: number;
  productId: number;
  productName: string;
  mainImageURL?: string;
  productImageURL?: string; // alias for mainImageURL
  price: number;
  quantity: number;
  subtotal?: number;    // from backend: subtotal
  totalPrice?: number;  // computed alias
  stockAvailable?: number;
  selected?: boolean;
}

export interface Cart {
  cartId: number;
  items: CartItem[];
  totalAmount: number;
  discountAmount: number;
  finalAmount: number;
}

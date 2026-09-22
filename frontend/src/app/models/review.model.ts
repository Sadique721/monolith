/** Matches backend ReviewDTO */
export interface Review {
  reviewId: number;
  productId: number;
  customerId: number;
  customerName?: string;
  rating: number;
  comment: string;
  createdAt: string;
  // aliases for display compatibility
  userId?: number;
  userName?: string;
}

/** Matches backend ReturnResponse */
export interface ReturnRequest {
  returnId: number;
  orderId: number;
  productId: number;
  customerId?: number;
  quantity?: number;
  reason: string;
  detailedComment?: string;
  status: string;
  refundAmount?: number;
  adminNote?: string;
  rejectionReason?: string;
  createdAt: string;
  updatedAt?: string;
  // display aliases
  productName?: string;
  userId?: number;
  userName?: string;
}

/** Matches backend WishlistItemDTO */
export interface WishlistItem {
  wishlistId: number;
  productId: number;
  productName: string;
  productImage?: string;       // from backend
  productImageURL?: string;    // alias
  price: number;
  mrp?: number;
  addedAt?: string;
}

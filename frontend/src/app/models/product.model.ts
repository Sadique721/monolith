export interface Product {
  productId: number;
  productName: string;
  description: string;
  brand: string;
  price: number;
  mrp: number;
  stockQuantity: number;
  sku: string;
  mainImageURL: string;
  categoryId: number;
  subCategoryId: number;
  sellerId?: number;
  status?: string;
  createdAt?: string;
  categoryName?: string;
  subCategoryName?: string;
  discountPercent?: number;
  rating?: number;
  reviewCount?: number;
  images?: ProductImage[];
  variants?: ProductVariant[];
}

export interface ProductImage {
  imageId?: number;
  productId?: number;
  imageUrl: string;
  displayOrder?: number;
  isPrimary?: boolean;
}

export interface ProductVariant {
  variantId?: number;
  productId?: number;
  sku?: string;
  variantType?: string;
  variantValue?: string;
  variantName?: string;
  attributeJson?: string;
  price?: number;
  mrp?: number;
  priceDelta?: number;
  stockQuantity?: number;
  imageUrl?: string;
  active?: boolean;
}

export interface PincodeCheckResponse {
  pincode: string;
  serviceable: boolean;
  city?: string;
  state?: string;
  estimatedDeliveryDays?: number;
  deliveryPromise?: string;
  codAvailable?: boolean;
  message?: string;
}

export interface Category {
  categoryId: number;
  categoryName: string;
  active?: boolean;
  subCategories?: SubCategory[];
}

export interface SubCategory {
  subCategoryId: number;
  childCategory: string;
  categoryId: number;
  active?: boolean;
}

export interface ProductPage {
  content: Product[];
  totalPages: number;
  totalElements: number;
  number: number;
  size: number;
}

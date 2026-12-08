export interface Product {
  id?: string;
  skuCode: string;
  name: string;
  description: string;
  price: number;
  originalPrice?: number;
  brand?: string;
  storage?: string;
  ram?: string;
  color?: string;
  imageUrl?: string;
  screenSize?: string;
  chipset?: string;
  battery?: string;
  camera?: string;
  os?: string;
  featured?: boolean;
  flashSale?: boolean;
  installmentZeroPercent?: boolean;
  tradeInSubsidy?: number;
  smemberDiscount?: number;
  warrantyMonths?: number;
  promotions?: string[];
  averageRating?: number;
  reviewCount?: number;
  createdAt?: string;
}

export interface Review {
  id: string;
  productId: string;
  skuCode: string;
  customerName: string;
  customerEmail: string;
  rating: number;
  comment: string;
  createdAt: string;
}

export interface ReviewRequest {
  customerName: string;
  customerEmail: string;
  rating: number;
  comment: string;
}

export interface InventoryItem {
  id?: number;
  skuCode: string;
  quantity: number;
  stockStatus: 'IN_STOCK' | 'LOW_STOCK' | 'OUT_OF_STOCK';
}

export interface ProductFilter {
  keyword?: string;
  brand?: string;
  ram?: string;
  storage?: string;
  minPrice?: number | null;
  maxPrice?: number | null;
  featured?: boolean | null;
  flashSale?: boolean | null;
  sortBy?: string;
}

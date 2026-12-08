import {Product} from './product';

export interface UserDetails {
  email: string;
  firstName: string;
  lastName: string;
}

export interface OrderItem {
  id?: number;
  skuCode: string;
  productName: string;
  price: number;
  quantity: number;
  lineTotal: number;
  color?: string;
  storage?: string;
}

export interface Order {
  id?: number;
  orderNumber?: string;
  skuCode: string;
  price: number;
  quantity: number;
  customerName?: string;
  customerEmail?: string;
  customerPhone?: string;
  shippingAddress?: string;
  deliveryType?: 'HOME_DELIVERY' | 'FAST_2H' | 'STORE_PICKUP' | string;
  pickupStore?: string;
  paymentMethod?: string;
  paymentStatus?: string;
  paymentPlan?: 'FULL' | 'INSTALLMENT_0' | string;
  installmentMonths?: number;
  warrantyPackage?: string;
  warrantyFee?: number;
  tradeInDevice?: string;
  tradeInEstimate?: number;
  smemberTier?: string;
  smemberDiscount?: number;
  status?: 'PENDING' | 'CONFIRMED' | 'SHIPPING' | 'DELIVERED' | 'CANCELLED' | string;
  subtotal?: number;
  discountAmount?: number;
  voucherCode?: string;
  totalAmount?: number;
  note?: string;
  createdAt?: string;
  updatedAt?: string;
  items?: OrderItem[];
  userDetails?: UserDetails;
}

export interface CheckoutItemRequest {
  skuCode: string;
  productName: string;
  price: number;
  quantity: number;
  color?: string;
  storage?: string;
}

export interface CheckoutRequest {
  firstName: string;
  lastName: string;
  email: string;
  phone: string;
  shippingAddress: string;
  deliveryType: string;
  pickupStore?: string;
  paymentMethod: string;
  paymentPlan: string;
  installmentMonths?: number;
  warrantyPackage?: string;
  warrantyFee?: number;
  tradeInDevice?: string;
  tradeInEstimate?: number;
  smemberTier?: string;
  voucherCode?: string;
  note?: string;
  items: CheckoutItemRequest[];
}

export interface TopProductMetric {
  skuCode: string;
  productName: string;
  unitsSold: number;
  revenue: number;
}

export interface OrderStats {
  totalRevenue: number;
  totalOrders: number;
  pendingOrders: number;
  confirmedOrders: number;
  shippingOrders: number;
  deliveredOrders: number;
  cancelledOrders: number;
  averageOrderValue: number;
  statusBreakdown: Record<string, number>;
  topProducts: TopProductMetric[];
}

export interface Voucher {
  id?: number;
  code: string;
  description: string;
  discountType: 'PERCENT' | 'FIXED';
  discountValue: number;
  minOrderAmount: number;
  maxDiscountAmount?: number | null;
  usageLimit: number;
  usedCount?: number;
  active: boolean;
  expiresAt?: string | null;
}

export interface VoucherValidateResponse {
  valid: boolean;
  code: string;
  description: string;
  discountAmount: number;
  finalTotal: number;
  message: string;
}

export interface AccountProfile {
  id?: number;
  email: string;
  firstName: string;
  lastName: string;
  phone: string;
  address: string;
  role: 'CUSTOMER' | 'ADMIN';
  memberTier?: 'S-NEW' | 'S-STUDENT' | 'S-MEM' | 'S-VIP' | 'ADMIN' | string;
  createdAt?: string;
}

export interface CartItem {
  product: Product;
  quantity: number;
}

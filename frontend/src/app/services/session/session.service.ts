import {Injectable, computed, inject, signal} from '@angular/core';
import {AccountProfile} from '../../model/order';
import {OrderService} from '../order/order.service';

const STORAGE_KEY_PROFILE = 'cps_active_profile_v2';
const STORAGE_KEY_MODE = 'cps_active_mode_v2';

const FALLBACK_PROFILES: AccountProfile[] = [
  {
    id: 1,
    email: 'minh.nguyen@example.com',
    firstName: 'Minh',
    lastName: 'Nguyễn',
    phone: '0901234567',
    address: '128 Nguyễn Huệ, Quận 1, TP. Hồ Chí Minh',
    role: 'CUSTOMER',
    memberTier: 'S-VIP'
  },
  {
    id: 2,
    email: 'lan.tran@example.com',
    firstName: 'Hương Lan',
    lastName: 'Trần',
    phone: '0918765432',
    address: '54 Lý Thường Kiệt, Hoàn Kiếm, Hà Nội',
    role: 'CUSTOMER',
    memberTier: 'S-STUDENT'
  },
  {
    id: 3,
    email: 'admin@northstar.vn',
    firstName: 'Quản trị viên',
    lastName: 'CellphoneS',
    phone: '18002097',
    address: 'CellphoneS Flagship Center, Quận 1, TP. Hồ Chí Minh',
    role: 'ADMIN',
    memberTier: 'ADMIN'
  }
];

@Injectable({
  providedIn: 'root'
})
export class SessionService {
  private readonly orderService = inject(OrderService);

  readonly profiles = signal<AccountProfile[]>(FALLBACK_PROFILES);
  readonly currentProfile = signal<AccountProfile>(this.loadSavedProfile());
  readonly viewMode = signal<'CUSTOMER' | 'ADMIN'>(this.loadSavedMode());

  readonly isAdminMode = computed(() => this.viewMode() === 'ADMIN');
  readonly fullName = computed(() => {
    const p = this.currentProfile();
    return `${p.lastName} ${p.firstName}`.trim();
  });
  readonly smemberTier = computed(() => this.currentProfile().memberTier || 'S-MEM');

  constructor() {
    this.refreshProfiles();
  }

  smemberDiscountFor(subtotal: number): number {
    if (subtotal < 1000000) return 0;
    const tier = (this.smemberTier() || 'S-MEM').toUpperCase();
    if (tier === 'S-VIP') return Math.min(500000, Math.round(subtotal * 0.01));
    if (tier === 'S-STUDENT') return Math.min(350000, Math.round(subtotal * 0.008));
    if (tier === 'S-MEM') return Math.min(250000, Math.round(subtotal * 0.005));
    return 0;
  }

  refreshProfiles(): void {
    this.orderService.getAccountProfiles().subscribe({
      next: list => {
        if (list && list.length > 0) {
          this.profiles.set(list);
          const current = this.currentProfile();
          const matched = list.find(p => p.email.toLowerCase() === current.email.toLowerCase());
          if (matched) {
            this.setProfile(matched, false);
          }
        }
      },
      error: () => {}
    });
  }

  setMode(mode: 'CUSTOMER' | 'ADMIN'): void {
    this.viewMode.set(mode);
    localStorage.setItem(STORAGE_KEY_MODE, mode);
    if (mode === 'ADMIN' && this.currentProfile().role !== 'ADMIN') {
      const adminAcc = this.profiles().find(p => p.role === 'ADMIN');
      if (adminAcc) this.setProfile(adminAcc, false);
    } else if (mode === 'CUSTOMER' && this.currentProfile().role === 'ADMIN') {
      const customerAcc = this.profiles().find(p => p.role === 'CUSTOMER');
      if (customerAcc) this.setProfile(customerAcc, false);
    }
  }

  setProfile(profile: AccountProfile, syncMode = true): void {
    this.currentProfile.set(profile);
    localStorage.setItem(STORAGE_KEY_PROFILE, JSON.stringify(profile));
    if (syncMode) {
      const nextMode = profile.role === 'ADMIN' ? 'ADMIN' : 'CUSTOMER';
      this.viewMode.set(nextMode);
      localStorage.setItem(STORAGE_KEY_MODE, nextMode);
    }
  }

  private loadSavedProfile(): AccountProfile {
    try {
      const raw = localStorage.getItem(STORAGE_KEY_PROFILE);
      if (raw) return JSON.parse(raw) as AccountProfile;
    } catch {}
    return FALLBACK_PROFILES[0];
  }

  private loadSavedMode(): 'CUSTOMER' | 'ADMIN' {
    const saved = localStorage.getItem(STORAGE_KEY_MODE);
    return saved === 'ADMIN' ? 'ADMIN' : 'CUSTOMER';
  }
}

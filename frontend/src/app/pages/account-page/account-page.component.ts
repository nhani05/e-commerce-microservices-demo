import {Component, OnInit, inject} from '@angular/core';
import {FormsModule} from '@angular/forms';
import {RouterLink} from '@angular/router';
import {AccountProfile} from '../../model/order';
import {CompareWishlistService} from '../../services/compare/compare-wishlist.service';
import {OrderService} from '../../services/order/order.service';
import {SessionService} from '../../services/session/session.service';

@Component({
  selector: 'app-account-page',
  standalone: true,
  imports: [FormsModule, RouterLink],
  templateUrl: './account-page.component.html'
})
export class AccountPageComponent implements OnInit {
  readonly sessionService = inject(SessionService);
  readonly cpsState = inject(CompareWishlistService);
  private readonly orderService = inject(OrderService);

  authTab: 'SWITCH' | 'LOGIN' | 'REGISTER' = 'SWITCH';
  notice = '';
  error = '';

  editFirstName = '';
  editLastName = '';
  editPhone = '';
  editAddress = '';
  editTier = 'S-MEM';
  savingProfile = false;

  loginEmail = '';
  loginPassword = '';

  regFirstName = '';
  regLastName = '';
  regEmail = '';
  regPhone = '';
  regAddress = '';
  regPassword = '';
  regTier = 'S-STUDENT';

  ngOnInit(): void {
    this.sessionService.refreshProfiles();
    this.syncEditForm(this.sessionService.currentProfile());
  }

  selectProfile(profile: AccountProfile): void {
    this.sessionService.setProfile(profile, true);
    this.syncEditForm(profile);
    this.notice = `Đã chuyển sang tài khoản Smember: ${profile.lastName} ${profile.firstName} (Hạng ${profile.memberTier || profile.role})`;
    this.error = '';
  }

  syncEditForm(p: AccountProfile): void {
    this.editFirstName = p.firstName || '';
    this.editLastName = p.lastName || '';
    this.editPhone = p.phone || '';
    this.editAddress = p.address || '';
    this.editTier = p.memberTier || 'S-MEM';
  }

  saveCurrentProfile(): void {
    const current = this.sessionService.currentProfile();
    const updatedLocal: AccountProfile = {
      ...current,
      firstName: this.editFirstName.trim() || current.firstName,
      lastName: this.editLastName.trim() || current.lastName,
      phone: this.editPhone.trim(),
      address: this.editAddress.trim(),
      memberTier: this.editTier
    };

    if (!current.id) {
      this.sessionService.setProfile(updatedLocal, false);
      this.notice = 'Đã cập nhật thông tin Smember trên trình duyệt!';
      return;
    }

    this.savingProfile = true;
    this.orderService.updateAccountProfile(current.id, {
      firstName: updatedLocal.firstName,
      lastName: updatedLocal.lastName,
      phone: updatedLocal.phone,
      address: updatedLocal.address,
      memberTier: updatedLocal.memberTier
    } as any).subscribe({
      next: saved => {
        this.savingProfile = false;
        this.sessionService.setProfile(saved, false);
        this.sessionService.refreshProfiles();
        this.notice = 'Đã cập nhật hồ sơ & hạng Smember thành công!';
      },
      error: () => {
        this.savingProfile = false;
        this.sessionService.setProfile(updatedLocal, false);
        this.notice = 'Đã lưu thông tin Smember!';
      }
    });
  }

  doLogin(): void {
    this.error = '';
    this.notice = '';
    this.orderService.loginAccount(this.loginEmail, this.loginPassword).subscribe({
      next: profile => {
        this.sessionService.setProfile(profile, true);
        this.syncEditForm(profile);
        this.authTab = 'SWITCH';
        this.notice = `Đăng nhập Smember thành công: Xin chào ${profile.lastName} ${profile.firstName}!`;
      },
      error: err => {
        this.error = err?.error?.message || 'Email hoặc mật khẩu Smember không chính xác.';
      }
    });
  }

  doRegister(): void {
    this.error = '';
    this.notice = '';
    if (!this.regEmail.trim() || !this.regFirstName.trim()) {
      this.error = 'Vui lòng nhập Tên và Email để đăng ký Smember.';
      return;
    }
    this.orderService.registerAccount({
      email: this.regEmail.trim(),
      firstName: this.regFirstName.trim(),
      lastName: this.regLastName.trim() || 'Nguyễn',
      phone: this.regPhone.trim(),
      address: this.regAddress.trim(),
      password: this.regPassword || '123456',
      memberTier: this.regTier
    } as any).subscribe({
      next: profile => {
        this.sessionService.refreshProfiles();
        this.sessionService.setProfile(profile, true);
        this.syncEditForm(profile);
        this.authTab = 'SWITCH';
        this.notice = `Chào mừng thành viên mới ${profile.email} gia nhập Smember (${profile.memberTier})!`;
      },
      error: err => {
        this.error = err?.error?.message || 'Không thể đăng ký (Email đã tồn tại).';
      }
    });
  }
}

import { Component, OnInit, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterModule, Router, ActivatedRoute } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { AuthService } from '../../services/auth.service';

@Component({
  selector: 'app-reset-password',
  standalone: true,
  imports: [CommonModule, RouterModule, FormsModule],
  template: `
    <div class="container section flex-center auth-page-wrapper">
      <div class="auth-card glass-card">
        <div class="card-glow-bar"></div>
        <div class="auth-badge">🔑 Verification & Recovery</div>
        <h2 class="auth-title">Reset Password</h2>
        <p class="auth-subtitle">
          Enter the 6-digit OTP code sent via 
          <strong class="highlight-channel">{{ channelDisplay }}</strong> to 
          <strong class="highlight-target">{{ identifier || 'your account' }}</strong>
        </p>

        <div *ngIf="successMsg" class="alert alert-success mb-5">
          <span>🎉</span> {{ successMsg }}
        </div>
        <div *ngIf="errorMsg" class="alert alert-danger mb-5">
          <span>⚠️</span> {{ errorMsg }}
        </div>

        <form (ngSubmit)="onReset()" class="auth-form">
          <div class="form-group mb-5">
            <label class="field-label">6-Digit OTP Verification Code</label>
            <input 
              type="text" 
              [(ngModel)]="otp" 
              name="otp" 
              required 
              maxlength="6"
              class="form-control otp-input" 
              placeholder="Enter 6-digit OTP" 
              autocomplete="one-time-code" />
            <small class="field-hint">Enter the numeric 6-digit code received via {{ channelDisplay }}</small>
          </div>

          <div class="form-group mb-5">
            <label class="field-label">New Secure Password</label>
            <input 
              type="password" 
              [(ngModel)]="newPassword" 
              name="newPassword" 
              required 
              minlength="6"
              class="form-control auth-input" 
              placeholder="Enter new password (min 6 chars)" />
          </div>

          <div class="form-group mb-6">
            <label class="field-label">Confirm New Password</label>
            <input 
              type="password" 
              [(ngModel)]="confirmPassword" 
              name="confirmPassword" 
              required 
              minlength="6"
              class="form-control auth-input" 
              placeholder="Re-enter new password" />
          </div>

          <button 
            type="submit" 
            class="btn btn-primary w-full btn-lg mt-4 submit-btn" 
            [disabled]="submitting || otp.length !== 6 || !newPassword">
            <span *ngIf="!submitting">Confirm & Reset Password</span>
            <span *ngIf="submitting">Verifying OTP...</span>
          </button>
        </form>

        <p class="text-center font-sm mt-8 back-link-wrap">
          <a routerLink="/forgot-password" class="back-link">← Request New OTP</a>
        </p>
      </div>
    </div>
  `,
  styles: [`
    .auth-page-wrapper {
      display: flex;
      justify-content: center;
      align-items: center;
      min-height: 80vh;
      padding: 3rem 1rem;
    }
    .auth-card { 
      width: 100%; 
      max-width: 500px; 
      padding: 3rem 2.5rem; 
      position: relative; 
      overflow: hidden;
      border: 1px solid rgba(255, 255, 255, 0.15);
      border-radius: 24px;
      box-shadow: 0 25px 50px -12px rgba(0, 0, 0, 0.6), 0 0 40px rgba(99, 102, 241, 0.2);
      background: linear-gradient(145deg, #131a2b 0%, #0d1220 100%);
      backdrop-filter: blur(20px);
      box-sizing: border-box;
    }
    .card-glow-bar {
      position: absolute;
      top: 0; left: 0; right: 0; height: 5px;
      background: linear-gradient(90deg, #6366f1, #06b6d4, #10b981);
    }
    .auth-badge {
      display: inline-block;
      font-size: 0.75rem;
      font-weight: 700;
      color: #a5b4fc;
      background: rgba(99, 102, 241, 0.18);
      border: 1px solid rgba(99, 102, 241, 0.35);
      padding: 0.3rem 0.85rem;
      border-radius: 999px;
      margin-bottom: 1.25rem;
      text-transform: uppercase;
      letter-spacing: 0.06em;
    }
    .auth-title {
      color: #ffffff !important;
      font-size: 1.85rem;
      font-weight: 800;
      margin: 0 0 0.6rem 0;
      letter-spacing: -0.02em;
    }
    .auth-subtitle {
      color: #94a3b8;
      font-size: 0.95rem;
      line-height: 1.55;
      margin-bottom: 2rem;
    }
    .highlight-channel {
      color: #818cf8;
      font-weight: 700;
    }
    .highlight-target {
      color: #f1f5f9;
      font-weight: 700;
      word-break: break-all;
    }
    .field-label {
      display: block;
      color: #e2e8f0;
      font-size: 0.92rem;
      font-weight: 600;
      margin-bottom: 0.6rem;
    }
    .field-hint {
      display: block;
      color: #64748b;
      font-size: 0.78rem;
      margin-top: 0.35rem;
    }
    .auth-input {
      width: 100%;
      background: rgba(15, 23, 42, 0.8) !important;
      border: 1.5px solid rgba(99, 102, 241, 0.3) !important;
      color: #ffffff !important;
      font-size: 1rem;
      padding: 0.9rem 1.15rem;
      border-radius: 12px;
      box-shadow: inset 0 2px 4px rgba(0, 0, 0, 0.3);
      transition: all 0.2s ease;
      box-sizing: border-box;
    }
    .auth-input:focus {
      border-color: #818cf8 !important;
      box-shadow: 0 0 0 3px rgba(99, 102, 241, 0.25), inset 0 2px 4px rgba(0, 0, 0, 0.3);
      outline: none;
    }
    .auth-input::placeholder {
      color: #64748b !important;
      font-size: 0.9rem;
    }
    .otp-input {
      font-size: 1.25rem;
      letter-spacing: 0.25em;
      text-align: center;
      font-weight: 700;
      color: #a5b4fc !important;
      border: 1.5px solid rgba(99, 102, 241, 0.45) !important;
      background: rgba(15, 23, 42, 0.9) !important;
      padding: 0.9rem 1rem;
      border-radius: 12px;
      box-sizing: border-box;
    }
    .otp-input:focus {
      border-color: #818cf8 !important;
      box-shadow: 0 0 20px rgba(99, 102, 241, 0.35);
      outline: none;
    }
    .otp-input::placeholder {
      letter-spacing: normal;
      font-size: 0.9rem;
      color: #64748b !important;
    }
    .submit-btn {
      padding: 1rem 1.5rem;
      font-size: 1.05rem;
      font-weight: 700;
      border-radius: 12px;
      letter-spacing: 0.02em;
      box-shadow: 0 10px 25px -5px rgba(99, 102, 241, 0.5);
      transition: all 0.25s ease;
    }
    .submit-btn:hover:not(:disabled) {
      transform: translateY(-2px);
      box-shadow: 0 15px 30px -5px rgba(99, 102, 241, 0.6);
    }
    .back-link-wrap {
      margin-top: 2rem;
    }
    .back-link {
      color: #818cf8;
      font-weight: 700;
      font-size: 0.92rem;
      text-decoration: none;
      transition: color 0.2s;
    }
    .back-link:hover {
      color: #a5b4fc;
      text-decoration: underline;
    }
  `]
})
export class ResetPasswordComponent implements OnInit {
  authService = inject(AuthService);
  router = inject(Router);
  route = inject(ActivatedRoute);

  identifier = '';
  channel = '';
  otp = '';
  newPassword = '';
  confirmPassword = '';
  submitting = false;
  successMsg = '';
  errorMsg = '';

  ngOnInit(): void {
    if (this.authService.isLoggedIn()) {
      if (this.authService.isAdmin()) {
        this.router.navigate(['/admin']);
      } else {
        this.router.navigate(['/']);
      }
      return;
    }
    this.identifier = this.route.snapshot.queryParams['identifier'] || this.route.snapshot.queryParams['email'] || '';
    this.channel = this.route.snapshot.queryParams['channel'] || 'EMAIL';
  }

  get channelDisplay(): string {
    if (this.channel?.toUpperCase() === 'WHATSAPP') return 'WhatsApp';
    if (this.channel?.toUpperCase() === 'SMS') return 'SMS';
    return 'Email';
  }

  onReset(): void {
    if (!this.otp || this.otp.trim().length !== 6) {
      this.errorMsg = 'Please enter a valid 6-digit OTP code.';
      return;
    }
    if (!this.newPassword || this.newPassword.length < 6) {
      this.errorMsg = 'New password must be at least 6 characters long.';
      return;
    }
    if (this.newPassword !== this.confirmPassword) {
      this.errorMsg = 'Passwords do not match. Please re-enter.';
      return;
    }

    this.submitting = true;
    this.errorMsg = '';

    // Backend expects: { token: string, newPassword: string }
    this.authService.resetPassword({
      token: this.otp.trim(),
      newPassword: this.newPassword
    }).subscribe({
      next: (res) => {
        this.submitting = false;
        this.successMsg = (res as any)?.message || 'Password successfully reset! Redirecting to login...';
        setTimeout(() => this.router.navigate(['/login']), 1800);
      },
      error: (err) => {
        this.submitting = false;
        this.errorMsg = err.error?.message || 'Invalid or expired 6-digit OTP code.';
      }
    });
  }
}

import { Component, OnInit, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterModule, Router } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { AuthService } from '../../services/auth.service';

@Component({
  selector: 'app-forgot-password',
  standalone: true,
  imports: [CommonModule, RouterModule, FormsModule],
  template: `
    <div class="container section flex-center auth-page-wrapper">
      <div class="auth-card glass-card">
        <div class="card-glow-bar"></div>
        <div class="auth-badge">🔐 Security Portal</div>
        <h2 class="auth-title">Reset Password</h2>
        <p class="auth-subtitle">Choose how you wish to receive your secure 6-digit verification code</p>

        <div *ngIf="successMsg" class="alert alert-success mb-5">
          <span>✅</span> {{ successMsg }}
        </div>
        <div *ngIf="errorMsg" class="alert alert-danger mb-5">
          <span>⚠️</span> {{ errorMsg }}
        </div>

        <!-- Channel Selector -->
        <div class="channel-selector-grid mb-6">
          <button 
            type="button" 
            class="channel-card email-card" 
            [class.active]="channel === 'EMAIL'"
            (click)="selectChannel('EMAIL')">
            <div class="channel-icon">📧</div>
            <div class="channel-info">
              <strong>Via Email</strong>
              <span>Ultra Pro Max HTML Template</span>
            </div>
          </button>

          <button 
            type="button" 
            class="channel-card sms-card" 
            [class.active]="channel === 'SMS'"
            (click)="selectChannel('SMS')">
            <div class="channel-icon">📱</div>
            <div class="channel-info">
              <strong>Via SMS</strong>
              <span>Twilio / Jio Carrier Route</span>
            </div>
          </button>

          <button 
            type="button" 
            class="channel-card whatsapp-card" 
            [class.active]="channel === 'WHATSAPP'"
            (click)="selectChannel('WHATSAPP')">
            <div class="channel-icon">💬</div>
            <div class="channel-info">
              <strong>Via WhatsApp</strong>
              <span>Meta Cloud API Instant Official</span>
            </div>
          </button>
        </div>

        <form (ngSubmit)="onSubmit()" class="auth-form">
          <div class="form-group mb-6">
            <label class="field-label">
              {{ channel === 'EMAIL' ? 'Registered Email Address' : (channel === 'WHATSAPP' ? 'Registered WhatsApp Mobile Number' : 'Registered Mobile Number') }}
            </label>
            <input 
              type="text" 
              [(ngModel)]="identifier" 
              name="identifier" 
              required 
              autocomplete="off"
              class="form-control auth-input" 
              [placeholder]="channel === 'EMAIL' ? 'Enter registered email address' : (channel === 'WHATSAPP' ? 'Enter 10-digit WhatsApp number (e.g. 9318302850)' : 'Enter 10-digit registered mobile number')" />
          </div>

          <button type="submit" class="btn btn-primary w-full btn-lg mt-4 submit-btn" [disabled]="submitting || !identifier">
            <span *ngIf="!submitting">Send 6-Digit OTP Code</span>
            <span *ngIf="submitting">Transmitting via {{ channel === 'WHATSAPP' ? 'WhatsApp' : channel }}...</span>
          </button>
        </form>

        <p class="text-center font-sm mt-8 back-link-wrap">
          <a routerLink="/login" class="back-link">← Back to Sign In</a>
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
      max-width: 560px; 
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
      background: linear-gradient(90deg, #6366f1, #06b6d4, #10b981, #25d366);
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
    .channel-selector-grid {
      display: grid;
      grid-template-columns: repeat(3, 1fr);
      gap: 0.85rem;
      margin-bottom: 2rem;
    }
    @media (max-width: 640px) {
      .channel-selector-grid {
        grid-template-columns: 1fr;
      }
    }
    .channel-card {
      display: flex;
      flex-direction: column;
      align-items: flex-start;
      gap: 0.5rem;
      padding: 1.1rem 0.85rem;
      border-radius: 14px;
      border: 1px solid rgba(255, 255, 255, 0.1);
      background: rgba(255, 255, 255, 0.04);
      cursor: pointer;
      text-align: left;
      transition: all 0.25s cubic-bezier(0.4, 0, 0.2, 1);
      color: inherit;
      box-sizing: border-box;
      width: 100%;
    }
    .channel-card:hover {
      border-color: rgba(99, 102, 241, 0.5);
      background: rgba(99, 102, 241, 0.08);
      transform: translateY(-2px);
    }
    .channel-card.active {
      border-color: #6366f1;
      background: rgba(99, 102, 241, 0.2);
      box-shadow: 0 0 25px rgba(99, 102, 241, 0.3);
    }
    .channel-card.whatsapp-card:hover {
      border-color: rgba(37, 211, 102, 0.5);
      background: rgba(37, 211, 102, 0.08);
    }
    .channel-card.whatsapp-card.active {
      border-color: #25d366;
      background: rgba(37, 211, 102, 0.18);
      box-shadow: 0 0 25px rgba(37, 211, 102, 0.35);
    }
    .channel-icon { font-size: 1.5rem; }
    .channel-info strong { display: block; font-size: 0.95rem; color: #ffffff; }
    .channel-info span { display: block; font-size: 0.74rem; color: #94a3b8; line-height: 1.25; margin-top: 3px; }
    
    .field-label {
      display: block;
      color: #e2e8f0;
      font-size: 0.92rem;
      font-weight: 600;
      margin-bottom: 0.6rem;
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
export class ForgotPasswordComponent implements OnInit {
  authService = inject(AuthService);
  router = inject(Router);

  channel: 'EMAIL' | 'SMS' | 'WHATSAPP' = 'EMAIL';
  identifier = '';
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
    }
  }

  selectChannel(c: 'EMAIL' | 'SMS' | 'WHATSAPP'): void {
    this.channel = c;
    this.errorMsg = '';
    this.successMsg = '';
  }

  onSubmit(): void {
    if (!this.identifier) return;
    this.submitting = true;
    this.errorMsg = '';
    this.successMsg = '';

    this.authService.forgotPassword(this.identifier.trim(), this.channel).subscribe({
      next: (res) => {
        this.submitting = false;
        this.successMsg = res.message || `OTP verification code sent via ${this.channel}!`;
        setTimeout(() => {
          this.router.navigate(['/reset-password'], { 
            queryParams: { 
              identifier: this.identifier.trim(), 
              channel: this.channel 
            } 
          });
        }, 1500);
      },
      error: (err) => {
        this.submitting = false;
        const channelType = this.channel === 'EMAIL' ? 'email' : (this.channel === 'WHATSAPP' ? 'WhatsApp mobile number' : 'mobile number');
        this.errorMsg = err.error?.message || `User not found for provided ${channelType}.`;
      }
    });
  }
}

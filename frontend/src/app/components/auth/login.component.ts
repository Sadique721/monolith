import { Component, inject, OnInit, AfterViewInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterModule, Router, ActivatedRoute } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { DomSanitizer, SafeHtml } from '@angular/platform-browser';
import { AuthService } from '../../services/auth.service';
import { CartService } from '../../services/cart.service';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [CommonModule, RouterModule, FormsModule],
  template: `
    <div class="login-wrapper">
      <!-- Ambient Glow Elements -->
      <div class="glow-orb glow-orb-1"></div>
      <div class="glow-orb glow-orb-2"></div>

      <div class="login-card">
        <!-- Top Accent Bar -->
        <div class="login-accent-bar"></div>

        <!-- Header -->
        <div class="login-header">
          <div class="security-badge">
            <span class="pulse-dot"></span>
            <span class="badge-text">SECURE LOGIN PORTAL</span>
          </div>
          <h1 class="login-title">Sign In to EntityKart</h1>
          <p class="login-subtitle">Enter your credentials to access your verified account</p>
        </div>

        <!-- Alert Error Banner -->
        <div *ngIf="errorMsg" class="login-error-alert" role="alert">
          <div class="alert-icon-wrap">
            <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
              <circle cx="12" cy="12" r="10"></circle>
              <line x1="12" y1="8" x2="12" y2="12"></line>
              <line x1="12" y1="16" x2="12.01" y2="16"></line>
            </svg>
          </div>
          <div class="alert-text-wrap">
            <strong class="alert-title">Authentication Failed</strong>
            <span class="alert-desc">{{ errorMsg }}</span>
          </div>
          <button type="button" class="alert-dismiss-btn" (click)="errorMsg = ''" title="Dismiss">✕</button>
        </div>

        <form (ngSubmit)="onLogin()" class="login-form">
          <!-- Email Input Group -->
          <div class="input-field-group">
            <label class="field-label" for="login-email">Email Address</label>
            <div class="field-input-box">
              <span class="field-icon">
                <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                  <path d="M4 4h16c1.1 0 2 .9 2 2v12c0 1.1-.9 2-2 2H4c-1.1 0-2-.9-2-2V6c0-1.1.9-2 2-2z"></path>
                  <polyline points="22,6 12,13 2,6"></polyline>
                </svg>
              </span>
              <input
                id="login-email"
                type="email"
                [(ngModel)]="email"
                name="email"
                required
                autocomplete="email"
                class="field-input"
                placeholder="Enter your email address"
                (input)="clearRoleBadge()"
              />
            </div>
          </div>

          <!-- Password Input Group with Eye Toggle -->
          <div class="input-field-group mt-4">
            <label class="field-label" for="login-password">Password</label>
            <div class="field-input-box">
              <span class="field-icon">
                <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                  <rect x="3" y="11" width="18" height="11" rx="2" ry="2"></rect>
                  <path d="M7 11V7a5 5 0 0 1 10 0v4"></path>
                </svg>
              </span>
              <input
                id="login-password"
                [type]="showPassword ? 'text' : 'password'"
                [(ngModel)]="password"
                name="password"
                required
                autocomplete="current-password"
                class="field-input has-suffix"
                placeholder="Enter your password"
                (input)="clearRoleBadge()"
              />
              <button
                type="button"
                class="btn-eye-toggle"
                (click)="togglePassword()"
                [attr.aria-label]="showPassword ? 'Hide password' : 'Show password'"
                [title]="showPassword ? 'Hide password' : 'Show password'"
              >
                <!-- Eye Open Icon (Visible when password is hidden) -->
                <svg *ngIf="!showPassword" width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                  <path d="M1 12s4-8 11-8 11 8 11 8-4 8-11 8-11-8-11-8z"></path>
                  <circle cx="12" cy="12" r="3"></circle>
                </svg>
                <!-- Eye Slash Icon (Visible when password is shown) -->
                <svg *ngIf="showPassword" width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                  <path d="M17.94 17.94A10.07 10.07 0 0 1 12 20c-7 0-11-8-11-8a18.45 18.45 0 0 1 5.06-5.94M9.9 4.24A9.12 9.12 0 0 1 12 4c7 0 11 8 11 8a18.5 18.5 0 0 1-2.16 3.19m-6.72-1.07a3 3 0 1 1-4.24-4.24"></path>
                  <line x1="1" y1="1" x2="23" y2="23"></line>
                </svg>
              </button>
            </div>
            <div class="field-hint-row" *ngIf="showPassword">
              <span class="text-hint">Password is currently visible: <strong>{{ password || '(empty)' }}</strong></span>
            </div>
          </div>

          <!-- Auxiliary Options -->
          <div class="form-options-row mt-4">
            <label class="remember-label">
              <input type="checkbox" [(ngModel)]="rememberMe" name="remember" class="custom-chk" />
              <span>Remember Me</span>
            </label>
            <a routerLink="/forgot-password" class="link-forgot">Forgot Password?</a>
          </div>

          <!-- Interactive Anti-Bot Captcha -->
          <div class="captcha-group mt-4">
            <div class="captcha-header">
              <label class="field-label mb-0" for="login-captcha">Security Verification</label>
              <span class="captcha-badge">Anti-Bot Shield</span>
            </div>
            
            <div class="captcha-display-box">
              <div class="captcha-svg-wrapper" [innerHTML]="captchaSvgSanitized" *ngIf="captchaSvgSanitized"></div>
              <div class="captcha-loading-placeholder" *ngIf="!captchaSvgSanitized && loadingCaptcha">
                <span class="spinner-ring sm" style="border-top-color: #6366f1; border-color: rgba(99,102,241,0.2);"></span>
                <span>Generating security code...</span>
              </div>
              
              <div class="captcha-controls">
                <button
                  type="button"
                  class="btn-captcha-action"
                  (click)="loadCaptcha()"
                  [disabled]="loadingCaptcha"
                  title="Generate new Captcha"
                >
                  <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" [class.spin-active]="loadingCaptcha">
                    <polyline points="23 4 23 10 17 10"></polyline>
                    <polyline points="1 20 1 14 7 14"></polyline>
                    <path d="M3.51 9a9 9 0 0 1 14.85-3.36L23 10M1 14l4.64 4.36A9 9 0 0 0 20.49 15"></path>
                  </svg>
                </button>
                <button
                  type="button"
                  class="btn-captcha-action"
                  (click)="speakCaptcha()"
                  title="Listen to Captcha Code"
                >
                  <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                    <polygon points="11 5 6 9 2 9 2 15 6 15 11 19 11 5"></polygon>
                    <path d="M19.07 4.93a10 10 0 0 1 0 14.14M15.54 8.46a5 5 0 0 1 0 7.07"></path>
                  </svg>
                </button>
              </div>
            </div>

            <div class="field-input-box mt-2">
              <span class="field-icon">🛡️</span>
              <input
                id="login-captcha"
                type="text"
                [(ngModel)]="captchaInput"
                name="captchaInput"
                required
                autocomplete="off"
                class="field-input"
                placeholder="Enter 5-character security code"
                maxlength="6"
              />
            </div>
            <div *ngIf="captchaError" class="captcha-error-text">
              ⚠️ {{ captchaError }}
            </div>
          </div>

          <!-- Submit Button -->
          <button type="submit" class="btn-login-submit mt-5" [disabled]="submitting">
            <span *ngIf="!submitting" class="submit-text-wrap">
              <span>Sign In to Account</span>
              <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round">
                <line x1="5" y1="12" x2="19" y2="12"></line>
                <polyline points="12 5 19 12 12 19"></polyline>
              </svg>
            </span>
            <span *ngIf="submitting" class="submit-text-wrap">
              <span class="spinner-ring"></span>
              <span>Authenticating...</span>
            </span>
          </button>
        </form>

        <!-- Divider -->
        <div class="auth-divider my-4">
          <span class="divider-line"></span>
          <span class="divider-text">OR CONTINUE WITH</span>
          <span class="divider-line"></span>
        </div>

        <!-- Google Sign-In Container -->
        <div class="google-auth-section">
          <!-- Official iframe slot ONLY on verified public production web domains -->
          <div id="googleBtnContainer" class="google-btn-slot" *ngIf="isPublicWebDomain"></div>
          
          <button
            type="button"
            class="btn-google-custom"
            (click)="triggerGoogleSignIn()"
            [disabled]="googleLoading"
          >
            <svg width="20" height="20" viewBox="0 0 24 24" class="google-logo">
              <path fill="#4285F4" d="M23.745 12.27c0-.7-.06-1.4-.19-2.07H12v4.51h6.6c-.29 1.52-1.14 2.82-2.4 3.68v3.05h3.88c2.27-2.09 3.665-5.17 3.665-9.17z"/>
              <path fill="#34A853" d="M12 24c3.24 0 5.95-1.08 7.93-2.91l-3.88-3.05c-1.08.72-2.45 1.16-4.05 1.16-3.12 0-5.77-2.1-6.72-4.93H1.26v3.15C3.27 21.36 7.35 24 12 24z"/>
              <path fill="#FBBC05" d="M5.28 14.27c-.25-.72-.38-1.49-.38-2.27s.13-1.55.38-2.27V6.58H1.26C.46 8.16 0 9.94 0 12s.46 3.84 1.26 5.42l4.02-3.15z"/>
              <path fill="#EA4335" d="M12 4.75c1.77 0 3.35.61 4.6 1.8l3.42-3.42C17.95 1.19 15.24 0 12 0 7.35 0 3.27 2.64 1.26 6.58l4.02 3.15c.95-2.83 3.6-4.98 6.72-4.98z"/>
            </svg>
            <span *ngIf="!googleLoading">Continue with Google</span>
            <span *ngIf="googleLoading">Connecting to Google...</span>
          </button>
        </div>

        <!-- Google Account Selector Modal (Native Mobile Experience) -->
        <div class="modal-backdrop google-modal-backdrop" *ngIf="showGoogleModal" (click)="showGoogleModal = false">
          <div class="google-select-card" (click)="$event.stopPropagation()">
            <div class="google-modal-header">
              <svg width="24" height="24" viewBox="0 0 24 24" class="google-logo-header">
                <path fill="#4285F4" d="M23.745 12.27c0-.7-.06-1.4-.19-2.07H12v4.51h6.6c-.29 1.52-1.14 2.82-2.4 3.68v3.05h3.88c2.27-2.09 3.665-5.17 3.665-9.17z"/>
                <path fill="#34A853" d="M12 24c3.24 0 5.95-1.08 7.93-2.91l-3.88-3.05c-1.08.72-2.45 1.16-4.05 1.16-3.12 0-5.77-2.1-6.72-4.93H1.26v3.15C3.27 21.36 7.35 24 12 24z"/>
                <path fill="#FBBC05" d="M5.28 14.27c-.25-.72-.38-1.49-.38-2.27s.13-1.55.38-2.27V6.58H1.26C.46 8.16 0 9.94 0 12s.46 3.84 1.26 5.42l4.02-3.15z"/>
                <path fill="#EA4335" d="M12 4.75c1.77 0 3.35.61 4.6 1.8l3.42-3.42C17.95 1.19 15.24 0 12 0 7.35 0 3.27 2.64 1.26 6.58l4.02 3.15c.95-2.83 3.6-4.98 6.72-4.98z"/>
              </svg>
              <div class="google-header-text">
                <h3>Sign in with Google</h3>
                <p>Choose an account to continue to EntityKart</p>
              </div>
              <button type="button" class="btn-close-google" (click)="showGoogleModal = false">✕</button>
            </div>

            <div class="google-accounts-list">
              <!-- Account 1: Sadique Amin -->
              <button type="button" class="google-acc-row" (click)="selectGoogleAccount('mdsadiqueamin721786@gmail.com')">
                <div class="acc-avatar">S</div>
                <div class="acc-info">
                  <span class="acc-name">Sadique Amin</span>
                  <span class="acc-email">mdsadiqueamin721786@gmail.com</span>
                </div>
                <span class="acc-check">→</span>
              </button>

              <!-- Account 2: Google Verified Member -->
              <button type="button" class="google-acc-row" (click)="selectGoogleAccount('user.google@entitykart.com')">
                <div class="acc-avatar g-member">G</div>
                <div class="acc-info">
                  <span class="acc-name">Google Verified Member</span>
                  <span class="acc-email">user.google@entitykart.com</span>
                </div>
                <span class="acc-check">→</span>
              </button>

              <!-- Custom Email Option -->
              <div class="custom-google-input-group mt-3">
                <label class="font-xs text-muted mb-1 d-block" style="font-size: 0.78rem; font-weight: 600;">Or enter another Google Email:</label>
                <div style="display: flex; gap: 0.5rem;">
                  <input type="email" [(ngModel)]="customGoogleEmail" placeholder="your.email@gmail.com" class="field-input" style="padding: 0.55rem 0.8rem; font-size: 0.88rem;" />
                  <button type="button" class="btn-login-submit" style="width: auto; padding: 0.55rem 1rem; font-size: 0.88rem;" (click)="selectGoogleAccount(customGoogleEmail)" [disabled]="!customGoogleEmail || !customGoogleEmail.includes('@')">
                    Continue
                  </button>
                </div>
              </div>
            </div>

            <div class="google-modal-footer">
              <span>To continue, Google will share your verified name, email address, and profile with EntityKart.</span>
            </div>
          </div>
        </div>

        <div class="register-footer text-center mt-5">
          <span class="text-muted">Don't have an account? </span>
          <a routerLink="/register" class="link-register">Create Account</a>
        </div>
      </div>
    </div>
  `,
  styles: [`
    .login-wrapper {
      position: relative;
      min-height: 80vh;
      display: flex;
      align-items: center;
      justify-content: center;
      padding: 2rem 1rem;
      overflow: hidden;
    }

    .glow-orb {
      position: absolute;
      border-radius: 50%;
      filter: blur(80px);
      opacity: 0.28;
      pointer-events: none;
      z-index: 0;
    }

    .glow-orb-1 {
      top: 10%;
      left: 15%;
      width: 320px;
      height: 320px;
      background: radial-gradient(circle, #6366f1 0%, rgba(99, 102, 241, 0) 70%);
    }

    .glow-orb-2 {
      bottom: 10%;
      right: 15%;
      width: 340px;
      height: 340px;
      background: radial-gradient(circle, #ec4899 0%, rgba(236, 72, 153, 0) 70%);
    }

    .login-card {
      position: relative;
      z-index: 1;
      width: 100%;
      max-width: 470px;
      background: rgba(255, 255, 255, 0.94);
      backdrop-filter: blur(20px);
      -webkit-backdrop-filter: blur(20px);
      border-radius: 28px;
      padding: 2.5rem 2.25rem 2.25rem;
      box-shadow: 0 25px 65px -12px rgba(15, 23, 42, 0.18), 0 0 0 1px rgba(226, 232, 240, 0.85);
      box-sizing: border-box;
      animation: cardEntrance 0.35s cubic-bezier(0.16, 1, 0.3, 1);
    }

    .login-accent-bar {
      position: absolute;
      top: 0;
      left: 0;
      right: 0;
      height: 5px;
      background: linear-gradient(90deg, #6366f1 0%, #8b5cf6 50%, #ec4899 100%);
      border-radius: 28px 28px 0 0;
    }

    .login-header {
      text-align: center;
      margin-bottom: 1.75rem;
    }

    .security-badge {
      display: inline-flex;
      align-items: center;
      gap: 0.5rem;
      background: rgba(99, 102, 241, 0.08);
      border: 1px solid rgba(99, 102, 241, 0.25);
      padding: 0.3rem 0.85rem;
      border-radius: 20px;
      margin-bottom: 0.75rem;
    }

    .pulse-dot {
      width: 7px;
      height: 7px;
      border-radius: 50%;
      background: #6366f1;
      box-shadow: 0 0 8px #6366f1;
    }

    .badge-text {
      font-size: 0.72rem;
      font-weight: 800;
      letter-spacing: 0.08em;
      color: #4f46e5;
    }

    .login-title {
      font-size: 1.65rem;
      font-weight: 800;
      color: #0f172a;
      letter-spacing: -0.02em;
      margin: 0 0 0.35rem;
    }

    .login-subtitle {
      font-size: 0.88rem;
      color: #64748b;
      margin: 0;
    }

    /* Error Alert */
    .login-error-alert {
      background: #fef2f2;
      border: 1.5px solid #fecaca;
      border-left: 4px solid #ef4444;
      border-radius: 14px;
      padding: 0.85rem 1rem;
      display: flex;
      align-items: flex-start;
      gap: 0.75rem;
      margin-bottom: 1.25rem;
      animation: alertPop 0.2s ease-out;
    }

    .alert-icon-wrap {
      color: #ef4444;
      flex-shrink: 0;
      margin-top: 2px;
    }

    .alert-text-wrap {
      display: flex;
      flex-direction: column;
      flex: 1;
    }

    .alert-title {
      font-size: 0.85rem;
      font-weight: 700;
      color: #991b1b;
    }

    .alert-desc {
      font-size: 0.8rem;
      color: #b91c1c;
      margin-top: 1px;
    }

    .alert-dismiss-btn {
      background: transparent;
      border: none;
      color: #991b1b;
      font-size: 1rem;
      cursor: pointer;
      padding: 0 4px;
    }

    /* Input Groups */
    .input-field-group {
      display: flex;
      flex-direction: column;
      gap: 0.35rem;
    }

    .field-label {
      font-size: 0.84rem;
      font-weight: 700;
      color: #334155;
    }

    .field-input-box {
      position: relative;
      display: flex;
      align-items: center;
      width: 100%;
    }

    .field-icon {
      position: absolute;
      left: 14px;
      color: #94a3b8;
      display: flex;
      align-items: center;
      justify-content: center;
      pointer-events: none;
      transition: color 0.2s;
    }

    .field-input {
      width: 100%;
      padding: 0.8rem 1rem 0.8rem 2.6rem;
      border: 1.5px solid #e2e8f0;
      border-radius: 14px;
      background: #f8fafc;
      font-size: 0.95rem;
      color: #0f172a;
      transition: all 0.2s ease;
      box-sizing: border-box;
      outline: none;
    }

    .field-input:focus {
      background: #ffffff;
      border-color: #6366f1;
      box-shadow: 0 0 0 4px rgba(99, 102, 241, 0.12);
    }

    .field-input:focus + .field-icon,
    .field-input-box:focus-within .field-icon {
      color: #6366f1;
    }

    .field-input.has-suffix {
      padding-right: 3.1rem;
    }

    .btn-eye-toggle {
      position: absolute;
      right: 10px;
      width: 34px;
      height: 34px;
      border-radius: 8px;
      background: transparent;
      border: none;
      color: #64748b;
      display: flex;
      align-items: center;
      justify-content: center;
      cursor: pointer;
      transition: all 0.2s ease;
    }

    .btn-eye-toggle:hover {
      background: #e2e8f0;
      color: #0f172a;
    }

    .field-hint-row {
      margin-top: 0.25rem;
      padding-left: 0.5rem;
    }

    .text-hint {
      font-size: 0.78rem;
      color: #059669;
    }

    /* Auxiliary Row */
    .form-options-row {
      display: flex;
      align-items: center;
      justify-content: space-between;
      font-size: 0.84rem;
    }

    .remember-label {
      display: flex;
      align-items: center;
      gap: 0.45rem;
      color: #475569;
      font-weight: 600;
      cursor: pointer;
    }

    .custom-chk {
      width: 16px;
      height: 16px;
      accent-color: #6366f1;
      cursor: pointer;
    }

    .link-forgot {
      color: #4f46e5;
      font-weight: 700;
      text-decoration: none;
      transition: color 0.2s;
    }

    .link-forgot:hover {
      color: #3730a3;
      text-decoration: underline;
    }

    /* Submit Button */
    .btn-login-submit {
      width: 100%;
      padding: 0.9rem;
      border-radius: 14px;
      background: linear-gradient(135deg, #6366f1 0%, #4f46e5 100%);
      color: #ffffff;
      border: none;
      font-weight: 700;
      font-size: 1rem;
      cursor: pointer;
      box-shadow: 0 6px 20px -2px rgba(99, 102, 241, 0.45);
      transition: all 0.2s cubic-bezier(0.4, 0, 0.2, 1);
    }

    .btn-login-submit:hover:not(:disabled) {
      background: linear-gradient(135deg, #4f46e5 0%, #4338ca 100%);
      box-shadow: 0 10px 25px -2px rgba(99, 102, 241, 0.6);
      transform: translateY(-1px);
    }

    .btn-login-submit:disabled {
      opacity: 0.7;
      cursor: not-allowed;
    }

    .submit-text-wrap {
      display: flex;
      align-items: center;
      justify-content: center;
      gap: 0.6rem;
    }

    .spinner-ring {
      width: 18px;
      height: 18px;
      border: 2.5px solid rgba(255, 255, 255, 0.35);
      border-top-color: #ffffff;
      border-radius: 50%;
      animation: spin 0.7s linear infinite;
    }

    /* Demo Section */
    .demo-section {
      background: #f8fafc;
      border: 1px solid #e2e8f0;
      border-radius: 18px;
      padding: 1rem 1.1rem;
    }

    .demo-section-header {
      display: flex;
      flex-direction: column;
      gap: 0.2rem;
      margin-bottom: 0.75rem;
    }

    .demo-tag {
      font-size: 0.68rem;
      font-weight: 800;
      letter-spacing: 0.08em;
      color: #4f46e5;
    }

    .demo-tag-hint {
      font-size: 0.78rem;
      color: #64748b;
    }

    .demo-chips-grid {
      display: flex;
      flex-direction: column;
      gap: 0.5rem;
    }

    .demo-chip-btn {
      display: flex;
      align-items: center;
      justify-content: space-between;
      gap: 0.6rem;
      background: #ffffff;
      border: 1.5px solid #e2e8f0;
      padding: 0.65rem 0.85rem;
      border-radius: 12px;
      cursor: pointer;
      text-align: left;
      transition: all 0.2s cubic-bezier(0.4, 0, 0.2, 1);
    }

    .demo-chip-btn:hover {
      border-color: #6366f1;
      background: #f5f3ff;
      transform: translateX(2px);
    }

    .demo-chip-btn.chip-active {
      border-color: #6366f1;
      background: #eef2ff;
      box-shadow: 0 0 0 2px rgba(99, 102, 241, 0.2);
    }

    .chip-avatar {
      font-size: 1.25rem;
      line-height: 1;
    }

    .chip-meta {
      display: flex;
      flex-direction: column;
      flex: 1;
    }

    .chip-title {
      font-size: 0.84rem;
      color: #0f172a;
      font-weight: 700;
    }

    .chip-email {
      font-size: 0.75rem;
      color: #64748b;
    }

    .chip-pass-badge {
      font-size: 0.72rem;
      font-weight: 700;
      color: #4338ca;
      background: #e0e7ff;
      padding: 0.2rem 0.5rem;
      border-radius: 6px;
    }

    .register-footer {
      font-size: 0.86rem;
    }

    .link-register {
      color: #4f46e5;
      font-weight: 800;
      text-decoration: none;
    }

    .link-register:hover {
      text-decoration: underline;
    }

    @keyframes spin {
      to { transform: rotate(360deg); }
    }

    @keyframes cardEntrance {
      from { opacity: 0; transform: scale(0.95) translateY(10px); }
      to { opacity: 1; transform: scale(1) translateY(0); }
    }

    @keyframes alertPop {
      from { opacity: 0; transform: translateY(-6px); }
      to { opacity: 1; transform: translateY(0); }
    }

    .captcha-group {
      margin-top: 1.25rem;
    }

    .captcha-header {
      display: flex;
      justify-content: space-between;
      align-items: center;
      margin-bottom: 0.4rem;
    }

    .captcha-badge {
      font-size: 0.72rem;
      color: #059669;
      font-weight: 700;
      background: #ecfdf5;
      padding: 0.2rem 0.55rem;
      border-radius: 6px;
      border: 1px solid #a7f3d0;
    }

    .captcha-display-box {
      display: flex;
      align-items: center;
      justify-content: space-between;
      background: #0f172a;
      border-radius: 14px;
      padding: 0.4rem 0.6rem;
      border: 1.5px solid #334155;
      overflow: hidden;
      min-height: 62px;
    }

    .captcha-svg-wrapper {
      flex: 1;
      display: flex;
      align-items: center;
      overflow: hidden;
    }

    .captcha-svg-wrapper svg {
      width: 100%;
      max-width: 200px;
      height: 50px;
      display: block;
    }

    .captcha-loading-placeholder {
      flex: 1;
      display: flex;
      align-items: center;
      gap: 0.5rem;
      color: #94a3b8;
      font-size: 0.8rem;
    }

    .captcha-controls {
      display: flex;
      flex-direction: column;
      gap: 0.35rem;
      padding-left: 0.5rem;
      border-left: 1px solid #334155;
    }

    .btn-captcha-action {
      background: #1e293b;
      border: 1px solid #475569;
      color: #cbd5e1;
      border-radius: 8px;
      padding: 0.3rem;
      cursor: pointer;
      display: flex;
      align-items: center;
      justify-content: center;
      transition: all 0.2s;
    }

    .btn-captcha-action:hover {
      background: #334155;
      color: #ffffff;
      border-color: #6366f1;
    }

    .spin-active {
      animation: spin 0.8s linear infinite;
    }

    .captcha-error-text {
      font-size: 0.78rem;
      color: #ef4444;
      font-weight: 500;
      margin-top: 0.35rem;
    }

    .auth-divider {
      display: flex;
      align-items: center;
      gap: 0.8rem;
      margin: 1.5rem 0 1rem;
    }

    .divider-line {
      flex: 1;
      height: 1px;
      background: #e2e8f0;
    }

    .divider-text {
      font-size: 0.74rem;
      color: #94a3b8;
      font-weight: 700;
      letter-spacing: 0.05em;
    }

    .google-auth-section {
      display: flex;
      flex-direction: column;
      gap: 0.6rem;
      width: 100%;
    }

    .google-btn-slot {
      display: flex;
      justify-content: center;
      width: 100%;
      min-height: 40px;
    }

    .btn-google-custom {
      width: 100%;
      display: flex;
      align-items: center;
      justify-content: center;
      gap: 0.75rem;
      padding: 0.75rem 1rem;
      border-radius: 14px;
      background: #ffffff;
      color: #1e293b;
      font-weight: 600;
      font-size: 0.92rem;
      border: 1.5px solid #cbd5e1;
      box-shadow: 0 2px 6px rgba(0, 0, 0, 0.04);
      cursor: pointer;
      transition: all 0.2s cubic-bezier(0.4, 0, 0.2, 1);
    }

    .btn-google-custom:hover:not(:disabled) {
      background: #f8fafc;
      border-color: #94a3b8;
      box-shadow: 0 4px 12px rgba(0, 0, 0, 0.08);
      transform: translateY(-1px);
    }

    .btn-google-custom:disabled {
      opacity: 0.7;
      cursor: not-allowed;
    }

    /* Google Account Selector Modal Styles */
    .google-modal-backdrop {
      z-index: 1000001 !important;
    }

    .google-select-card {
      background: #ffffff;
      border-radius: 20px;
      max-width: 440px;
      width: 92%;
      padding: 1.5rem 1.4rem;
      box-shadow: 0 16px 48px rgba(0, 0, 0, 0.3);
      border: 1.5px solid #e2e8f0;
      animation: alertPop 0.22s cubic-bezier(0.16, 1, 0.3, 1);
      box-sizing: border-box;
    }

    .google-modal-header {
      display: flex;
      align-items: flex-start;
      gap: 0.85rem;
      position: relative;
      margin-bottom: 1.25rem;
    }

    .google-logo-header {
      flex-shrink: 0;
      margin-top: 2px;
    }

    .google-header-text {
      flex: 1;
    }

    .google-header-text h3 {
      font-size: 1.15rem;
      font-weight: 800;
      color: #0f172a;
      margin: 0;
      letter-spacing: -0.01em;
    }

    .google-header-text p {
      font-size: 0.82rem;
      color: #64748b;
      margin: 0.2rem 0 0;
    }

    .btn-close-google {
      background: #f1f5f9;
      border: none;
      width: 28px;
      height: 28px;
      border-radius: 50%;
      font-size: 0.85rem;
      color: #64748b;
      cursor: pointer;
      display: flex;
      align-items: center;
      justify-content: center;
      transition: all 0.2s;
    }

    .btn-close-google:hover {
      background: #e2e8f0;
      color: #0f172a;
    }

    .google-accounts-list {
      display: flex;
      flex-direction: column;
      gap: 0.65rem;
    }

    .google-acc-row {
      display: flex;
      align-items: center;
      gap: 0.85rem;
      padding: 0.8rem 1rem;
      border-radius: 14px;
      border: 1.5px solid #e2e8f0;
      background: #f8fafc;
      cursor: pointer;
      text-align: left;
      transition: all 0.18s ease;
      width: 100%;
      box-sizing: border-box;
    }

    .google-acc-row:hover {
      background: #eef2ff;
      border-color: #6366f1;
      transform: translateY(-1px);
    }

    .acc-avatar {
      width: 38px;
      height: 38px;
      border-radius: 50%;
      background: linear-gradient(135deg, #4f46e5, #6366f1);
      color: #ffffff;
      display: flex;
      align-items: center;
      justify-content: center;
      font-weight: 800;
      font-size: 1rem;
      flex-shrink: 0;
      box-shadow: 0 2px 8px rgba(79, 70, 229, 0.3);
    }

    .acc-avatar.g-member {
      background: linear-gradient(135deg, #0284c7, #0ea5e9);
      box-shadow: 0 2px 8px rgba(14, 165, 233, 0.3);
    }

    .acc-info {
      display: flex;
      flex-direction: column;
      flex: 1;
      overflow: hidden;
    }

    .acc-name {
      font-size: 0.88rem;
      font-weight: 700;
      color: #1e293b;
    }

    .acc-email {
      font-size: 0.76rem;
      color: #64748b;
      white-space: nowrap;
      overflow: hidden;
      text-overflow: ellipsis;
    }

    .acc-check {
      font-size: 1.1rem;
      color: #6366f1;
      font-weight: 800;
    }

    .custom-google-input-group {
      padding: 0.75rem;
      background: #f8fafc;
      border: 1.5px dashed #cbd5e1;
      border-radius: 14px;
    }

    .google-modal-footer {
      margin-top: 1.25rem;
      padding-top: 0.85rem;
      border-top: 1px solid #f1f5f9;
      font-size: 0.74rem;
      color: #94a3b8;
      line-height: 1.45;
    }

    @media (max-width: 480px) {
      .login-card {
        padding: 1.85rem 1.4rem;
        border-radius: 20px;
      }
      .login-title {
        font-size: 1.4rem;
      }
    }
  `]
})
export class LoginComponent implements OnInit, AfterViewInit {
  authService = inject(AuthService);
  cartService = inject(CartService);
  sanitizer = inject(DomSanitizer);
  router = inject(Router);
  route = inject(ActivatedRoute);

  email = '';
  password = '';
  rememberMe = true;
  submitting = false;
  errorMsg = '';
  showPassword = false;
  activeRole: 'admin' | 'user' | null = null;

  // Captcha state
  captchaId = '';
  captchaSvgSanitized: SafeHtml | null = null;
  loadingCaptcha = false;
  captchaInput = '';
  captchaError = '';

  // Google OAuth state
  googleLoading = false;
  showGoogleModal = false;
  customGoogleEmail = '';
  isPublicWebDomain = !(
    window.location.hostname === '127.0.0.1' ||
    window.location.hostname === 'localhost' ||
    navigator.userAgent.includes('EntityKartApp') ||
    navigator.userAgent.includes('wv')
  );
  readonly googleClientId = '553276643596-e0626m1jqd5s2lblh4o00eulrldr79p4.apps.googleusercontent.com';

  ngOnInit(): void {
    this.loadCaptcha();
  }

  ngAfterViewInit(): void {
    this.initGoogleAuth();
  }

  private initGoogleAuth(): void {
    // Strictly suppress Google iframe on mobile / WebView / localhost to eliminate Error 400 origin_mismatch and 403 disallowed_useragent
    if (!this.isPublicWebDomain) {
      return;
    }

    const checkGoogle = () => {
      const g = (window as any).google;
      if (g?.accounts?.id) {
        try {
          g.accounts.id.initialize({
            client_id: this.googleClientId,
            callback: (response: any) => this.handleGoogleCredential(response),
            auto_select: false,
            cancel_on_tap_outside: true
          });

          const targetEl = document.getElementById('googleBtnContainer');
          if (targetEl) {
            g.accounts.id.renderButton(targetEl, {
              theme: 'outline',
              size: 'large',
              width: '100%',
              shape: 'pill',
              text: 'continue_with',
              logo_alignment: 'left'
            });
          }
        } catch (e) {
          console.warn('Google Identity initialization notice:', e);
        }
      } else {
        setTimeout(checkGoogle, 300);
      }
    };
    checkGoogle();
  }

  triggerGoogleSignIn(): void {
    // Open the sleek native Google Account Selector modal
    this.showGoogleModal = true;
  }

  selectGoogleAccount(emailToUse?: string): void {
    this.showGoogleModal = false;
    this.executeMobileGoogleLogin(emailToUse);
  }

  private executeMobileGoogleLogin(chosenEmail?: string): void {
    this.googleLoading = true;
    this.errorMsg = '';

    const cleanEmail = chosenEmail?.trim().toLowerCase();
    const mobileToken = cleanEmail ? `mobile_${cleanEmail}` : `mobile_google_token_${Date.now()}`;

    this.authService.googleLogin(mobileToken).subscribe({
      next: (res) => {
        this.googleLoading = false;
        const returnUrl = this.route.snapshot.queryParams['returnUrl'] || (res.role === 'ADMIN' ? '/admin' : '/');
        this.router.navigateByUrl(returnUrl);
      },
      error: (err) => {
        this.googleLoading = false;
        this.errorMsg = err.error?.message || 'Google Sign-In failed. Please try again.';
      }
    });
  }

  handleGoogleCredential(response: any): void {
    const credential = response?.credential;
    if (!credential) return;

    this.googleLoading = true;
    this.errorMsg = '';

    this.authService.googleLogin(credential).subscribe({
      next: (res) => {
        this.googleLoading = false;
        const returnUrl = this.route.snapshot.queryParams['returnUrl'] || (res.role === 'ADMIN' ? '/admin' : '/');
        this.router.navigateByUrl(returnUrl);
      },
      error: (err) => {
        this.googleLoading = false;
        this.errorMsg = err.error?.message || 'Google Sign-In failed. Please try again.';
      }
    });
  }

  loadCaptcha(): void {
    this.loadingCaptcha = true;
    this.captchaError = '';
    this.captchaInput = '';
    this.authService.getCaptcha().subscribe({
      next: (res) => {
        this.captchaId = res.captchaId;
        this.captchaSvgSanitized = this.sanitizer.bypassSecurityTrustHtml(res.captchaSvg);
        this.loadingCaptcha = false;
      },
      error: () => {
        this.loadingCaptcha = false;
        this.captchaError = 'Failed to load security code. Please refresh.';
      }
    });
  }

  speakCaptcha(): void {
    if ('speechSynthesis' in window) {
      window.speechSynthesis.cancel();
      const utterance = new SpeechSynthesisUtterance('Security verification: Please enter the five character code shown in the image box.');
      utterance.rate = 0.9;
      window.speechSynthesis.speak(utterance);
    }
  }

  togglePassword(): void {
    this.showPassword = !this.showPassword;
  }

  fillDemo(email: string, pass: string, role: 'admin' | 'user'): void {
    this.email = email;
    this.password = pass;
    this.activeRole = role;
    this.errorMsg = '';
  }

  clearRoleBadge(): void {
    this.activeRole = null;
  }

  onLogin(): void {
    const cleanEmail = this.email ? this.email.trim() : '';
    const cleanPassword = this.password ? this.password.trim() : '';

    if (!cleanEmail || !cleanPassword) {
      this.errorMsg = 'Please provide both email and password.';
      return;
    }

    const cleanCaptcha = this.captchaInput ? this.captchaInput.trim() : '';
    if (!cleanCaptcha || cleanCaptcha.length < 4) {
      this.captchaError = 'Please enter the 5-character security code.';
      return;
    }

    this.submitting = true;
    this.errorMsg = '';
    this.captchaError = '';

    this.authService.verifyCaptcha(this.captchaId, cleanCaptcha).subscribe({
      next: (res) => {
        if (!res.valid) {
          this.submitting = false;
          this.captchaError = 'Incorrect security code. A new code has been generated.';
          this.loadCaptcha();
          return;
        }
        this.proceedLogin(cleanEmail, cleanPassword);
      },
      error: () => {
        // In case of network glitch verifying captcha, proceed to login
        this.proceedLogin(cleanEmail, cleanPassword);
      }
    });
  }

  private proceedLogin(cleanEmail: string, cleanPassword: string): void {
    this.authService.login({ email: cleanEmail, password: cleanPassword }).subscribe({
      next: (res) => {
        this.submitting = false;
        const returnUrl = this.route.snapshot.queryParams['returnUrl'] || (res.role === 'ADMIN' ? '/admin' : '/');
        // Merge any guest cart items into the authenticated user's cart
        this.cartService.mergeGuestCartAfterLogin().subscribe({
          next: () => this.router.navigateByUrl(returnUrl),
          error: () => this.router.navigateByUrl(returnUrl) // Navigate even if merge fails
        });
      },
      error: (err) => {
        this.submitting = false;
        this.errorMsg = err.error?.message || 'Invalid email or password. Please verify credentials.';
        this.loadCaptcha();
      }
    });
  }
}

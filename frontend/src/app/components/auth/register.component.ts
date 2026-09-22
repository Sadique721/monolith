import { Component, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterModule, Router } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { AuthService } from '../../services/auth.service';
import { UserService } from '../../services/user.service';

@Component({
  selector: 'app-register',
  standalone: true,
  imports: [CommonModule, RouterModule, FormsModule],
  template: `
    <div class="register-wrapper">
      <div class="register-card">
        <div class="register-accent-bar"></div>

        <div class="register-header text-center">
          <div class="security-badge">
            <span class="pulse-dot"></span>
            <span class="badge-text">JOIN ENTITYKART</span>
          </div>
          <h1 class="register-title">Create Customer Account</h1>
          <p class="register-subtitle">Register your details in EntityKart database</p>
        </div>

        <div *ngIf="errorMsg" class="register-error-alert" role="alert">
          <div class="alert-icon-wrap">
            <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
              <circle cx="12" cy="12" r="10"></circle>
              <line x1="12" y1="8" x2="12" y2="12"></line>
              <line x1="12" y1="16" x2="12.01" y2="16"></line>
            </svg>
          </div>
          <div class="alert-text-wrap">
            <strong class="alert-title">Registration Issue</strong>
            <span class="alert-desc">{{ errorMsg }}</span>
          </div>
          <button type="button" class="alert-dismiss-btn" (click)="errorMsg = ''">✕</button>
        </div>

        <form (ngSubmit)="onRegister()" class="register-form">
          <div class="input-field-group">
            <label class="field-label" for="reg-name">Full Name</label>
            <div class="field-input-box">
              <span class="field-icon">
                <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                  <path d="M20 21v-2a4 4 0 0 0-4-4H8a4 4 0 0 0-4 4v2"></path>
                  <circle cx="12" cy="7" r="4"></circle>
                </svg>
              </span>
              <input id="reg-name" type="text" [(ngModel)]="name" name="name" required class="field-input" placeholder="Enter your full name" />
            </div>
          </div>

          <div class="input-field-group mt-3">
            <label class="field-label" for="reg-email">Email Address</label>
            <div class="field-input-box">
              <span class="field-icon">
                <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                  <path d="M4 4h16c1.1 0 2 .9 2 2v12c0 1.1-.9 2-2 2H4c-1.1 0-2-.9-2-2V6c0-1.1.9-2 2-2z"></path>
                  <polyline points="22,6 12,13 2,6"></polyline>
                </svg>
              </span>
              <input id="reg-email" type="email" [(ngModel)]="email" name="email" required class="field-input" placeholder="Enter your email address" />
            </div>
          </div>

          <div class="input-field-group mt-3">
            <label class="field-label" for="reg-contact">Mobile Contact Number</label>
            <div class="field-input-box">
              <span class="field-icon">
                <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                  <path d="M22 16.92v3a2 2 0 0 1-2.18 2 19.79 19.79 0 0 1-8.63-3.07 19.5 19.5 0 0 1-6-6 19.79 19.79 0 0 1-3.07-8.67A2 2 0 0 1 4.11 2h3a2 2 0 0 1 2 1.72 12.84 12.84 0 0 0 .7 2.81 2 2 0 0 1-.45 2.11L8.09 9.91a16 16 0 0 0 6 6l1.27-1.27a2 2 0 0 1 2.11-.45 12.84 12.84 0 0 0 2.81.7A2 2 0 0 1 22 16.92z"></path>
                </svg>
              </span>
              <input id="reg-contact" type="text" [(ngModel)]="contactNum" name="contactNum" class="field-input" placeholder="Enter 10-digit mobile number" />
            </div>
          </div>

          <div class="input-field-group mt-3">
            <div class="photo-header-row">
              <label class="field-label mb-0" for="reg-photo">Profile Photo <span style="font-size:11px;color:#94a3b8;font-weight:normal;">(for VIP badge)</span></label>
              <span class="cloudinary-badge">☁️ Cloudinary Direct CDN</span>
            </div>

            <!-- Thumbnail Preview Box when photo is uploaded -->
            <div *ngIf="profilePicURL" class="avatar-preview-container">
              <div class="avatar-thumb-wrap">
                <img [src]="profilePicURL" alt="Profile Preview" class="avatar-thumb" />
              </div>
              <div class="avatar-actions-wrap">
                <span class="badge-cdn-active">✓ Stored on Cloudinary</span>
                <button type="button" class="btn-remove-photo" (click)="removeAvatar()">
                  <svg width="13" height="13" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                    <line x1="18" y1="6" x2="6" y2="18"></line>
                    <line x1="6" y1="6" x2="18" y2="18"></line>
                  </svg>
                  Remove Photo
                </button>
              </div>
            </div>

            <!-- Cloudinary Direct Upload Dropzone (visible when no photo uploaded) -->
            <div
              *ngIf="!profilePicURL"
              class="avatar-dropzone"
              [class.dragging]="isDragging"
              [class.uploading]="uploadingAvatar"
              (dragover)="onDragOver($event)"
              (dragleave)="onDragLeave($event)"
              (drop)="onFileDrop($event)"
            >
              <input
                type="file"
                accept="image/*"
                id="regAvatarUpload"
                class="hidden-file-input"
                (change)="onAvatarSelected($event)"
                [disabled]="uploadingAvatar"
              />
              <label for="regAvatarUpload" class="dropzone-label">
                <div *ngIf="!uploadingAvatar" class="dropzone-inner">
                  <div class="upload-icon-box">📸</div>
                  <div class="dropzone-title">Click to choose photo or drag & drop</div>
                  <div class="dropzone-subtitle">Directly stored on Cloudinary & linked to VIP Profile</div>
                </div>
                <div *ngIf="uploadingAvatar" class="dropzone-inner uploading">
                  <div class="spinner-ring" style="border-top-color: #6366f1; border-color: rgba(99,102,241,0.25); width: 22px; height: 22px;"></div>
                  <div class="dropzone-title" style="color: #6366f1; font-weight: 700;">Uploading to Cloudinary CDN...</div>
                </div>
              </label>
            </div>

            <div *ngIf="avatarUploadError" class="avatar-error-msg">
              ⚠️ {{ avatarUploadError }}
            </div>

            <!-- Direct URL fallback -->
            <div class="field-input-box mt-2" *ngIf="!profilePicURL">
              <span class="field-icon">
                <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                  <path d="M10 13a5 5 0 0 0 7.54.54l3-3a5 5 0 0 0-7.07-7.07l-1.72 1.71"></path>
                  <path d="M14 11a5 5 0 0 0-7.54-.54l-3 3a5 5 0 0 0 7.07 7.07l1.71-1.71"></path>
                </svg>
              </span>
              <input
                id="reg-photo"
                type="url"
                [(ngModel)]="profilePicURL"
                name="profilePicURL"
                class="field-input text-xs"
                placeholder="Or paste direct image URL if preferred"
              />
            </div>
          </div>

          <!-- Password with Eye Toggle -->
          <div class="input-field-group mt-3">
            <label class="field-label" for="reg-password">Password</label>
            <div class="field-input-box">
              <span class="field-icon">
                <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                  <rect x="3" y="11" width="18" height="11" rx="2" ry="2"></rect>
                  <path d="M7 11V7a5 5 0 0 1 10 0v4"></path>
                </svg>
              </span>
              <input
                id="reg-password"
                [type]="showPassword ? 'text' : 'password'"
                [(ngModel)]="password"
                name="password"
                required
                class="field-input has-suffix"
                placeholder="Create a strong password"
              />
              <button
                type="button"
                class="btn-eye-toggle"
                (click)="showPassword = !showPassword"
                [attr.aria-label]="showPassword ? 'Hide password' : 'Show password'"
                [title]="showPassword ? 'Hide password' : 'Show password'"
              >
                <svg *ngIf="!showPassword" width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                  <path d="M1 12s4-8 11-8 11 8 11 8-4 8-11 8-11-8-11-8z"></path>
                  <circle cx="12" cy="12" r="3"></circle>
                </svg>
                <svg *ngIf="showPassword" width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                  <path d="M17.94 17.94A10.07 10.07 0 0 1 12 20c-7 0-11-8-11-8a18.45 18.45 0 0 1 5.06-5.94M9.9 4.24A9.12 9.12 0 0 1 12 4c7 0 11 8 11 8a18.5 18.5 0 0 1-2.16 3.19m-6.72-1.07a3 3 0 1 1-4.24-4.24"></path>
                  <line x1="1" y1="1" x2="23" y2="23"></line>
                </svg>
              </button>
            </div>
            <div class="field-hint-row" *ngIf="showPassword">
              <span class="text-hint">Password is visible: <strong>{{ password }}</strong></span>
            </div>
          </div>

          <button type="submit" class="btn-register-submit mt-5" [disabled]="submitting">
            <span *ngIf="!submitting" class="submit-text-wrap">
              <span>Register & Sign In</span>
              <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round">
                <line x1="5" y1="12" x2="19" y2="12"></line>
                <polyline points="12 5 19 12 12 19"></polyline>
              </svg>
            </span>
            <span *ngIf="submitting" class="submit-text-wrap">
              <span class="spinner-ring"></span>
              <span>Creating Account...</span>
            </span>
          </button>
        </form>

        <div class="login-footer text-center mt-5">
          <span class="text-muted">Already have an account? </span>
          <a routerLink="/login" class="link-login">Sign In Here</a>
        </div>
      </div>
    </div>
  `,
  styles: [`
    .register-wrapper {
      min-height: 80vh;
      display: flex;
      align-items: center;
      justify-content: center;
      padding: 2rem 1rem;
    }

    .register-card {
      position: relative;
      width: 100%;
      max-width: 480px;
      background: rgba(255, 255, 255, 0.95);
      backdrop-filter: blur(20px);
      -webkit-backdrop-filter: blur(20px);
      border-radius: 28px;
      padding: 2.5rem 2.25rem 2.25rem;
      box-shadow: 0 25px 65px -12px rgba(15, 23, 42, 0.18), 0 0 0 1px rgba(226, 232, 240, 0.85);
      box-sizing: border-box;
      animation: cardEntrance 0.35s cubic-bezier(0.16, 1, 0.3, 1);
    }

    .register-accent-bar {
      position: absolute;
      top: 0;
      left: 0;
      right: 0;
      height: 5px;
      background: linear-gradient(90deg, #6366f1 0%, #8b5cf6 50%, #ec4899 100%);
      border-radius: 28px 28px 0 0;
    }

    .register-header {
      margin-bottom: 1.5rem;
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

    .register-title {
      font-size: 1.55rem;
      font-weight: 800;
      color: #0f172a;
      letter-spacing: -0.02em;
      margin: 0 0 0.3rem;
    }

    .register-subtitle {
      font-size: 0.88rem;
      color: #64748b;
      margin: 0;
    }

    .register-error-alert {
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

    .alert-icon-wrap { color: #ef4444; flex-shrink: 0; margin-top: 2px; }
    .alert-text-wrap { display: flex; flex-direction: column; flex: 1; }
    .alert-title { font-size: 0.85rem; font-weight: 700; color: #991b1b; }
    .alert-desc { font-size: 0.8rem; color: #b91c1c; margin-top: 1px; }
    .alert-dismiss-btn { background: transparent; border: none; color: #991b1b; font-size: 1rem; cursor: pointer; }

    .input-field-group { display: flex; flex-direction: column; gap: 0.3rem; }
    .field-label { font-size: 0.84rem; font-weight: 700; color: #334155; }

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
    }

    .field-input {
      width: 100%;
      padding: 0.75rem 1rem 0.75rem 2.6rem;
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

    .field-input.has-suffix { padding-right: 3.1rem; }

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

    .btn-eye-toggle:hover { background: #e2e8f0; color: #0f172a; }

    .field-hint-row { margin-top: 0.25rem; padding-left: 0.5rem; }
    .text-hint { font-size: 0.78rem; color: #059669; }

    .btn-register-submit {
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

    .btn-register-submit:hover:not(:disabled) {
      background: linear-gradient(135deg, #4f46e5 0%, #4338ca 100%);
      box-shadow: 0 10px 25px -2px rgba(99, 102, 241, 0.6);
      transform: translateY(-1px);
    }

    .btn-register-submit:disabled { opacity: 0.7; cursor: not-allowed; }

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

    .photo-header-row {
      display: flex;
      justify-content: space-between;
      align-items: center;
      margin-bottom: 0.4rem;
    }

    .cloudinary-badge {
      font-size: 0.72rem;
      color: #6366f1;
      font-weight: 700;
      background: rgba(99, 102, 241, 0.08);
      padding: 0.2rem 0.55rem;
      border-radius: 6px;
      border: 1px solid rgba(99, 102, 241, 0.2);
    }

    .avatar-preview-container {
      display: flex;
      align-items: center;
      gap: 1rem;
      padding: 0.75rem 1rem;
      background: #f8fafc;
      border: 1.5px solid #e2e8f0;
      border-radius: 16px;
      margin-bottom: 0.4rem;
    }

    .avatar-thumb-wrap {
      width: 56px;
      height: 56px;
      border-radius: 50%;
      overflow: hidden;
      border: 2px solid #6366f1;
      box-shadow: 0 4px 12px rgba(99, 102, 241, 0.25);
      flex-shrink: 0;
    }

    .avatar-thumb {
      width: 100%;
      height: 100%;
      object-fit: cover;
    }

    .avatar-actions-wrap {
      display: flex;
      flex-direction: column;
      gap: 0.35rem;
    }

    .badge-cdn-active {
      font-size: 0.75rem;
      font-weight: 700;
      color: #059669;
      background: #ecfdf5;
      border: 1px solid #a7f3d0;
      padding: 0.2rem 0.6rem;
      border-radius: 12px;
      width: fit-content;
    }

    .btn-remove-photo {
      display: inline-flex;
      align-items: center;
      gap: 0.3rem;
      padding: 0.25rem 0.6rem;
      font-size: 0.75rem;
      font-weight: 600;
      color: #ef4444;
      background: #fef2f2;
      border: 1px solid #fecaca;
      border-radius: 8px;
      cursor: pointer;
      width: fit-content;
      transition: all 0.2s;
    }

    .btn-remove-photo:hover {
      background: #fee2e2;
      color: #b91c1c;
    }

    .avatar-dropzone {
      position: relative;
      border: 2px dashed #cbd5e1;
      background: #f8fafc;
      border-radius: 16px;
      padding: 1.25rem 1rem;
      text-align: center;
      cursor: pointer;
      transition: all 0.25s ease;
    }

    .avatar-dropzone:hover, .avatar-dropzone.dragging {
      border-color: #6366f1;
      background: rgba(99, 102, 241, 0.04);
      transform: translateY(-1px);
    }

    .avatar-dropzone.uploading {
      border-color: #6366f1;
      background: #f1f5f9;
      cursor: wait;
    }

    .hidden-file-input {
      position: absolute;
      width: 1px;
      height: 1px;
      padding: 0;
      margin: -1px;
      overflow: hidden;
      clip: rect(0, 0, 0, 0);
      border: 0;
    }

    .dropzone-label {
      display: block;
      cursor: pointer;
      width: 100%;
      margin: 0;
    }

    .dropzone-inner {
      display: flex;
      flex-direction: column;
      align-items: center;
      gap: 0.3rem;
    }

    .upload-icon-box {
      font-size: 1.6rem;
      margin-bottom: 0.2rem;
    }

    .dropzone-title {
      font-size: 0.86rem;
      font-weight: 600;
      color: #334155;
    }

    .dropzone-subtitle {
      font-size: 0.72rem;
      color: #64748b;
    }

    .avatar-error-msg {
      font-size: 0.78rem;
      color: #ef4444;
      font-weight: 500;
      margin-top: 0.35rem;
    }

    .text-xs { font-size: 0.8rem !important; }

    .login-footer { font-size: 0.86rem; }
    .link-login { color: #4f46e5; font-weight: 800; text-decoration: none; }
    .link-login:hover { text-decoration: underline; }

    @keyframes spin { to { transform: rotate(360deg); } }
    @keyframes cardEntrance { from { opacity: 0; transform: scale(0.95) translateY(10px); } to { opacity: 1; transform: scale(1) translateY(0); } }
    @keyframes alertPop { from { opacity: 0; transform: translateY(-6px); } to { opacity: 1; transform: translateY(0); } }
  `]
})
export class RegisterComponent {
  authService = inject(AuthService);
  userService = inject(UserService);
  router = inject(Router);

  name = '';
  email = '';
  contactNum = '';
  password = '';
  profilePicURL = '';
  submitting = false;
  uploadingAvatar = false;
  avatarUploadError = '';
  isDragging = false;
  errorMsg = '';
  showPassword = false;

  onAvatarSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    if (!input.files || input.files.length === 0) return;
    this.uploadAvatarFile(input.files[0]);
  }

  onDragOver(event: DragEvent): void {
    event.preventDefault();
    event.stopPropagation();
    this.isDragging = true;
  }

  onDragLeave(event: DragEvent): void {
    event.preventDefault();
    event.stopPropagation();
    this.isDragging = false;
  }

  onFileDrop(event: DragEvent): void {
    event.preventDefault();
    event.stopPropagation();
    this.isDragging = false;
    if (event.dataTransfer?.files && event.dataTransfer.files.length > 0) {
      this.uploadAvatarFile(event.dataTransfer.files[0]);
    }
  }

  private uploadAvatarFile(file: File): void {
    if (!file.type.startsWith('image/')) {
      this.avatarUploadError = 'Please select a valid image file (PNG, JPG, WEBP, etc.)';
      return;
    }

    this.uploadingAvatar = true;
    this.avatarUploadError = '';

    this.userService.uploadAvatar(file).subscribe({
      next: (res) => {
        this.profilePicURL = res.url;
        this.uploadingAvatar = false;
      },
      error: (err) => {
        this.uploadingAvatar = false;
        this.avatarUploadError = err.error?.message || 'Avatar upload failed. Please try again or paste image URL.';
      }
    });
  }

  removeAvatar(): void {
    this.profilePicURL = '';
    this.avatarUploadError = '';
  }

  onRegister(): void {
    const cleanName = this.name ? this.name.trim() : '';
    const cleanEmail = this.email ? this.email.trim().toLowerCase() : '';
    const cleanPass = this.password ? this.password.trim() : '';
    const cleanPhoto = this.profilePicURL ? this.profilePicURL.trim() : '';

    if (!cleanName || !cleanEmail || !cleanPass) {
      this.errorMsg = 'Please provide name, email, and password.';
      return;
    }

    const rawContact = this.contactNum ? this.contactNum.trim() : '';
    const cleanPhone = rawContact.replace(/[^0-9]/g, '');
    if (rawContact && cleanPhone.length < 10) {
      this.errorMsg = 'Please enter a valid 10-digit mobile number.';
      return;
    }

    this.submitting = true;
    this.errorMsg = '';

    this.authService.register({
      name: cleanName,
      email: cleanEmail,
      password: cleanPass,
      contactNum: cleanPhone ? cleanPhone.slice(-10) : undefined,
      profilePicURL: cleanPhoto ? cleanPhoto : undefined
    } as any).subscribe({
      next: () => {
        this.authService.login({ email: cleanEmail, password: cleanPass }).subscribe({
          next: () => {
            this.submitting = false;
            this.router.navigate(['/']);
          },
          error: () => {
            this.submitting = false;
            this.router.navigate(['/login']);
          }
        });
      },
      error: (err) => {
        this.submitting = false;
        this.errorMsg = err.error?.message || 'Registration failed. Please check your details.';
      }
    });
  }
}

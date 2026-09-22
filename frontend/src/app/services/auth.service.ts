import { Injectable, signal, computed } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Router } from '@angular/router';
import { Observable, Subject, tap } from 'rxjs';
import { User } from '../models/user.model';
import { environment } from '../../environments/environment';

export interface LoginRequest {
  email: string;
  password: string;
  rememberMe?: boolean;
}

export interface LoginResponse {
  token: string;
  tokenType: string;
  userId: number;
  name: string;
  email: string;
  role: string;
  profilePicURL?: string;
  expiresIn: number;
  refreshToken?: string;
}

export interface RegisterRequest {
  name: string;
  email: string;
  password: string;
  contactNum?: string;
  gender?: string;
  role?: string;
  profilePicURL?: string;
}

@Injectable({
  providedIn: 'root'
})
export class AuthService {
  private apiUrl = `${environment.apiUrl}/users`;
  private authUrl = `${environment.apiUrl}/auth`;

  /** Reactive event bus for session teardown & bootstrap without circular dependencies */
  readonly authEvents$ = new Subject<'LOGIN' | 'LOGOUT'>();

  currentUser = signal<User | null>(this.getStoredUser());
  token = signal<string | null>(localStorage.getItem('token'));

  isLoggedIn = computed(() => !!this.token());
  isAdmin = computed(() => this.currentUser()?.role === 'ADMIN');

  constructor(private http: HttpClient, private router: Router) {}

  private getStoredUser(): User | null {
    const data = localStorage.getItem('user');
    try {
      return data ? JSON.parse(data) : null;
    } catch {
      return null;
    }
  }

  updateCurrentUser(partial: Partial<User>): void {
    const current = this.currentUser();
    if (current) {
      const updated = { ...current, ...partial };
      localStorage.setItem('user', JSON.stringify(updated));
      this.currentUser.set(updated);
    }
  }

  /** POST /api/users/register - returns UserDTO (not a login response) */
  register(userData: RegisterRequest): Observable<any> {
    return this.http.post<any>(`${this.apiUrl}/register`, userData);
  }

  /** POST /api/users/login - returns LoginResponse with token */
  login(credentials: LoginRequest): Observable<LoginResponse> {
    return this.http.post<LoginResponse>(`${this.apiUrl}/login`, credentials).pipe(
      tap(res => this.handleAuthSuccess(res))
    );
  }

  forgotPassword(identifier: string, channel: 'EMAIL' | 'SMS' | 'WHATSAPP' = 'EMAIL'): Observable<{ message: string }> {
    return this.http.post<{ message: string }>(
      `${this.apiUrl}/forgot-password?identifier=${encodeURIComponent(identifier)}&channel=${channel}`,
      {}
    );
  }

  resetPassword(payload: { token: string; newPassword: string }): Observable<{ message: string }> {
    return this.http.post<{ message: string }>(`${this.apiUrl}/reset-password`, payload);
  }

  refreshToken(): Observable<any> {
    const refreshToken = localStorage.getItem('refreshToken');
    if (!refreshToken) return new Observable(obs => obs.error('No refresh token'));
    return this.http.post<any>(`${this.authUrl}/refresh`, { refreshToken }).pipe(
      tap(res => {
        const newToken = res?.accessToken || res?.token;
        if (newToken) {
          localStorage.setItem('token', newToken);
          this.token.set(newToken);
        }
        if (res?.refreshToken) {
          localStorage.setItem('refreshToken', res.refreshToken);
        }
      })
    );
  }

  getCaptcha(): Observable<{ captchaId: string; captchaSvg: string }> {
    return this.http.get<{ captchaId: string; captchaSvg: string }>(`${this.authUrl}/captcha`);
  }

  verifyCaptcha(captchaId: string, answer: string): Observable<{ valid: boolean }> {
    return this.http.post<{ valid: boolean }>(`${this.authUrl}/verify-captcha`, { captchaId, answer });
  }

  googleLogin(credential: string): Observable<LoginResponse> {
    return this.http.post<LoginResponse>(`${this.authUrl}/google`, { credential }, { withCredentials: true }).pipe(
      tap(res => this.handleAuthSuccess(res))
    );
  }

  private handleAuthSuccess(res: LoginResponse): void {
    if (res.token) {
      localStorage.setItem('token', res.token);
      if (res.refreshToken) {
        localStorage.setItem('refreshToken', res.refreshToken);
      }
      const user: User = {
        id: res.userId,
        userId: res.userId,
        email: res.email,
        name: res.name,
        role: res.role as 'USER' | 'ADMIN',
        profilePicURL: res.profilePicURL
      };
      localStorage.setItem('user', JSON.stringify(user));
      this.token.set(res.token);
      this.currentUser.set(user);

      // Notify all singleton services to hydrate fresh user data
      this.authEvents$.next('LOGIN');
    }
  }

  logout(): void {
    const refreshToken = localStorage.getItem('refreshToken');
    this.http.post(`${this.authUrl}/logout`, refreshToken ? { refreshToken } : {}, { withCredentials: true })
      .subscribe({ error: () => {} });

    // Clean session tokens and user state
    localStorage.removeItem('token');
    localStorage.removeItem('refreshToken');
    localStorage.removeItem('user');

    // Flush shared device local storage to prevent cross-account pollution
    localStorage.removeItem('ek_guest_cart');
    localStorage.removeItem('wishlist_count');
    localStorage.removeItem('wishlist_seen_count');

    this.token.set(null);
    this.currentUser.set(null);

    // Notify all singleton services to perform complete memory teardown
    this.authEvents$.next('LOGOUT');

    this.router.navigate(['/login']);
  }
}

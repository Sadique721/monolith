import { describe, it, expect, beforeEach, afterEach, vi } from 'vitest';
import { TestBed } from '@angular/core/testing';
import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { of, throwError } from 'rxjs';
import { jwtInterceptor } from './jwt.interceptor';
import { AuthService } from '../services/auth.service';

describe('jwtInterceptor', () => {
  let http: HttpClient;
  let httpMock: HttpTestingController;
  let mockAuthService: any;

  beforeEach(() => {
    localStorage.clear();

    mockAuthService = {
      refreshToken: vi.fn(),
      logout: vi.fn()
    };

    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([jwtInterceptor])),
        provideHttpClientTesting(),
        { provide: AuthService, useValue: mockAuthService }
      ]
    });

    http = TestBed.inject(HttpClient);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
    localStorage.clear();
  });

  it('should not attach Authorization header if no token in localStorage', () => {
    http.get('/api/products').subscribe();

    const req = httpMock.expectOne('/api/products');
    expect(req.request.headers.has('Authorization')).toBe(false);
    expect(req.request.headers.has('X-Customer-Id')).toBe(false);
    req.flush([]);
  });

  it('should attach Bearer token and customer identity headers when token is stored', () => {
    localStorage.setItem('token', 'fake-jwt-token-12345');
    localStorage.setItem('user', JSON.stringify({ userId: 42, role: 'USER' }));

    http.get('/api/orders').subscribe();

    const req = httpMock.expectOne('/api/orders');
    expect(req.request.headers.get('Authorization')).toBe('Bearer fake-jwt-token-12345');
    expect(req.request.headers.get('X-Customer-Id')).toBe('42');
    expect(req.request.headers.get('X-User-Role')).toBe('USER');
    req.flush([]);
  });

  it('should attempt token refresh when 401 Unauthorized occurs on protected endpoint', () => {
    localStorage.setItem('token', 'expired-token');
    localStorage.setItem('refreshToken', 'valid-refresh-token');
    localStorage.setItem('user', JSON.stringify({ userId: 42, role: 'USER' }));

    mockAuthService.refreshToken.mockReturnValue(of({ token: 'new-refreshed-token' }));

    http.get('/api/orders').subscribe();

    const initialReq = httpMock.expectOne('/api/orders');
    initialReq.flush({ message: 'Token expired' }, { status: 401, statusText: 'Unauthorized' });

    expect(mockAuthService.refreshToken).toHaveBeenCalled();

    // The interceptor retries the request with the new token
    const retryReq = httpMock.expectOne('/api/orders');
    expect(retryReq.request.headers.get('Authorization')).toBe('Bearer new-refreshed-token');
    retryReq.flush([]);
  });

  it('should logout user if token refresh fails', () => {
    localStorage.setItem('token', 'expired-token');
    localStorage.setItem('refreshToken', 'invalid-refresh-token');

    mockAuthService.refreshToken.mockReturnValue(throwError(() => new Error('Refresh failed')));

    http.get('/api/profile').subscribe({
      error: () => {}
    });

    const initialReq = httpMock.expectOne('/api/profile');
    initialReq.flush({ message: 'Token expired' }, { status: 401, statusText: 'Unauthorized' });

    expect(mockAuthService.refreshToken).toHaveBeenCalled();
    expect(mockAuthService.logout).toHaveBeenCalled();
  });
});

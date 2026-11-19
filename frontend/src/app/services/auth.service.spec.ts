import { describe, it, expect, beforeEach, afterEach, vi } from 'vitest';
import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter, Router } from '@angular/router';
import { AuthService } from './auth.service';

describe('AuthService', () => {
  let service: AuthService;
  let httpMock: HttpTestingController;
  let router: Router;

  beforeEach(() => {
    localStorage.clear();

    TestBed.configureTestingModule({
      providers: [
        AuthService,
        provideHttpClient(),
        provideHttpClientTesting(),
        provideRouter([])
      ]
    });

    service = TestBed.inject(AuthService);
    httpMock = TestBed.inject(HttpTestingController);
    router = TestBed.inject(Router);
    vi.spyOn(router, 'navigate').mockResolvedValue(true);
  });

  afterEach(() => {
    httpMock.verify();
    localStorage.clear();
  });

  it('should register a new customer via POST /api/users/register', () => {
    const regData = {
      name: 'Sadique Amin',
      email: 'mdsadiqueamin721786@gmail.com',
      password: 'password123',
      contactNum: '9318302850'
    };

    service.register(regData).subscribe(res => {
      expect(res.email).toBe('mdsadiqueamin721786@gmail.com');
    });

    const req = httpMock.expectOne('/api/users/register');
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual(regData);
    req.flush({ id: 1, ...regData });
  });

  it('should log in customer and save session to localStorage', () => {
    let authEventReceived = '';
    service.authEvents$.subscribe(evt => authEventReceived = evt);

    service.login({ email: 'mdsadiqueamin721786@gmail.com', password: 'password123' }).subscribe(res => {
      expect(res.token).toBe('test-jwt-token');
      expect(service.isLoggedIn()).toBe(true);
      expect(service.isAdmin()).toBe(false);
      expect(localStorage.getItem('token')).toBe('test-jwt-token');
      expect(JSON.parse(localStorage.getItem('user')!).userId).toBe(1);
      expect(authEventReceived).toBe('LOGIN');
    });

    const req = httpMock.expectOne('/api/users/login');
    expect(req.request.method).toBe('POST');
    req.flush({
      token: 'test-jwt-token',
      tokenType: 'Bearer',
      userId: 1,
      name: 'Sadique Amin',
      email: 'mdsadiqueamin721786@gmail.com',
      role: 'USER',
      expiresIn: 86400000
    });
  });

  it('should logout and clear localStorage and emit LOGOUT event', () => {
    localStorage.setItem('token', 'existing-token');
    localStorage.setItem('user', JSON.stringify({ userId: 1, role: 'USER' }));
    service.token.set('existing-token');

    let authEventReceived = '';
    service.authEvents$.subscribe(evt => authEventReceived = evt);

    service.logout();

    // logout triggers POST /api/auth/logout
    const req = httpMock.expectOne('/api/auth/logout');
    expect(req.request.method).toBe('POST');
    req.flush({});

    expect(localStorage.getItem('token')).toBeNull();
    expect(localStorage.getItem('user')).toBeNull();
    expect(service.isLoggedIn()).toBe(false);
    expect(authEventReceived).toBe('LOGOUT');
    expect(router.navigate).toHaveBeenCalledWith(['/login']);
  });
});

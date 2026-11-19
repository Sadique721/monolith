import { describe, it, expect, beforeEach, vi } from 'vitest';
import { TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';
import { authGuard, adminGuard, guestGuard } from './auth.guard';
import { AuthService } from '../services/auth.service';

describe('Auth Guards (authGuard, adminGuard, guestGuard)', () => {
  let mockAuthService: any;
  let mockRouter: any;

  beforeEach(() => {
    mockAuthService = {
      isLoggedIn: vi.fn(),
      isAdmin: vi.fn()
    };

    mockRouter = {
      navigate: vi.fn()
    };

    TestBed.configureTestingModule({
      providers: [
        { provide: AuthService, useValue: mockAuthService },
        { provide: Router, useValue: mockRouter }
      ]
    });
  });

  describe('authGuard', () => {
    it('should allow access when user is logged in', () => {
      mockAuthService.isLoggedIn.mockReturnValue(true);

      const result = TestBed.runInInjectionContext(() =>
        authGuard({} as any, { url: '/orders' } as any)
      );

      expect(result).toBe(true);
      expect(mockRouter.navigate).not.toHaveBeenCalled();
    });

    it('should redirect to /login with returnUrl when user is not logged in', () => {
      mockAuthService.isLoggedIn.mockReturnValue(false);

      const result = TestBed.runInInjectionContext(() =>
        authGuard({} as any, { url: '/orders' } as any)
      );

      expect(result).toBe(false);
      expect(mockRouter.navigate).toHaveBeenCalledWith(['/login'], {
        queryParams: { returnUrl: '/orders' }
      });
    });
  });

  describe('adminGuard', () => {
    it('should allow access when user is logged in and is admin', () => {
      mockAuthService.isLoggedIn.mockReturnValue(true);
      mockAuthService.isAdmin.mockReturnValue(true);

      const result = TestBed.runInInjectionContext(() =>
        adminGuard({} as any, {} as any)
      );

      expect(result).toBe(true);
      expect(mockRouter.navigate).not.toHaveBeenCalled();
    });

    it('should redirect to / when user is logged in but not admin', () => {
      mockAuthService.isLoggedIn.mockReturnValue(true);
      mockAuthService.isAdmin.mockReturnValue(false);

      const result = TestBed.runInInjectionContext(() =>
        adminGuard({} as any, {} as any)
      );

      expect(result).toBe(false);
      expect(mockRouter.navigate).toHaveBeenCalledWith(['/']);
    });

    it('should redirect to / when user is not logged in', () => {
      mockAuthService.isLoggedIn.mockReturnValue(false);
      mockAuthService.isAdmin.mockReturnValue(false);

      const result = TestBed.runInInjectionContext(() =>
        adminGuard({} as any, {} as any)
      );

      expect(result).toBe(false);
      expect(mockRouter.navigate).toHaveBeenCalledWith(['/']);
    });
  });

  describe('guestGuard', () => {
    it('should allow access to guest route when user is not logged in', () => {
      mockAuthService.isLoggedIn.mockReturnValue(false);

      const result = TestBed.runInInjectionContext(() =>
        guestGuard({} as any, {} as any)
      );

      expect(result).toBe(true);
      expect(mockRouter.navigate).not.toHaveBeenCalled();
    });

    it('should redirect to /admin when admin tries to access guest route', () => {
      mockAuthService.isLoggedIn.mockReturnValue(true);
      mockAuthService.isAdmin.mockReturnValue(true);

      const result = TestBed.runInInjectionContext(() =>
        guestGuard({} as any, {} as any)
      );

      expect(result).toBe(false);
      expect(mockRouter.navigate).toHaveBeenCalledWith(['/admin']);
    });

    it('should redirect to / when customer tries to access guest route', () => {
      mockAuthService.isLoggedIn.mockReturnValue(true);
      mockAuthService.isAdmin.mockReturnValue(false);

      const result = TestBed.runInInjectionContext(() =>
        guestGuard({} as any, {} as any)
      );

      expect(result).toBe(false);
      expect(mockRouter.navigate).toHaveBeenCalledWith(['/']);
    });
  });
});

import { HttpInterceptorFn, HttpErrorResponse } from '@angular/common/http';
import { inject } from '@angular/core';
import { catchError, switchMap, throwError } from 'rxjs';
import { AuthService } from '../services/auth.service';

export const jwtInterceptor: HttpInterceptorFn = (req, next) => {
  const authService = inject(AuthService);
  const token = localStorage.getItem('token');
  let authReq = req;

  if (token) {
    // Build headers: JWT + custom identity headers for backend ownership checks
    const headers: Record<string, string> = {
      Authorization: `Bearer ${token}`
    };

    // Add X-Customer-Id and X-User-Role so backend controllers
    // can verify resource ownership without re-parsing the JWT
    try {
      const userRaw = localStorage.getItem('user');
      if (userRaw) {
        const user = JSON.parse(userRaw);
        const uid = user?.userId ?? user?.id;
        if (uid) headers['X-Customer-Id'] = String(uid);
        if (user?.role) headers['X-User-Role'] = user.role;
      }
    } catch { /* ignore parse errors */ }

    authReq = req.clone({ setHeaders: headers });
  }

  return next(authReq).pipe(
    catchError((error: HttpErrorResponse) => {
      const isAuthUrl = req.url.includes('/api/auth/login') ||
                        req.url.includes('/api/auth/refresh') ||
                        req.url.includes('/api/auth/register');

      if (error.status === 401 && !isAuthUrl && localStorage.getItem('refreshToken')) {
        return authService.refreshToken().pipe(
          switchMap((res: any) => {
            const newToken = res?.accessToken || res?.token || localStorage.getItem('token');
            if (newToken) {
              const retryHeaders: Record<string, string> = {
                Authorization: `Bearer ${newToken}`
              };
              try {
                const userRaw = localStorage.getItem('user');
                if (userRaw) {
                  const user = JSON.parse(userRaw);
                  const uid = user?.userId ?? user?.id;
                  if (uid) retryHeaders['X-Customer-Id'] = String(uid);
                  if (user?.role) retryHeaders['X-User-Role'] = user.role;
                }
              } catch { /* ignore parse errors */ }

              const retryReq = req.clone({ setHeaders: retryHeaders });
              return next(retryReq);
            }
            authService.logout();
            return throwError(() => error);
          }),
          catchError((refreshErr) => {
            authService.logout();
            return throwError(() => refreshErr);
          })
        );
      }
      return throwError(() => error);
    })
  );
};


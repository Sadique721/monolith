import { Injectable, signal } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Router, NavigationEnd } from '@angular/router';
import { Observable, of, Subscription } from 'rxjs';
import { tap, catchError, filter } from 'rxjs/operators';
import { environment } from '../../environments/environment';
import { AuthService } from './auth.service';

export interface NotificationItem {
  productId?: number;
  productName: string;
  brand?: string;
  imageUrl?: string;
  quantity: number;
  price: number;
  subtotal?: number;
}

export interface UserNotification {
  notificationId: number;
  userId: number;
  customerName?: string;
  customerEmail?: string;
  customerPhone?: string;
  title: string;
  message: string;
  notificationType: string;
  isRead: boolean;
  createdAt: string;
  orderId?: number;
  amount?: number;
  paymentStatus?: string;
  paymentMode?: string;
  transactionRef?: string;
  failureReason?: string;
  deliveryAddress?: string;
  items?: NotificationItem[];
  actionUrl?: string;
  actionLabel?: string;
}

@Injectable({ providedIn: 'root' })
export class NotificationService {
  private apiUrl = `${environment.apiUrl}/notifications`;

  notifications = signal<UserNotification[]>([]);
  unreadCount = signal<number>(0);

  private pollIntervalId: any = null;
  private routerSub?: Subscription;

  constructor(
    private http: HttpClient,
    private authService: AuthService,
    private router: Router
  ) {
    if (this.authService.isLoggedIn()) {
      this.loadNotifications().subscribe({ error: () => {} });
      this.startPolling();
    }

    // Reactive session teardown and bootstrap
    if (this.authService?.authEvents$) {
      this.authService.authEvents$.subscribe(event => {
        if (event === 'LOGOUT') {
          this.stopPolling();
          this.resetNotificationState();
        } else if (event === 'LOGIN') {
          this.loadNotifications().subscribe({ error: () => {} });
          this.startPolling();
        }
      });
    }

    // Auto-refresh notifications whenever navigating (e.g. redirect to /orders after purchase)
    if (this.router?.events) {
      this.routerSub = this.router.events
        .pipe(filter(e => e instanceof NavigationEnd))
        .subscribe(() => {
          if (this.authService?.isLoggedIn?.()) {
            this.loadNotifications().subscribe({ error: () => {} });
          }
        });
    }
  }

  private startPolling(): void {
    this.stopPolling();
    this.pollIntervalId = setInterval(() => {
      if (this.authService.isLoggedIn()) {
        this.refreshUnreadCount();
      }
    }, 8000);
  }

  private stopPolling(): void {
    if (this.pollIntervalId) {
      clearInterval(this.pollIntervalId);
      this.pollIntervalId = null;
    }
  }

  private get userId(): number | null {
    const u = this.authService.currentUser() as any;
    return u?.userId ?? u?.id ?? null;
  }

  /** Complete reset of notification state on logout or session switch */
  resetNotificationState(): void {
    this.notifications.set([]);
    this.unreadCount.set(0);
  }

  /** Fetch latest notifications for the logged-in user */
  loadNotifications(): Observable<UserNotification[]> {
    const uid = this.userId;
    if (!uid) return of([]);

    const params = new HttpParams().set('userId', uid);
    return this.http.get<UserNotification[]>(this.apiUrl, { params }).pipe(
      tap(list => {
        const normalized = (list || []).map(n => ({
          ...n,
          isRead: Boolean(n.isRead || (n as any).read)
        }));
        this.notifications.set(normalized);
        const unread = normalized.filter(n => !n.isRead).length;
        this.unreadCount.set(unread);
      }),
      catchError(() => of([]))
    );
  }

  /** Fetch just the unread count (lightweight, for polling) */
  refreshUnreadCount(): void {
    const uid = this.userId;
    if (!uid) return;
    const params = new HttpParams().set('userId', uid);
    this.http.get<{ count: number }>(`${this.apiUrl}/unread-count`, { params }).pipe(
      catchError(() => of({ count: 0 }))
    ).subscribe(r => {
      const prev = this.unreadCount();
      const next = r?.count ?? 0;
      this.unreadCount.set(next);
      if (next > prev || (next > 0 && this.notifications().length === 0)) {
        this.loadNotifications().subscribe({ error: () => {} });
      }
    });
  }

  /** Mark all as read locally and persist in backend */
  markAllRead(): void {
    const updated = this.notifications().map(n => ({ ...n, isRead: true }));
    this.notifications.set(updated);
    this.unreadCount.set(0);

    const uid = this.userId;
    if (!uid) return;
    const params = new HttpParams().set('userId', uid);
    this.http.post(`${this.apiUrl}/mark-all-read`, null, { params }).pipe(
      tap(() => this.refreshUnreadCount()),
      catchError(() => of(null))
    ).subscribe();
  }

  /** Mark a single notification as read locally and persist in backend */
  markSingleRead(notificationId: number): void {
    const updated = this.notifications().map(n => 
      n.notificationId === notificationId ? { ...n, isRead: true } : n
    );
    this.notifications.set(updated);
    const unread = updated.filter(n => !n.isRead).length;
    this.unreadCount.set(unread);

    const uid = this.userId;
    const params = uid ? new HttpParams().set('userId', uid) : undefined;
    this.http.post(`${this.apiUrl}/${notificationId}/mark-read`, null, { params }).pipe(
      catchError(() => of(null))
    ).subscribe();
  }
}
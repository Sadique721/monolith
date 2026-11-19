import { Injectable, signal } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable, tap, map, of } from 'rxjs';
import { WishlistItem } from '../models/review.model';
import { environment } from '../../environments/environment';
import { AuthService } from './auth.service';

@Injectable({
  providedIn: 'root'
})
export class WishlistService {
  private apiUrl = `${environment.apiUrl}/wishlist`;

  wishlist = signal<WishlistItem[]>([]);
  wishlistCount = signal<number>(0);
  hasUnreadNotification = signal<boolean>(false);

  constructor(private http: HttpClient, private authService: AuthService) {
    // Initial check from localStorage
    const seen = parseInt(localStorage.getItem('wishlist_seen_count') || '0', 10);
    const stored = parseInt(localStorage.getItem('wishlist_count') || '0', 10);
    if (stored > seen) {
      this.hasUnreadNotification.set(true);
    }
    if (this.authService.isLoggedIn()) {
      this.getWishlist().subscribe({ error: () => {} });
    }

    // Reactive session teardown and bootstrap
    this.authService.authEvents$.subscribe(event => {
      if (event === 'LOGOUT') {
        this.resetWishlistState();
      } else if (event === 'LOGIN') {
        this.getWishlist().subscribe({ error: () => {} });
      }
    });
  }

  private get customerId(): number | null {
    const u = this.authService.currentUser();
    return u?.userId ?? u?.id ?? null;
  }

  /** Complete reset of wishlist state on logout or session switch */
  resetWishlistState(): void {
    this.wishlist.set([]);
    this.wishlistCount.set(0);
    this.hasUnreadNotification.set(false);
    localStorage.removeItem('wishlist_count');
    localStorage.removeItem('wishlist_seen_count');
  }

  getWishlist(page: number = 0, size: number = 50): Observable<WishlistItem[]> {
    const cid = this.customerId;
    if (!cid) return of([]);
    const params = new HttpParams()
      .set('customerId', cid)
      .set('page', page)
      .set('size', size);

    return this.http.get<any>(this.apiUrl, { params }).pipe(
      map((res: any) => {
        const rawItems: any[] = Array.isArray(res) ? res : (res?.content || []);
        const normalized: WishlistItem[] = rawItems.map(item => ({
          ...item,
          productImageURL: item.productImageURL || item.productImage || '/images/placeholder-product.svg',
          productImage: item.productImage || item.productImageURL || '/images/placeholder-product.svg'
        }));
        return normalized;
      }),
      tap((items: WishlistItem[]) => {
        this.wishlist.set(items);
        this.wishlistCount.set(items.length);
        localStorage.setItem('wishlist_count', String(items.length));

        const seenCount = parseInt(localStorage.getItem('wishlist_seen_count') || '0', 10);
        if (items.length > seenCount) {
          this.hasUnreadNotification.set(true);
        } else if (items.length === 0) {
          this.hasUnreadNotification.set(false);
        }
      })
    );
  }

  markWishlistAsViewed(): void {
    this.hasUnreadNotification.set(false);
    localStorage.setItem('wishlist_seen_count', String(this.wishlistCount()));
  }

  addToWishlist(productId: number): Observable<void> {
    const cid = this.customerId;
    if (!cid) throw new Error('User not logged in');
    const params = new HttpParams()
      .set('customerId', cid)
      .set('productId', productId);

    return this.http.post<void>(`${this.apiUrl}/add`, null, { params }).pipe(
      tap(() => {
        this.hasUnreadNotification.set(true);
        this.getWishlist().subscribe();
      })
    );
  }

  removeFromWishlist(productId: number): Observable<void> {
    const cid = this.customerId;
    if (!cid) throw new Error('User not logged in');
    const params = new HttpParams()
      .set('customerId', cid)
      .set('productId', productId);

    return this.http.delete<void>(`${this.apiUrl}/remove`, { params }).pipe(
      tap(() => {
        this.getWishlist().subscribe({
          next: () => {
            this.markWishlistAsViewed();
          }
        });
      })
    );
  }

  clearWishlist(): Observable<void> {
    const cid = this.customerId;
    if (!cid) return of(undefined);
    const params = new HttpParams().set('customerId', cid);
    return this.http.delete<void>(`${this.apiUrl}/clear`, { params }).pipe(
      tap(() => {
        this.wishlist.set([]);
        this.wishlistCount.set(0);
        this.markWishlistAsViewed();
      })
    );
  }

  /** Toggle wishlist: add if not in list, remove if already present */
  toggleWishlist(productId: number): Observable<void> {
    const currentList = this.wishlist();
    const exists = currentList.some(w => w.productId === productId);
    if (exists) {
      return this.removeFromWishlist(productId);
    } else {
      return this.addToWishlist(productId);
    }
  }

  isInWishlist(productId: number): boolean {
    return this.wishlist().some(w => w.productId === productId);
  }
}


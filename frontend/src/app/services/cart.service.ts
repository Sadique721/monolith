import { Injectable, signal } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable, of, tap, map, switchMap, catchError } from 'rxjs';
import { CartItem, Cart } from '../models/cart.model';
import { environment } from '../../environments/environment';
import { AuthService } from './auth.service';

const GUEST_CART_KEY = 'ek_guest_cart';

export interface GuestCartItem {
  productId: number;
  quantity: number;
  price: number;
  productName: string;
  productImageURL: string;
}

@Injectable({
  providedIn: 'root'
})
export class CartService {
  private apiUrl = `${environment.apiUrl}/cart`;

  cart = signal<Cart | null>(null);
  itemCount = signal<number>(0);

  constructor(private http: HttpClient, private authService: AuthService) {
    // On service init, reflect guest cart count if not logged in
    if (!this.authService.isLoggedIn()) {
      const guestItems = this.getGuestCartItems();
      const count = guestItems.reduce((s, i) => s + i.quantity, 0);
      this.itemCount.set(count);
    } else {
      this.getCart().subscribe({ error: () => {} });
    }

    // Reactive session teardown and bootstrap
    if (this.authService.authEvents$) {
      this.authService.authEvents$.subscribe(event => {
        if (event === 'LOGOUT') {
          this.resetCartState();
        } else if (event === 'LOGIN') {
          this.getCart().subscribe({ error: () => {} });
        }
      });
    }
  }

  private get customerId(): number | null {
    const u = this.authService.currentUser();
    return u?.userId ?? u?.id ?? null;
  }

  /** Complete reset of cart state on logout or session switch */
  resetCartState(): void {
    this.cart.set(null);
    this.itemCount.set(0);
    this.clearGuestCart();
  }

  // ─── Guest Cart (LocalStorage) ──────────────────────────────────────────────

  getGuestCartItems(): GuestCartItem[] {
    try {
      const raw = localStorage.getItem(GUEST_CART_KEY);
      return raw ? JSON.parse(raw) : [];
    } catch {
      return [];
    }
  }

  private saveGuestCart(items: GuestCartItem[]): void {
    localStorage.setItem(GUEST_CART_KEY, JSON.stringify(items));
    const count = items.reduce((s, i) => s + i.quantity, 0);
    this.itemCount.set(count);
    // Also update the cart signal so components can react
    this.cart.set(this.buildCartFromGuest(items));
  }

  clearGuestCart(): void {
    localStorage.removeItem(GUEST_CART_KEY);
    this.itemCount.set(0);
  }

  addToGuestCart(productId: number, quantity: number, price: number, productName: string, productImageURL: string): void {
    const items = this.getGuestCartItems();
    const existing = items.find(i => i.productId === productId);
    if (existing) {
      existing.quantity += quantity;
    } else {
      items.push({ productId, quantity, price, productName, productImageURL });
    }
    this.saveGuestCart(items);
  }

  updateGuestCartQuantity(productId: number, quantity: number): void {
    let items = this.getGuestCartItems();
    if (quantity <= 0) {
      items = items.filter(i => i.productId !== productId);
    } else {
      const existing = items.find(i => i.productId === productId);
      if (existing) existing.quantity = quantity;
    }
    this.saveGuestCart(items);
  }

  removeFromGuestCart(productId: number): void {
    const items = this.getGuestCartItems().filter(i => i.productId !== productId);
    this.saveGuestCart(items);
  }

  private buildCartFromGuest(items: GuestCartItem[]): Cart {
    const normalizedItems: CartItem[] = items.map(i => ({
      productId: i.productId,
      productName: i.productName,
      quantity: i.quantity,
      price: i.price,
      productImageURL: i.productImageURL,
      mainImageURL: i.productImageURL,
      subtotal: i.price * i.quantity,
      totalPrice: i.price * i.quantity
    }));
    const totalAmount = normalizedItems.reduce((s, i) => s + (i.price * i.quantity), 0);
    return {
      cartId: 0,
      items: normalizedItems,
      totalAmount,
      discountAmount: 0,
      finalAmount: totalAmount
    };
  }

  // ─── Merge Guest Cart into DB after login ────────────────────────────────────

  mergeGuestCartAfterLogin(): Observable<void> {
    const cid = this.customerId;
    if (!cid) return of(undefined);

    const guestItems = this.getGuestCartItems();
    if (!guestItems.length) {
      // Eagerly fetch and hydrate user's DB cart on login
      return this.getCart().pipe(
        map(() => undefined),
        catchError(() => of(undefined))
      );
    }

    const payload = guestItems.map(i => ({
      productId: i.productId,
      quantity: i.quantity
    }));

    return this.http.post<void>(`${this.apiUrl}/merge`, payload, {
      params: new HttpParams().set('customerId', cid)
    }).pipe(
      tap(() => {
        this.clearGuestCart();
        this.getCart().subscribe(); // Refresh cart state from DB
      }),
      catchError(err => {
        console.warn('Guest cart merge failed, will retry on next load:', err);
        return this.getCart().pipe(
          map(() => undefined),
          catchError(() => of(undefined))
        );
      })
    );
  }

  // ─── Authenticated Cart (DB-backed) ─────────────────────────────────────────

  /** Convert List<CartItemDTO> from backend into our Cart object */
  private buildCart(items: CartItem[]): Cart {
    const normalizedItems = (items || []).map(i => {
      const img = i.productImageURL || i.mainImageURL || '';
      const calculatedSubtotal = i.subtotal !== undefined ? i.subtotal : (i.price * i.quantity);
      const calculatedTotal = i.totalPrice !== undefined ? i.totalPrice : calculatedSubtotal;
      return {
        ...i,
        productImageURL: img,
        mainImageURL: img,
        subtotal: calculatedSubtotal,
        totalPrice: calculatedTotal
      };
    });
    const totalAmount = normalizedItems.reduce((sum, i) => sum + (i.price * i.quantity), 0);
    return {
      cartId: this.customerId ?? 0,
      items: normalizedItems,
      totalAmount,
      discountAmount: 0,
      finalAmount: totalAmount
    };
  }

  getCart(): Observable<Cart> {
    const cid = this.customerId;
    if (!cid) {
      // Return guest cart for unauthenticated users
      const guestItems = this.getGuestCartItems();
      const cart = this.buildCartFromGuest(guestItems);
      this.updateCartState(cart);
      return of(cart);
    }
    const params = new HttpParams().set('customerId', cid);
    return this.http.get<CartItem[]>(this.apiUrl, { params }).pipe(
      map(items => this.buildCart(items || [])),
      tap(cart => this.updateCartState(cart))
    );
  }

  addToCart(productId: number, quantity: number = 1, price?: number, productName?: string, imageURL?: string): Observable<Cart> {
    const cid = this.customerId;
    if (!cid) {
      // Guest mode: save to localStorage
      if (price !== undefined && productName !== undefined) {
        this.addToGuestCart(productId, quantity, price, productName, imageURL || '');
      }
      const cart = this.cart() ?? this.buildCartFromGuest(this.getGuestCartItems());
      return of(cart);
    }
    const params = new HttpParams()
      .set('customerId', cid)
      .set('productId', productId)
      .set('quantity', quantity);
    return this.http.post<void>(`${this.apiUrl}/add`, null, { params }).pipe(
      map(() => this.cart() ?? this.buildCart([])),
      tap(() => this.getCart().subscribe())
    );
  }

  updateQuantity(productId: number, quantity: number): Observable<Cart> {
    const cid = this.customerId;
    if (!cid) {
      this.updateGuestCartQuantity(productId, quantity);
      return of(this.cart() ?? this.buildCartFromGuest(this.getGuestCartItems()));
    }
    const params = new HttpParams()
      .set('customerId', cid)
      .set('productId', productId)
      .set('quantity', quantity);
    return this.http.patch<void>(`${this.apiUrl}/update`, null, { params }).pipe(
      map(() => this.cart() ?? this.buildCart([])),
      tap(() => this.getCart().subscribe())
    );
  }

  removeItem(productId: number): Observable<Cart> {
    const cid = this.customerId;
    if (!cid) {
      this.removeFromGuestCart(productId);
      return of(this.cart() ?? this.buildCartFromGuest(this.getGuestCartItems()));
    }
    const params = new HttpParams()
      .set('customerId', cid)
      .set('productId', productId);
    return this.http.delete<void>(`${this.apiUrl}/remove`, { params }).pipe(
      map(() => this.cart() ?? this.buildCart([])),
      tap(() => this.getCart().subscribe())
    );
  }

  clearCart(): Observable<Cart> {
    const cid = this.customerId;
    if (!cid) {
      this.clearGuestCart();
      const emptyCart = this.buildCart([]);
      this.updateCartState(emptyCart);
      return of(emptyCart);
    }
    const params = new HttpParams().set('customerId', cid);
    return this.http.delete<void>(`${this.apiUrl}/clear`, { params }).pipe(
      map(() => this.buildCart([])),
      tap(cart => this.updateCartState(cart))
    );
  }

  checkout(payload: { customerId: number; addressId: number; paymentMethod: string; couponCode?: string }): Observable<any> {
    return this.http.post<any>(`${this.apiUrl}/checkout`, payload).pipe(
      // Do NOT clear cart here — cart cleared only after payment success
      tap(() => {})
    );
  }

  private updateCartState(cart: Cart): void {
    this.cart.set(cart);
    const count = cart?.items?.reduce((sum, item) => sum + item.quantity, 0) || 0;
    this.itemCount.set(count);
  }
}

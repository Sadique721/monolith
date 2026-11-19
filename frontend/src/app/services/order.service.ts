import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable, map } from 'rxjs';
import { Order } from '../models/order.model';
import { environment } from '../../environments/environment';
import { AuthService } from './auth.service';

@Injectable({
  providedIn: 'root'
})
export class OrderService {
  private apiUrl = `${environment.apiUrl}/orders`;

  constructor(private http: HttpClient, private authService: AuthService) {}

  private get customerId(): number | null {
    const u = this.authService.currentUser();
    return u?.userId ?? u?.id ?? null;
  }

  /** Place order via cart checkout (supports optional selective items) */
  placeOrder(payload: { addressId: number; paymentMethod?: string; couponCode?: string; selectedProductIds?: number[] }): Observable<any> {
    const cid = this.customerId;
    if (!cid) throw new Error('User not logged in');
    const checkoutPayload: any = {
      customerId: cid,
      addressId: payload.addressId,
      paymentMode: payload.paymentMethod || 'COD',  // backend field is paymentMode
      couponCode: payload.couponCode
    };
    if (payload.selectedProductIds && payload.selectedProductIds.length > 0) {
      checkoutPayload.selectedProductIds = payload.selectedProductIds;
    }
    // Uses cart checkout endpoint which creates order
    return this.http.post<any>(`${environment.apiUrl}/cart/checkout`, checkoutPayload);
  }

  /** Direct purchase ("Buy Now") without affecting or clearing the user's cart */
  buyNow(payload: { productId: number; quantity: number; addressId: number; paymentMethod?: string; couponCode?: string }): Observable<any> {
    const cid = this.customerId;
    if (!cid) throw new Error('User not logged in');
    const buyNowPayload = {
      customerId: cid,
      productId: payload.productId,
      quantity: payload.quantity || 1,
      addressId: payload.addressId,
      paymentMode: payload.paymentMethod || 'COD',
      couponCode: payload.couponCode
    };
    return this.http.post<any>(`${this.apiUrl}/buy-now`, buyNowPayload);
  }

  /** Get orders for the current logged-in customer */
  getMyOrders(page: number = 0, size: number = 100): Observable<{ content: Order[]; totalPages: number; totalElements: number; number: number } | Order[]> {
    const cid = this.customerId;
    if (!cid) return new Observable(obs => { obs.next([]); obs.complete(); });
    const params = new HttpParams()
      .set('customerId', cid)
      .set('page', page)
      .set('size', size);
    return this.http.get<any>(this.apiUrl, { params }).pipe(
      map((res: any) => {
        if (Array.isArray(res)) return res;
        return {
          content: res?.content || [],
          totalPages: res?.totalPages || 1,
          totalElements: res?.totalElements || 0,
          number: res?.number || 0
        };
      })
    );
  }

  getOrderById(id: number): Observable<Order> {
    return this.http.get<Order>(`${this.apiUrl}/${id}`);
  }

  cancelOrder(id: number): Observable<Order> {
    return this.http.post<Order>(`${this.apiUrl}/${id}/cancel`, {});
  }

  /** Admin: get all orders */
  getAllOrdersAdmin(): Observable<Order[]> {
    return this.http.get<any>(`${this.apiUrl}?all=true&size=200`).pipe(
      map((res: any) => Array.isArray(res) ? res : (res?.content || []))
    );
  }

  /** Admin: update order status */
  updateOrderStatusAdmin(orderId: number, status: string): Observable<void> {
    const params = new HttpParams().set('status', status);
    return this.http.patch<void>(`${this.apiUrl}/${orderId}/status`, null, { params });
  }

  /** Download invoice as PDF blob */
  downloadInvoice(orderId: number): Observable<Blob> {
    return this.http.get(`${this.apiUrl}/${orderId}/invoice`, { responseType: 'blob' });
  }
}

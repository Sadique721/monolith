import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';

export interface CardPaymentRequest {
  orderId: number;
  amount: number;
  paymentMode: 'CARD';
  cardNumber: string;
  expiryMonth: string;
  expiryYear: string;
  cvv: string;
  customerEmail?: string;
  customerName?: string;
}

export interface RazorpayOrderResponse {
  id: string;
  amount: number;
  currency: string;
  keyId: string;
}

export interface RazorpayVerifyRequest {
  orderId: number;
  amount: number;
  razorpayOrderId: string;
  razorpayPaymentId: string;
  razorpaySignature: string;
  customerEmail?: string;
  customerName?: string;
}

@Injectable({
  providedIn: 'root'
})
export class PaymentService {
  private apiUrl = `${environment.apiUrl}/payments`;

  constructor(private http: HttpClient) {}

  /** Authorize.Net direct card processing */
  processCardPayment(payload: CardPaymentRequest): Observable<any> {
    return this.http.post<any>(`${this.apiUrl}/process-card`, payload);
  }

  /** Create Razorpay order */
  createRazorpayOrder(orderId: number, amount: number, currency: string = 'INR'): Observable<RazorpayOrderResponse> {
    const params = new HttpParams()
      .set('orderId', orderId.toString())
      .set('amount', amount.toString())
      .set('currency', currency);
    return this.http.post<RazorpayOrderResponse>(`${this.apiUrl}/razorpay/create-order`, null, { params });
  }

  /** Verify Razorpay payment signature */
  verifyRazorpayPayment(payload: RazorpayVerifyRequest): Observable<any> {
    let params = new HttpParams()
      .set('orderId', payload.orderId.toString())
      .set('amount', payload.amount.toString())
      .set('razorpayOrderId', payload.razorpayOrderId)
      .set('razorpayPaymentId', payload.razorpayPaymentId)
      .set('razorpaySignature', payload.razorpaySignature);

    if (payload.customerEmail) params = params.set('customerEmail', payload.customerEmail);
    if (payload.customerName) params = params.set('customerName', payload.customerName);

    return this.http.post<any>(`${this.apiUrl}/razorpay/verify`, null, { params });
  }

  getPaymentByOrderId(orderId: number): Observable<any> {
    return this.http.get<any>(`${this.apiUrl}/order/${orderId}`);
  }

  /** Admin: Get all payment transactions */
  getAllPayments(): Observable<any[]> {
    return this.http.get<any[]>(`${this.apiUrl}/all`, {
      headers: { 'X-User-Role': 'ADMIN' }
    });
  }
}

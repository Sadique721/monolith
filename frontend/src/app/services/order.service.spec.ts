import { describe, it, expect, beforeEach, afterEach, vi } from 'vitest';
import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { OrderService } from './order.service';
import { AuthService } from './auth.service';

describe('OrderService', () => {
  let service: OrderService;
  let httpMock: HttpTestingController;
  let mockAuthService: any;

  beforeEach(() => {
    mockAuthService = {
      currentUser: vi.fn().mockReturnValue({ userId: 10, name: 'Sadique', email: 'test@entitykart.com' })
    };

    TestBed.configureTestingModule({
      providers: [
        OrderService,
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: AuthService, useValue: mockAuthService }
      ]
    });

    service = TestBed.inject(OrderService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
  });

  it('should place order via cart checkout endpoint with correct payload', () => {
    service.placeOrder({
      addressId: 5,
      paymentMethod: 'COD',
      couponCode: 'SAVE20'
    }).subscribe((res) => {
      expect(res.orderId).toBe(101);
    });

    const req = httpMock.expectOne('/api/cart/checkout');
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual({
      customerId: 10,
      addressId: 5,
      paymentMode: 'COD',
      couponCode: 'SAVE20'
    });

    req.flush({ orderId: 101, totalAmount: 1200, orderStatus: 'PLACED' });
  });

  it('should initiate direct purchase via /api/orders/buy-now', () => {
    service.buyNow({
      productId: 77,
      quantity: 2,
      addressId: 5,
      paymentMethod: 'UPI'
    }).subscribe((res) => {
      expect(res.orderId).toBe(102);
    });

    const req = httpMock.expectOne('/api/orders/buy-now');
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual({
      customerId: 10,
      productId: 77,
      quantity: 2,
      addressId: 5,
      paymentMode: 'UPI',
      couponCode: undefined
    });

    req.flush({ orderId: 102, totalAmount: 2400, orderStatus: 'PENDING' });
  });

  it('should query customer orders via GET /api/orders with customerId and pagination', () => {
    service.getMyOrders(0, 10).subscribe((res: any) => {
      expect(res.content.length).toBe(1);
      expect(res.content[0].orderId).toBe(101);
    });

    const req = httpMock.expectOne(r => r.url === '/api/orders' && r.params.get('customerId') === '10');
    expect(req.request.method).toBe('GET');
    req.flush({
      content: [{ orderId: 101, totalAmount: 1200, orderStatus: 'PLACED' }],
      totalPages: 1,
      totalElements: 1,
      number: 0
    });
  });

  it('should update order status via PATCH /api/orders/{id}/status', () => {
    service.updateOrderStatusAdmin(101, 'CONFIRMED').subscribe();

    const req = httpMock.expectOne(r => r.url === '/api/orders/101/status' && r.params.get('status') === 'CONFIRMED');
    expect(req.request.method).toBe('PATCH');
    expect(req.request.body).toBeNull();
    req.flush(null);
  });
});

import { describe, it, expect, beforeEach, afterEach, vi } from 'vitest';
import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { of } from 'rxjs';
import { CheckoutComponent } from './checkout.component';
import { OrderService } from '../../services/order.service';
import { CartService } from '../../services/cart.service';
import { AuthService } from '../../services/auth.service';
import { PaymentService } from '../../services/payment.service';

describe('CheckoutComponent - Address Validation & Checkout Flows', () => {
  let component: CheckoutComponent;
  let mockOrderService: any;
  let mockCartService: any;
  let mockAuthService: any;
  let mockPaymentService: any;

  beforeEach(() => {
    mockOrderService = {
      placeOrder: vi.fn().mockReturnValue(of({ orderId: 501, totalAmount: 1000, orderStatus: 'PLACED' }))
    };

    mockCartService = {
      cart: () => ({
        cartId: 1,
        items: [{ productId: 10, productName: 'Item 1', quantity: 2, price: 500, subtotal: 1000, totalPrice: 1000 }],
        totalAmount: 1000,
        discountAmount: 0,
        finalAmount: 1000
      }),
      clearCart: vi.fn().mockReturnValue(of(undefined)),
      getCart: vi.fn().mockReturnValue(of({}))
    };

    mockAuthService = {
      currentUser: () => ({ userId: 1, name: 'Sadique Amin', email: 'test@entitykart.com' }),
      isLoggedIn: () => true,
      authEvents$: of('LOGIN')
    };

    mockPaymentService = {
      processCardPayment: vi.fn().mockReturnValue(of({ status: 'SUCCESS' }))
    };

    TestBed.configureTestingModule({
      imports: [CheckoutComponent],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        provideRouter([]),
        { provide: OrderService, useValue: mockOrderService },
        { provide: CartService, useValue: mockCartService },
        { provide: AuthService, useValue: mockAuthService },
        { provide: PaymentService, useValue: mockPaymentService }
      ]
    });

    const fixture = TestBed.createComponent(CheckoutComponent);
    component = fixture.componentInstance;
    component.cart = {
      cartId: 1,
      items: [{ productId: 10, productName: 'Item 1', quantity: 2, price: 500, subtotal: 1000, totalPrice: 1000 }],
      totalAmount: 1000,
      discountAmount: 0,
      finalAmount: 1000
    };
  });

  it('should display error banner and toast if place order is clicked without selecting an address', () => {
    component.selectedAddressId = null;
    component.handleCheckout();

    expect(component.showAddressError).toBe(true);
    expect(component.toastMessage).toContain('Please select or add a shipping address');
    expect(mockOrderService.placeOrder).not.toHaveBeenCalled();
  });

  it('should clear address error and open card modal if CARD payment is chosen with valid address', () => {
    component.selectedAddressId = 12;
    component.paymentMethod = 'CARD';
    component.handleCheckout();

    expect(component.showAddressError).toBe(false);
    expect(component.showCardModal).toBe(true);
    expect(mockOrderService.placeOrder).not.toHaveBeenCalled();
  });

  it('should place order immediately when COD payment is chosen with valid address', () => {
    component.selectedAddressId = 12;
    component.paymentMethod = 'COD';
    component.handleCheckout();

    expect(component.showAddressError).toBe(false);
    expect(mockOrderService.placeOrder).toHaveBeenCalledWith(
      expect.objectContaining({
        addressId: 12,
        paymentMethod: 'COD'
      })
    );
  });
});

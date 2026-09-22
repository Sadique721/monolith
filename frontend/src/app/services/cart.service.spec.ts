import { describe, it, expect, beforeEach, afterEach, vi } from 'vitest';
import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { CartService } from './cart.service';
import { AuthService } from './auth.service';

describe('CartService - Guest Cart Functionality', () => {
  let service: CartService;
  let mockAuthService: any;

  beforeEach(() => {
    localStorage.clear();

    mockAuthService = {
      isLoggedIn: () => false,
      currentUser: () => null,
      authEvents$: { subscribe: vi.fn() }
    };

    TestBed.configureTestingModule({
      providers: [
        CartService,
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: AuthService, useValue: mockAuthService }
      ]
    });

    service = TestBed.inject(CartService);
  });

  afterEach(() => {
    localStorage.clear();
  });

  it('should start with empty guest cart when no items in localStorage', () => {
    expect(service.getGuestCartItems()).toEqual([]);
    expect(service.itemCount()).toBe(0);
  });

  it('should add items to guest cart and update signal counters', () => {
    service.addToGuestCart(101, 2, 499, 'Test Earphones', 'https://example.com/img.jpg');

    const items = service.getGuestCartItems();
    expect(items.length).toBe(1);
    expect(items[0].productId).toBe(101);
    expect(items[0].quantity).toBe(2);
    expect(service.itemCount()).toBe(2);
  });

  it('should increment quantity when adding the same product to guest cart', () => {
    service.addToGuestCart(101, 2, 499, 'Test Earphones', 'https://example.com/img.jpg');
    service.addToGuestCart(101, 3, 499, 'Test Earphones', 'https://example.com/img.jpg');

    const items = service.getGuestCartItems();
    expect(items.length).toBe(1);
    expect(items[0].quantity).toBe(5);
    expect(service.itemCount()).toBe(5);
  });

  it('should update quantity of an item in guest cart', () => {
    service.addToGuestCart(101, 2, 499, 'Test Earphones', 'https://example.com/img.jpg');
    service.updateGuestCartQuantity(101, 7);

    const items = service.getGuestCartItems();
    expect(items[0].quantity).toBe(7);
    expect(service.itemCount()).toBe(7);
  });

  it('should remove product when quantity is updated to 0 or less', () => {
    service.addToGuestCart(101, 2, 499, 'Test Earphones', 'https://example.com/img.jpg');
    service.updateGuestCartQuantity(101, 0);

    const items = service.getGuestCartItems();
    expect(items.length).toBe(0);
    expect(service.itemCount()).toBe(0);
  });

  it('should remove a product from guest cart via removeFromGuestCart', () => {
    service.addToGuestCart(101, 2, 499, 'Earphones', '');
    service.addToGuestCart(202, 1, 999, 'Speaker', '');

    service.removeFromGuestCart(101);

    const items = service.getGuestCartItems();
    expect(items.length).toBe(1);
    expect(items[0].productId).toBe(202);
    expect(service.itemCount()).toBe(1);
  });

  it('should clear all items from guest cart', () => {
    service.addToGuestCart(101, 2, 499, 'Earphones', '');
    service.clearGuestCart();

    expect(service.getGuestCartItems()).toEqual([]);
    expect(service.itemCount()).toBe(0);
  });
});

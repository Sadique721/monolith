import { describe, it, expect, beforeEach, afterEach } from 'vitest';
import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ProductService } from './product.service';

describe('ProductService', () => {
  let service: ProductService;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        ProductService,
        provideHttpClient(),
        provideHttpClientTesting()
      ]
    });

    service = TestBed.inject(ProductService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
  });

  it('should fetch categories via GET /api/categories', () => {
    service.getCategories().subscribe(cats => {
      expect(cats.length).toBe(2);
      expect(cats[0].categoryName).toBe('Electronics');
    });

    const req = httpMock.expectOne('/api/categories');
    expect(req.request.method).toBe('GET');
    req.flush([
      { categoryId: 1, categoryName: 'Electronics' },
      { categoryId: 2, categoryName: 'Fashion' }
    ]);
  });

  it('should fetch products with query params via GET /api/products', () => {
    service.getProducts({
      page: 0,
      size: 12,
      keyword: 'headphones',
      categoryId: 1,
      sortBy: 'price',
      sortDir: 'ASC'
    }).subscribe(page => {
      expect(page.content.length).toBe(1);
      expect(page.totalElements).toBe(1);
    });

    const req = httpMock.expectOne(r => 
      r.url === '/api/products' &&
      r.params.get('search') === 'headphones' &&
      r.params.get('categoryId') === '1' &&
      r.params.get('sort') === 'price,asc'
    );
    expect(req.request.method).toBe('GET');
    req.flush({
      content: [{ productId: 10, productName: 'Wireless Headphones', price: 2999 }],
      totalPages: 1,
      totalElements: 1,
      number: 0,
      size: 12
    });
  });

  it('should update product via PATCH /api/products/{id}', () => {
    service.updateProduct(10, { price: 2499 }).subscribe(prod => {
      expect(prod.price).toBe(2499);
    });

    const req = httpMock.expectOne('/api/products/10');
    expect(req.request.method).toBe('PATCH');
    expect(req.request.body).toEqual({ price: 2499 });
    req.flush({ productId: 10, productName: 'Wireless Headphones', price: 2499 });
  });

  it('should verify Indian PIN code via GET /api/pincodes/check', () => {
    service.checkPincode('560001').subscribe(res => {
      expect(res.serviceable).toBe(true);
      expect(res.city).toBe('Bengaluru');
    });

    const req = httpMock.expectOne(r => r.url === '/api/pincodes/check' && r.params.get('pincode') === '560001');
    expect(req.request.method).toBe('GET');
    req.flush({
      pincode: '560001',
      serviceable: true,
      city: 'Bengaluru',
      state: 'Karnataka',
      estimatedDeliveryDays: 2
    });
  });
});

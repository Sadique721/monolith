import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { Product, Category, ProductPage } from '../models/product.model';
import { environment } from '../../environments/environment';

@Injectable({
  providedIn: 'root'
})
export class ProductService {
  private apiUrl = `${environment.apiUrl}/products`;
  private catUrl = `${environment.apiUrl}/categories`;

  constructor(private http: HttpClient) {}

  getCategories(): Observable<Category[]> {
    return this.http.get<Category[]>(this.catUrl);
  }

  getProducts(params?: {
    page?: number;
    size?: number;
    keyword?: string;
    search?: string;
    categoryId?: number;
    subCategoryId?: number;
    minPrice?: number;
    maxPrice?: number;
    sortBy?: string;    // Pageable sort param
    sortDir?: string;
  }): Observable<ProductPage> {
    let httpParams = new HttpParams();
    if (params) {
      if (params.page !== undefined) httpParams = httpParams.set('page', params.page);
      if (params.size !== undefined) httpParams = httpParams.set('size', params.size);
      // Backend uses 'search' param not 'keyword'
      const searchTerm = params.keyword || params.search;
      if (searchTerm) httpParams = httpParams.set('search', searchTerm);
      if (params.categoryId) httpParams = httpParams.set('categoryId', params.categoryId);
      if (params.subCategoryId) httpParams = httpParams.set('subCategoryId', params.subCategoryId);
      if (params.minPrice !== undefined) httpParams = httpParams.set('minPrice', params.minPrice);
      if (params.maxPrice !== undefined) httpParams = httpParams.set('maxPrice', params.maxPrice);
      // Spring Pageable sort: sort=field,direction
      if (params.sortBy && params.sortDir) {
        httpParams = httpParams.set('sort', `${params.sortBy},${params.sortDir.toLowerCase()}`);
      } else if (params.sortBy) {
        httpParams = httpParams.set('sort', params.sortBy);
      }
    }
    return this.http.get<ProductPage>(this.apiUrl, { params: httpParams });
  }

  getProductById(id: number): Observable<Product> {
    return this.http.get<Product>(`${this.apiUrl}/${id}`);
  }

  createProduct(product: Partial<Product>): Observable<Product> {
    return this.http.post<Product>(this.apiUrl, product);
  }

  updateProduct(id: number, product: Partial<Product>): Observable<Product> {
    return this.http.patch<Product>(`${this.apiUrl}/${id}`, product);
  }

  deleteProduct(id: number): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/${id}`);
  }

  /** POST /api/categories */
  createCategory(category: { categoryName: string }): Observable<Category> {
    return this.http.post<Category>(this.catUrl, { categoryName: category.categoryName });
  }

  /** DELETE /api/categories/{id} */
  deleteCategory(id: number): Observable<void> {
    return this.http.delete<void>(`${this.catUrl}/${id}`);
  }

  /** PATCH /api/categories/{id} */
  updateCategory(id: number, category: { categoryName: string; active?: boolean }): Observable<any> {
    return this.http.patch<any>(`${this.catUrl}/${id}`, category);
  }

  /** GET /api/categories/{id}/sub-categories */
  getSubCategories(categoryId: number): Observable<any[]> {
    return this.http.get<any[]>(`${this.catUrl}/${categoryId}/sub-categories`);
  }

  /** POST /api/categories/{id}/sub-categories */
  createSubCategory(categoryId: number, subCategory: { childCategory: string }): Observable<any> {
    return this.http.post<any>(`${this.catUrl}/${categoryId}/sub-categories`, { childCategory: subCategory.childCategory });
  }

  /** PATCH /api/categories/{categoryId}/sub-categories/{subId} */
  updateSubCategory(categoryId: number, subId: number, subCategory: { childCategory: string; active?: boolean }): Observable<any> {
    return this.http.patch<any>(`${this.catUrl}/${categoryId}/sub-categories/${subId}`, subCategory);
  }

  /** DELETE /api/categories/{categoryId}/sub-categories/{subId} */
  deleteSubCategory(categoryId: number, subId: number): Observable<void> {
    return this.http.delete<void>(`${this.catUrl}/${categoryId}/sub-categories/${subId}`);
  }

  /** POST /api/products/upload-image (Cloudinary) */
  uploadImage(file: File): Observable<{ url: string }> {
    const formData = new FormData();
    formData.append('file', file);
    return this.http.post<{ url: string }>(`${this.apiUrl}/upload-image`, formData);
  }

  /** GET /api/pincodes/check */
  checkPincode(pincode: string): Observable<any> {
    return this.http.get<any>(`${environment.apiUrl}/pincodes/check`, {
      params: new HttpParams().set('pincode', pincode)
    });
  }
}

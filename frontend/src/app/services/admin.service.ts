import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, forkJoin, map } from 'rxjs';
import { User } from '../models/user.model';
import { environment } from '../../environments/environment';

export interface AdminStats {
  totalSales: number;
  totalOrders: number;
  totalProducts: number;
  totalUsers: number;
}

@Injectable({
  providedIn: 'root'
})
export class AdminService {
  private usersUrl = `${environment.apiUrl}/users`;
  private productsUrl = `${environment.apiUrl}/products`;
  private ordersUrl = `${environment.apiUrl}/orders`;

  constructor(private http: HttpClient) {}

  /** Aggregate stats from multiple endpoints */
  getStats(): Observable<AdminStats> {
    return forkJoin({
      users: this.http.get<any>(`${this.usersUrl}/all?size=1`),
      products: this.http.get<any>(`${this.productsUrl}?size=1`),
      orders: this.http.get<any>(`${this.ordersUrl}?size=200`)
    }).pipe(
      map(({ users, products, orders }) => {
        const orderList = Array.isArray(orders) ? orders : (orders?.content || []);
        const totalSales = orderList.reduce((sum: number, o: any) => sum + (o.totalAmount || 0), 0);
        return {
          totalSales,
          totalOrders: Array.isArray(orders) ? orders.length : (orders?.totalElements || orderList.length),
          totalProducts: Array.isArray(products) ? products.length : (products?.totalElements || 0),
          totalUsers: Array.isArray(users) ? users.length : (users?.totalElements || 0)
        };
      })
    );
  }

  /** GET /api/users/all - Admin only (sends JWT which filter sets X-User-Role) */
  getUsers(): Observable<User[]> {
    return this.http.get<any>(`${this.usersUrl}/all?size=200`).pipe(
      map(res => Array.isArray(res) ? res : (res?.content || []))
    );
  }

  /** PATCH /api/users/{id}/toggle-status */
  toggleUserStatus(userId: number): Observable<User> {
    return this.http.patch<User>(`${this.usersUrl}/${userId}/toggle-status`, {});
  }

  /** PATCH /api/users/{id} - update role */
  updateUserRole(userId: number, role: string): Observable<User> {
    return this.http.patch<User>(`${this.usersUrl}/${userId}`, { role });
  }

  /** GET /api/admin/export/orders/csv */
  exportOrdersCsv(): Observable<Blob> {
    return this.http.get(`${environment.apiUrl}/admin/export/orders/csv`, { responseType: 'blob' });
  }
}

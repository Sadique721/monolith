import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { User, Address } from '../models/user.model';
import { environment } from '../../environments/environment';
import { AuthService } from './auth.service';

@Injectable({
  providedIn: 'root'
})
export class UserService {
  private apiUrl = `${environment.apiUrl}/users`;

  constructor(private http: HttpClient, private authService: AuthService) {}

  private get userId(): number | null {
    return this.authService.currentUser()?.userId ?? (this.authService.currentUser() as any)?.id ?? null;
  }

  /** GET /api/users/profile?userId={id} */
  getProfile(): Observable<User> {
    const uid = this.userId;
    if (!uid) throw new Error('Not logged in');
    return this.http.get<User>(`${this.apiUrl}/profile?userId=${uid}`);
  }

  /** PATCH /api/users/{id} */
  updateProfile(data: Partial<User>): Observable<User> {
    const uid = this.userId;
    if (!uid) throw new Error('Not logged in');
    return this.http.patch<User>(`${this.apiUrl}/${uid}`, data);
  }

  changePassword(payload: { oldPassword: string; newPassword: string }): Observable<{ message: string }> {
    return this.http.post<{ message: string }>(`${this.apiUrl}/change-password`, payload);
  }

  /** Upload avatar directly to Cloudinary */
  uploadAvatar(file: File): Observable<{ url: string }> {
    const formData = new FormData();
    formData.append('file', file);
    return this.http.post<{ url: string }>(`${this.apiUrl}/upload-avatar`, formData);
  }

  /** GET /api/users/addresses */
  getAddresses(): Observable<Address[]> {
    return this.http.get<Address[]>(`${this.apiUrl}/addresses`);
  }

  /** POST /api/users/addresses */
  addAddress(address: Address): Observable<Address> {
    return this.http.post<Address>(`${this.apiUrl}/addresses`, address);
  }

  /** PATCH /api/users/addresses/{id} */
  updateAddress(id: number, address: Address): Observable<Address> {
    return this.http.patch<Address>(`${this.apiUrl}/addresses/${id}`, address);
  }

  /** DELETE /api/users/addresses/{id} */
  deleteAddress(id: number): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/addresses/${id}`);
  }

  /** POST /api/users/deactivate */
  deactivateAccount(): Observable<void> {
    return this.http.post<void>(`${this.apiUrl}/deactivate`, null);
  }
}

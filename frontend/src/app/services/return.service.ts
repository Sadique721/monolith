import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { ReturnRequest } from '../models/review.model';
import { environment } from '../../environments/environment';

@Injectable({
  providedIn: 'root'
})
export class ReturnService {
  private apiUrl = `${environment.apiUrl}/returns`;
  private adminUrl = `${environment.apiUrl}/admin/returns`;

  constructor(private http: HttpClient) {}

  /** Create return - backend requires X-Customer-Id from JWT filter, body = ReturnRequest */
  createReturnRequest(payload: {
    orderId: number;
    productId: number;
    quantity: number;
    reason: string;
  }): Observable<ReturnRequest> {
    return this.http.post<ReturnRequest>(this.apiUrl, payload);
  }

  /** Get returns for current customer */
  getMyReturns(): Observable<ReturnRequest[]> {
    return this.http.get<ReturnRequest[]>(this.apiUrl);
  }

  /** Admin: get all returns */
  getAllReturnsAdmin(): Observable<ReturnRequest[]> {
    return this.http.get<ReturnRequest[]>(this.adminUrl);
  }

  /** Admin: approve or reject return via PATCH /api/admin/returns/{id}/decision */
  updateReturnStatusAdmin(returnId: number, status: string): Observable<ReturnRequest> {
    return this.http.patch<ReturnRequest>(`${this.adminUrl}/${returnId}/decision`, {
      decision: status,
      adminNote: `Admin decision: ${status}`
    });
  }
}

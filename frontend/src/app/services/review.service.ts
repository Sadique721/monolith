import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { Review } from '../models/review.model';
import { environment } from '../../environments/environment';
import { AuthService } from './auth.service';

@Injectable({
  providedIn: 'root'
})
export class ReviewService {
  private apiUrl = `${environment.apiUrl}/reviews`;

  constructor(private http: HttpClient, private authService: AuthService) {}

  /** Get reviews for a product - backend returns Page<ReviewDTO> */
  getProductReviews(productId: number): Observable<any> {
    return this.http.get<any>(`${this.apiUrl}/product/${productId}`);
  }

  /** Add a review - uses ReviewRequest body */
  addReview(payload: { productId: number; rating: number; comment: string }): Observable<Review> {
    const cid = this.authService.currentUser()?.userId;
    const body = {
      customerId: cid,
      productId: payload.productId,
      rating: payload.rating,
      comment: payload.comment
    };
    return this.http.post<Review>(this.apiUrl, body);
  }

  /** Delete a review */
  deleteReview(reviewId: number): Observable<void> {
    const cid = this.authService.currentUser()?.userId;
    const isAdmin = this.authService.isAdmin();
    let params = new HttpParams();
    if (cid) params = params.set('customerId', cid.toString());
    if (isAdmin) params = params.set('isAdmin', 'true');
    return this.http.delete<void>(`${this.apiUrl}/${reviewId}`, { params });
  }

  /** Admin: Get all reviews with pagination */
  getAllReviews(page: number = 0, size: number = 100): Observable<any> {
    const params = new HttpParams()
      .set('page', page.toString())
      .set('size', size.toString());
    return this.http.get<any>(`${this.apiUrl}/all`, { params });
  }

  /** Admin: Get aggregate review stats */
  getAdminStats(): Observable<any> {
    return this.http.get<any>(`${this.apiUrl}/admin/stats`);
  }
}

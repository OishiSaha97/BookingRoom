import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { AdminBooking, AdminDashboardResponse } from '../../models/admin-booking.model';
import { PageResponse } from '../../models/page-response.model';
import { AdminUser, UserEnabledRequest } from '../../models/user.model';

@Injectable({ providedIn: 'root' })
export class AdminService {
  private baseUrl = '/api/admin';

  constructor(private http: HttpClient) {}

  getBookings(
    page = 0,
    size = 20,
    sort = 'startTime,desc',
    status?: string,
    from?: string,
    to?: string
  ): Observable<PageResponse<AdminBooking>> {
    let params = new HttpParams()
      .set('page', page.toString())
      .set('size', size.toString())
      .set('sort', sort);
    if (status) {
      params = params.set('status', status);
    }
    if (from) {
      params = params.set('from', from);
    }
    if (to) {
      params = params.set('to', to);
    }
    return this.http.get<PageResponse<AdminBooking>>(`${this.baseUrl}/bookings`, { params });
  }

  approveBooking(id: string): Observable<AdminBooking> {
    return this.http.patch<AdminBooking>(`${this.baseUrl}/bookings/${id}/approve`, {});
  }

  rejectBooking(id: string, comment: string): Observable<AdminBooking> {
    return this.http.patch<AdminBooking>(`${this.baseUrl}/bookings/${id}/reject`, { comment });
  }

  getAdminDashboard(): Observable<AdminDashboardResponse> {
    return this.http.get<AdminDashboardResponse>(`${this.baseUrl}/dashboard`);
  }

  listUsers(page = 0, size = 10, q?: string): Observable<PageResponse<AdminUser>> {
    let params = new HttpParams().set('page', page.toString()).set('size', size.toString());
    if (q) {
      params = params.set('q', q);
    }
    return this.http.get<PageResponse<AdminUser>>(`${this.baseUrl}/users`, { params });
  }

  setUserEnabled(id: string, enabled: boolean): Observable<AdminUser> {
    return this.http.patch<AdminUser>(`${this.baseUrl}/users/${id}/enabled`, { enabled });
  }
}
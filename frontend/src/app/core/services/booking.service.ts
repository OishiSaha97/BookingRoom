import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { BookingResponse, PageResponse } from '../models/booking.model';
import { AvailabilityResponse } from '../models/availability.model';

@Injectable({ providedIn: 'root' })
export class BookingService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = `${environment.apiUrl}`;

  getMyBookings(page = 0, size = 20, status?: string): Observable<PageResponse<BookingResponse>> {
    let params = new HttpParams()
      .set('page', page.toString())
      .set('size', size.toString());
    if (status) {
      params = params.set('status', status);
    }
    return this.http.get<PageResponse<BookingResponse>>(`${this.apiUrl}/bookings/my`, { params });
  }

  createBooking(data: any): Observable<BookingResponse> {
    return this.http.post<BookingResponse>(`${this.apiUrl}/bookings`, data);
  }

  cancelBooking(id: string): Observable<void> {
    return this.http.patch<void>(`${this.apiUrl}/bookings/${id}/cancel`, {});
  }

  getBooking(id: string): Observable<BookingResponse> {
    return this.http.get<BookingResponse>(`${this.apiUrl}/bookings/${id}`);
  }

  availability(roomId: string, date: string): Observable<AvailabilityResponse> {
    return this.http.get<AvailabilityResponse>(`${this.apiUrl}/rooms/${roomId}/availability?date=${date}`);
  }

  getUserDashboard(): Observable<any> {
    return this.http.get(`${this.apiUrl}/dashboard/me`);
  }
}
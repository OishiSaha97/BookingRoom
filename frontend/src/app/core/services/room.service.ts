import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import {
  PageResponse,
  Room,
  RoomActiveRequest,
  RoomFilterParams,
  RoomRequest
} from '../models/room.model';

@Injectable({ providedIn: 'root' })
export class RoomService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = `${environment.apiUrl}/rooms`;

  listRooms(params: RoomFilterParams = {}): Observable<PageResponse<Room>> {
    let httpParams = new HttpParams();

    if (params.page !== undefined && params.page !== null) {
      httpParams = httpParams.set('page', params.page.toString());
    }
    if (params.size !== undefined && params.size !== null) {
      httpParams = httpParams.set('size', params.size.toString());
    }
    if (params.sort) {
      httpParams = httpParams.set('sort', params.sort);
    }
    if (params.q && params.q.trim()) {
      httpParams = httpParams.set('q', params.q.trim());
    }
    if (params.type) {
      httpParams = httpParams.set('type', params.type);
    }
    if (params.minCapacity !== undefined && params.minCapacity !== null) {
      httpParams = httpParams.set('minCapacity', params.minCapacity.toString());
    }
    if (params.equipment && params.equipment.trim()) {
      httpParams = httpParams.set('equipment', params.equipment.trim());
    }
    if (params.active !== undefined && params.active !== null) {
      httpParams = httpParams.set('active', params.active.toString());
    }

    return this.http.get<PageResponse<Room>>(this.apiUrl, { params: httpParams });
  }

  getRoom(id: string): Observable<Room> {
    return this.http.get<Room>(`${this.apiUrl}/${id}`);
  }

  createRoom(payload: RoomRequest): Observable<Room> {
    return this.http.post<Room>(this.apiUrl, payload);
  }

  updateRoom(id: string, payload: RoomRequest): Observable<Room> {
    return this.http.put<Room>(`${this.apiUrl}/${id}`, payload);
  }

  setActive(id: string, active: boolean): Observable<Room> {
    const body: RoomActiveRequest = { active };
    return this.http.patch<Room>(`${this.apiUrl}/${id}/active`, body);
  }

  deleteRoom(id: string): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/${id}`);
  }

  uploadPhoto(id: string, file: File): Observable<Room> {
    const formData = new FormData();
    formData.append('file', file);
    return this.http.post<Room>(`${this.apiUrl}/${id}/photo`, formData);
  }

  getPhotoBlob(id: string): Observable<Blob> {
    return this.http.get(`${this.apiUrl}/${id}/photo`, { responseType: 'blob' });
  }
}

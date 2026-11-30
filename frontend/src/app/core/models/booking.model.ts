export type { PageResponse } from './room.model';

export interface BookingResponse {
  id: string;
  roomId: string;
  roomName: string;
  building: string;
  userId: string;
  userFullName: string;
  userEmail: string;
  title: string;
  attendees: number;
  startTime: string;
  endTime: string;
  status: 'PENDING' | 'APPROVED' | 'REJECTED' | 'CANCELLED';
  reviewComment?: string | null;
  reviewedBy?: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface Booking {
  id: string;
  roomId: string;
  userId: string;
  startTime: string;
  endTime: string;
  status: 'PENDING' | 'APPROVED' | 'REJECTED' | 'CANCELLED';
  comment?: string;
}
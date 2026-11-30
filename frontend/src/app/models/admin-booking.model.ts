export type BookingStatus = 'PENDING' | 'APPROVED' | 'REJECTED' | 'CANCELLED';

export interface AdminBooking {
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
  status: BookingStatus;
  reviewComment?: string | null;
  reviewedBy?: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface AdminDashboardResponse {
  pendingBookings: number;
  todayBookings: number;
  totalRooms: number;
  totalUsers: number;
}
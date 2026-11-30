export interface Booking {
  id: string;
  roomId: string;
  userId: string;
  startTime: string; // ISO
  endTime: string;
  status: 'PENDING' | 'APPROVED' | 'REJECTED' | 'CANCELLED';
  comment?: string;
}

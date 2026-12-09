export interface TimeSlotResponse {
  startTime: string;
  endTime: string;
  status: 'PENDING' | 'APPROVED' | 'REJECTED' | 'CANCELLED';
}

export interface AvailabilityResponse {
  roomId: string;
  date: string;
  openingTime: string;
  closingTime: string;
  open: boolean;
  bookedSlots: TimeSlotResponse[];
}

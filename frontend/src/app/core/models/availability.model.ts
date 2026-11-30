export interface AvailabilityResponse {
  date: string; // ISO date (YYYY-MM-DD)
  timeSlots: TimeSlot[];
}

export interface TimeSlot {
  start: string; // ISO time
  end: string;   // ISO time
  available: boolean;
}

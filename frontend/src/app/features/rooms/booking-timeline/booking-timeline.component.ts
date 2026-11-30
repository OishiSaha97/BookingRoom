import { Component, Input, OnInit } from '@angular/core';
import { BookingService } from '../../../../core/services/booking.service';
import { AvailabilityResponse, TimeSlot } from '../../../../core/models/availability.model';
import { MatSnackBar } from '@angular/material/snack-bar';

@Component({
  selector: 'app-booking-timeline',
  templateUrl: './booking-timeline.component.html',
  styleUrls: ['./booking-timeline.component.scss']
})
export class BookingTimelineComponent implements OnInit {
  @Input() roomId!: string;
  date: Date = new Date();
  slots: TimeSlot[] = [];
  loading = false;

  constructor(private bookingService: BookingService, private snack: MatSnackBar) {}

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading = true;
    const iso = this.date.toISOString().split('T')[0];
    this.bookingService.availability(this.roomId, iso).subscribe({
      next: (resp: AvailabilityResponse) => {
        this.slots = resp.timeSlots;
        this.loading = false;
      },
      error: err => {
        this.snack.open('Failed to load availability', 'Close', { duration: 3000 });
        this.loading = false;
      }
    });
  }

  // placeholder for selecting a slot – actual booking call handled by parent
}

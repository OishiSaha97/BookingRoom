import { Component, OnInit, inject, signal } from '@angular/core';
import { CommonModule, DatePipe } from '@angular/common';
import { FormControl, ReactiveFormsModule } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatIconModule } from '@angular/material/icon';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatTableModule } from '@angular/material/table';
import { MatPaginatorModule, PageEvent } from '@angular/material/paginator';
import { MatSnackBar, MatSnackBarModule } from '@angular/material/snack-bar';
import { MatChipsModule } from '@angular/material/chips';
import { MatSelectModule } from '@angular/material/select';
import { MatFormFieldModule } from '@angular/material/form-field';
import { BookingService } from '../../../core/services/booking.service';
import { BookingResponse, PageResponse } from '../../../core/models/booking.model';
import { ErrorMessageService } from '../../../core/services/error-message.service';

@Component({
  selector: 'app-my-bookings',
  standalone: true,
  imports: [
    CommonModule,
    DatePipe,
    ReactiveFormsModule,
    MatButtonModule,
    MatCardModule,
    MatIconModule,
    MatProgressSpinnerModule,
    MatTableModule,
    MatPaginatorModule,
    MatSnackBarModule,
    MatChipsModule,
    MatSelectModule,
    MatFormFieldModule
  ],
  templateUrl: './my-bookings.component.html',
  styleUrls: ['./my-bookings.component.scss']
})
export class MyBookingsComponent implements OnInit {
  private readonly bookingService = inject(BookingService);
  private readonly snackBar = inject(MatSnackBar);
  private readonly errorMessageService = inject(ErrorMessageService);

  readonly bookings = signal<BookingResponse[]>([]);
  readonly loading = signal<boolean>(false);
  readonly totalElements = signal<number>(0);
  readonly page = signal<number>(0);
  readonly size = signal<number>(10);
  readonly statusFilter = signal<string>('');

  readonly statusFilterControl = new FormControl<string>('', { nonNullable: true });

  readonly displayedColumns: string[] = ['room', 'time', 'title', 'attendees', 'status', 'actions'];

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.bookingService.getMyBookings(this.page(), this.size(), this.statusFilter() || undefined).subscribe({
      next: (resp: PageResponse<BookingResponse>) => {
        this.bookings.set(resp.content);
        this.totalElements.set(resp.totalElements);
        this.loading.set(false);
      },
      error: err => {
        this.snackBar.open(this.errorMessageService.resolve(err), 'Close', { duration: 3000 });
        this.loading.set(false);
      }
    });
  }

  cancel(id: string): void {
    if (!confirm('Are you sure you want to cancel this booking?')) return;
    this.bookingService.cancelBooking(id).subscribe({
      next: () => {
        this.snackBar.open('Booking cancelled', 'Close', { duration: 2000 });
        this.load();
      },
      error: err => {
        this.snackBar.open(this.errorMessageService.resolve(err), 'Close', { duration: 3000 });
      }
    });
  }

  onPageChange(event: PageEvent): void {
    this.page.set(event.pageIndex);
    this.size.set(event.pageSize);
    this.load();
  }

  onStatusChange(status: string): void {
    this.statusFilter.set(status);
    this.statusFilterControl.setValue(status, { emitEvent: false });
    this.page.set(0);
    this.load();
  }

  formatStatus(status: string): string {
    return status.charAt(0) + status.slice(1).toLowerCase();
  }

  getStatusClass(status: string): string {
    switch (status) {
      case 'PENDING':
        return 'status-pending';
      case 'APPROVED':
        return 'status-approved';
      case 'REJECTED':
        return 'status-rejected';
      case 'CANCELLED':
        return 'status-cancelled';
      default:
        return '';
    }
  }
}
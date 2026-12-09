import { CommonModule, DatePipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatDialog, MatDialogModule } from '@angular/material/dialog';
import { MatIconModule } from '@angular/material/icon';
import { MatPaginatorModule, PageEvent } from '@angular/material/paginator';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatSnackBar, MatSnackBarModule } from '@angular/material/snack-bar';
import { MatTabsModule } from '@angular/material/tabs';
import { MatTooltipModule } from '@angular/material/tooltip';
import { RouterLink } from '@angular/router';
import { BookingResponse, PageResponse } from '../../../core/models/booking.model';
import { BookingService } from '../../../core/services/booking.service';
import { ErrorMessageService } from '../../../core/services/error-message.service';
import { ConfirmDialogComponent } from '../../../shared/components/confirm-dialog/confirm-dialog.component';
import { StatusChipComponent } from '../../../shared/components/status-chip/status-chip.component';

@Component({
  selector: 'app-my-bookings',
  standalone: true,
  imports: [
    CommonModule,
    DatePipe,
    RouterLink,
    MatButtonModule,
    MatCardModule,
    MatDialogModule,
    MatIconModule,
    MatPaginatorModule,
    MatProgressBarModule,
    MatSnackBarModule,
    MatTabsModule,
    MatTooltipModule,
    StatusChipComponent
  ],
  templateUrl: './my-bookings.component.html',
  styleUrls: ['./my-bookings.component.scss']
})
export class MyBookingsComponent implements OnInit {
  private readonly bookingService = inject(BookingService);
  private readonly snackBar = inject(MatSnackBar);
  private readonly dialog = inject(MatDialog);
  private readonly errorMessageService = inject(ErrorMessageService);

  readonly bookings = signal<BookingResponse[]>([]);
  readonly loading = signal<boolean>(false);
  readonly totalElements = signal<number>(0);
  readonly page = signal<number>(0);
  readonly size = signal<number>(10);
  readonly statusFilter = signal<string>('');
  readonly activeFutureCount = signal<number>(0);

  readonly statusTabs: Array<{ label: string; value: string }> = [
    { label: 'All', value: '' },
    { label: 'Pending', value: 'PENDING' },
    { label: 'Approved', value: 'APPROVED' },
    { label: 'Rejected', value: 'REJECTED' },
    { label: 'Cancelled', value: 'CANCELLED' }
  ];

  ngOnInit(): void {
    this.load();
    this.loadActiveQuota();
  }

  load(): void {
    this.loading.set(true);
    this.bookingService.getMyBookings(this.page(), this.size(), this.statusFilter() || undefined).subscribe({
      next: (resp: PageResponse<BookingResponse>) => {
        this.bookings.set(resp.content);
        this.totalElements.set(resp.totalElements);
        this.loading.set(false);
      },
      error: (err) => {
        this.snackBar.open(this.errorMessageService.resolve(err), 'Close', { duration: 3000 });
        this.loading.set(false);
      }
    });
  }

  private loadActiveQuota(): void {
    this.bookingService.getMyBookings(0, 50).subscribe({
      next: (resp) => {
        const now = Date.now();
        const count = resp.content.filter(
          (b) =>
            (b.status === 'PENDING' || b.status === 'APPROVED') &&
            new Date(b.startTime).getTime() > now
        ).length;
        this.activeFutureCount.set(Math.min(count, 3));
      },
      error: () => {
        // ignore quota indicator errors
      }
    });
  }

  canCancel(booking: BookingResponse): boolean {
    if (booking.status !== 'PENDING' && booking.status !== 'APPROVED') {
      return false;
    }
    const diffMinutes = (new Date(booking.startTime).getTime() - Date.now()) / 60000;
    return diffMinutes >= 60;
  }

  cancelTooltip(booking: BookingResponse): string {
    if (booking.status !== 'PENDING' && booking.status !== 'APPROVED') {
      return 'Only pending or approved bookings can be cancelled';
    }
    return this.canCancel(booking)
      ? 'Cancel this booking'
      : 'Cannot cancel within 60 minutes of start time';
  }

  cancel(id: string): void {
    const ref = this.dialog.open(ConfirmDialogComponent, {
      data: {
        title: 'Cancel Booking',
        message: 'Are you sure you want to cancel this booking?',
        confirmText: 'Cancel Booking',
        cancelText: 'Keep'
      }
    });

    ref.afterClosed().subscribe((confirmed: boolean) => {
      if (!confirmed) return;
      this.bookingService.cancelBooking(id).subscribe({
        next: () => {
          this.snackBar.open('Booking cancelled', 'Close', { duration: 2500 });
          this.load();
          this.loadActiveQuota();
        },
        error: (err) => {
          this.snackBar.open(this.errorMessageService.resolve(err), 'Close', { duration: 3500 });
        }
      });
    });
  }

  onTabChange(index: number): void {
    const tab = this.statusTabs[index];
    this.statusFilter.set(tab?.value ?? '');
    this.page.set(0);
    this.load();
  }

  onPageChange(event: PageEvent): void {
    this.page.set(event.pageIndex);
    this.size.set(event.pageSize);
    this.load();
  }
}

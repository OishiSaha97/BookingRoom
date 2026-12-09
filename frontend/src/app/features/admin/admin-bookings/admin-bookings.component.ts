import { DatePipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormControl, ReactiveFormsModule } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatNativeDateModule } from '@angular/material/core';
import { MatDatepickerModule } from '@angular/material/datepicker';
import { MatDialog, MatDialogModule } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatPaginatorModule, PageEvent } from '@angular/material/paginator';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatSelectModule } from '@angular/material/select';
import { MatSnackBar, MatSnackBarModule } from '@angular/material/snack-bar';
import { MatTableModule } from '@angular/material/table';
import { AdminService } from '../../../core/services/admin.service';
import { AdminBooking } from '../../../models/admin-booking.model';
import { PageResponse } from '../../../models/page-response.model';
import { StatusChipComponent } from '../../../shared/components/status-chip/status-chip.component';
import { RejectBookingDialogComponent } from './reject-booking-dialog.component';

@Component({
  selector: 'app-admin-bookings',
  standalone: true,
  imports: [
    DatePipe,
    ReactiveFormsModule,
    MatTableModule,
    MatPaginatorModule,
    MatProgressSpinnerModule,
    MatCardModule,
    MatButtonModule,
    MatIconModule,
    MatInputModule,
    MatSelectModule,
    MatFormFieldModule,
    MatDatepickerModule,
    MatNativeDateModule,
    MatDialogModule,
    MatSnackBarModule,
    StatusChipComponent
  ],
  templateUrl: './admin-bookings.component.html',
  styleUrls: ['./admin-bookings.component.scss']
})
export class AdminBookingsComponent implements OnInit {
  private readonly admin = inject(AdminService);
  private readonly snackBar = inject(MatSnackBar);
  private readonly dialog = inject(MatDialog);

  readonly bookings = signal<AdminBooking[]>([]);
  readonly loading = signal<boolean>(false);
  readonly errorMessage = signal<string | null>(null);
  readonly totalElements = signal<number>(0);
  readonly pageIndex = signal<number>(0);
  readonly pageSize = signal<number>(10);
  readonly loadingIds = signal<Record<string, boolean>>({});

  readonly statusControl = new FormControl<string>('', { nonNullable: true });
  readonly fromControl = new FormControl<Date | null>(null);
  readonly toControl = new FormControl<Date | null>(null);

  readonly displayedColumns: string[] = ['room', 'time', 'user', 'title', 'attendees', 'status', 'comment', 'actions'];

  ngOnInit(): void {
    this.statusControl.valueChanges.subscribe(() => {
      this.pageIndex.set(0);
      this.load();
    });
    this.fromControl.valueChanges.subscribe(() => {
      this.pageIndex.set(0);
      this.load();
    });
    this.toControl.valueChanges.subscribe(() => {
      this.pageIndex.set(0);
      this.load();
    });
    this.load();
  }

  actionLoading(id: string): boolean {
    return !!this.loadingIds()[id];
  }

  private setActionLoading(id: string, value: boolean): void {
    this.loadingIds.update((current) => ({ ...current, [id]: value }));
  }

  load(): void {
    this.loading.set(true);
    this.errorMessage.set(null);
    const status = this.statusControl.value || undefined;
    const from = this.formatDateParam(this.fromControl.value);
    const to = this.formatDateParam(this.toControl.value);
    this.admin.getBookings(this.pageIndex(), this.pageSize(), 'startTime,desc', status, from, to).subscribe({
      next: (data: PageResponse<AdminBooking>) => {
        this.bookings.set(data.content);
        this.totalElements.set(data.totalElements);
        this.pageIndex.set(data.pageNumber);
        this.loading.set(false);
      },
      error: () => {
        this.errorMessage.set('Failed to load bookings');
        this.snackBar.open('Failed to load bookings', 'Close', { duration: 3000 });
        this.loading.set(false);
      }
    });
  }

  private formatDateParam(date: Date | null): string | undefined {
    if (!date) return undefined;
    const yyyy = date.getFullYear();
    const mm = String(date.getMonth() + 1).padStart(2, '0');
    const dd = String(date.getDate()).padStart(2, '0');
    return `${yyyy}-${mm}-${dd}`;
  }

  approve(bookingId: string): void {
    this.setActionLoading(bookingId, true);
    this.admin.approveBooking(bookingId).subscribe({
      next: () => {
        this.setActionLoading(bookingId, false);
        this.snackBar.open('Booking approved', 'Close', { duration: 2000 });
        this.load();
      },
      error: () => {
        this.setActionLoading(bookingId, false);
        this.snackBar.open('Approve failed', 'Close', { duration: 3000 });
      }
    });
  }

  reject(booking: AdminBooking): void {
    const ref = this.dialog.open(RejectBookingDialogComponent, { width: '440px' });
    ref.afterClosed().subscribe((comment: string | null) => {
      if (!comment) return;
      this.setActionLoading(booking.id, true);
      this.admin.rejectBooking(booking.id, comment).subscribe({
        next: () => {
          this.setActionLoading(booking.id, false);
          this.snackBar.open('Booking rejected', 'Close', { duration: 2000 });
          this.load();
        },
        error: () => {
          this.setActionLoading(booking.id, false);
          this.snackBar.open('Reject failed', 'Close', { duration: 3000 });
        }
      });
    });
  }

  onPageChange(event: PageEvent): void {
    this.pageIndex.set(event.pageIndex);
    this.pageSize.set(event.pageSize);
    this.load();
  }
}

import { Component, Inject, computed, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MAT_BOTTOM_SHEET_DATA, MatBottomSheetModule, MatBottomSheetRef } from '@angular/material/bottom-sheet';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatSnackBar, MatSnackBarModule } from '@angular/material/snack-bar';
import { finalize } from 'rxjs';
import { TimeSlotResponse } from '../../../core/models/availability.model';
import { Room } from '../../../core/models/room.model';
import { BookingService } from '../../../core/services/booking.service';
import { ErrorMessageService } from '../../../core/services/error-message.service';

export interface BookingSheetData {
  room: Room;
  date: string; // YYYY-MM-DD
  startHour: string; // HH:mm
  endHour: string; // HH:mm
  bookedSlots: TimeSlotResponse[];
}

@Component({
  selector: 'app-booking-sheet',
  standalone: true,
  imports: [
    ReactiveFormsModule,
    MatBottomSheetModule,
    MatButtonModule,
    MatFormFieldModule,
    MatInputModule,
    MatIconModule,
    MatProgressSpinnerModule,
    MatSnackBarModule
  ],
  template: `
    <div class="booking-sheet">
      <div class="sheet-header">
        <div>
          <h3>Book {{ data.room.name }}</h3>
          <p class="sheet-sub">{{ data.date }} · Max {{ data.room.capacity }} seats</p>
        </div>
        <button mat-icon-button type="button" (click)="close()" aria-label="Close booking form">
          <mat-icon>close</mat-icon>
        </button>
      </div>

      @if (errorMessage()) {
        <div class="form-error-banner" role="alert">
          <div>{{ errorMessage() }}</div>
          @if (suggestedSlot()) {
            <button mat-stroked-button color="primary" type="button" class="suggest-btn" (click)="applySuggestion()">
              Next available: {{ suggestedSlot()!.start }} – {{ suggestedSlot()!.end }}
            </button>
          }
        </div>
      }

      <form [formGroup]="form" (ngSubmit)="submit()" novalidate>
        <div class="time-row">
          <mat-form-field appearance="outline">
            <mat-label>Start time</mat-label>
            <input matInput type="time" formControlName="startTime" min="08:00" max="19:30" />
          </mat-form-field>

          <mat-form-field appearance="outline">
            <mat-label>End time</mat-label>
            <input matInput type="time" formControlName="endTime" min="08:30" max="20:00" />
          </mat-form-field>
        </div>

        <p class="duration-hint" [class.duration-invalid]="!isDurationValid()">
          Min 30 min, max 4 hours ({{ durationMinutes() }} min selected)
        </p>

        <div class="stepper-row">
          <span>Attendees</span>
          <div class="stepper-controls">
            <button
              mat-icon-button
              type="button"
              (click)="changeAttendees(-1)"
              [disabled]="attendees() <= 1"
              aria-label="Decrease attendees"
            >
              <mat-icon>remove</mat-icon>
            </button>
            <strong class="stepper-val">{{ attendees() }}</strong>
            <button
              mat-icon-button
              type="button"
              (click)="changeAttendees(1)"
              [disabled]="attendees() >= data.room.capacity"
              aria-label="Increase attendees"
            >
              <mat-icon>add</mat-icon>
            </button>
          </div>
        </div>

        <mat-form-field appearance="outline" class="full-width">
          <mat-label>Purpose / Title</mat-label>
          <input matInput formControlName="title" placeholder="e.g. Project Team Sync" />
          @if (form.controls.title.hasError('required')) {
            <mat-error>Purpose is required</mat-error>
          }
        </mat-form-field>

        <button
          mat-flat-button
          color="primary"
          type="submit"
          class="full-width"
          [disabled]="submitting() || !isDurationValid() || form.invalid"
        >
          @if (submitting()) {
            <mat-spinner diameter="20" />
          } @else {
            Confirm Booking
          }
        </button>
      </form>
    </div>
  `,
  styles: [`
    .booking-sheet {
      padding: 8px 4px 16px;
      display: flex;
      flex-direction: column;
      gap: 12px;
    }
    .sheet-header {
      display: flex;
      justify-content: space-between;
      align-items: flex-start;
      h3 { margin: 0; }
      .sheet-sub { margin: 2px 0 0; font-size: 13px; color: var(--cb-text-muted); }
    }
    .time-row {
      display: grid;
      grid-template-columns: 1fr 1fr;
      gap: 12px;
    }
    .duration-hint {
      margin: -8px 0 12px;
      font-size: 12px;
      color: var(--cb-text-muted);
    }
    .duration-invalid {
      color: #dc2626;
      font-weight: 600;
    }
    .stepper-row {
      display: flex;
      justify-content: space-between;
      align-items: center;
      padding: 8px 12px;
      border: 1px solid var(--cb-border);
      border-radius: 8px;
      margin-bottom: 14px;
    }
    .stepper-controls {
      display: flex;
      align-items: center;
      gap: 8px;
    }
    .stepper-val {
      min-width: 24px;
      text-align: center;
    }
    .suggest-btn {
      margin-top: 8px;
    }
  `]
})
export class BookingSheetComponent {
  private readonly fb = inject(FormBuilder);
  private readonly bookingService = inject(BookingService);
  private readonly errorMessageService = inject(ErrorMessageService);
  private readonly snackBar = inject(MatSnackBar);

  readonly submitting = signal(false);
  readonly errorMessage = signal<string | null>(null);
  readonly attendees = signal(1);
  readonly suggestedSlot = signal<{ start: string; end: string } | null>(null);

  readonly form = this.fb.nonNullable.group({
    startTime: ['09:00', [Validators.required]],
    endTime: ['10:00', [Validators.required]],
    title: ['', [Validators.required, Validators.minLength(2), Validators.maxLength(120)]]
  });

  readonly durationMinutes = computed(() => {
    const start = this.toMinutes(this.form.controls.startTime.value);
    const end = this.toMinutes(this.form.controls.endTime.value);
    return end - start;
  });

  constructor(
    private readonly sheetRef: MatBottomSheetRef<BookingSheetComponent>,
    @Inject(MAT_BOTTOM_SHEET_DATA) public readonly data: BookingSheetData
  ) {
    this.form.patchValue({
      startTime: data.startHour,
      endTime: data.endHour
    });
  }

  isDurationValid(): boolean {
    const start = this.toMinutes(this.form.controls.startTime.value);
    const end = this.toMinutes(this.form.controls.endTime.value);
    const diff = end - start;
    return diff >= 30 && diff <= 240;
  }

  changeAttendees(delta: number): void {
    const next = this.attendees() + delta;
    if (next >= 1 && next <= this.data.room.capacity) {
      this.attendees.set(next);
    }
  }

  applySuggestion(): void {
    const s = this.suggestedSlot();
    if (!s) return;
    this.form.patchValue({ startTime: s.start, endTime: s.end });
    this.errorMessage.set(null);
    this.suggestedSlot.set(null);
  }

  submit(): void {
    if (this.form.invalid || !this.isDurationValid() || this.submitting()) {
      this.form.markAllAsTouched();
      return;
    }

    this.submitting.set(true);
    this.errorMessage.set(null);
    this.suggestedSlot.set(null);

    const { startTime, endTime, title } = this.form.getRawValue();
    this.bookingService
      .createBooking({
        roomId: this.data.room.id,
        title: title.trim(),
        attendees: this.attendees(),
        startTime: `${this.data.date}T${startTime}:00`,
        endTime: `${this.data.date}T${endTime}:00`
      })
      .pipe(finalize(() => this.submitting.set(false)))
      .subscribe({
        next: (created) => {
          this.snackBar.open(
            created.status === 'PENDING'
              ? 'Booking submitted for admin approval.'
              : 'Room booked successfully!',
            'Close',
            { duration: 3500 }
          );
          this.sheetRef.dismiss(true);
        },
        error: (err: unknown) => {
          const msg = this.errorMessageService.getMessage(err, 'Could not complete booking.');
          this.errorMessage.set(msg);
          this.suggestedSlot.set(this.findNextAvailableSlot());
        }
      });
  }

  close(): void {
    this.sheetRef.dismiss(false);
  }

  private toMinutes(hhmm: string): number {
    const [h, m] = hhmm.split(':').map(Number);
    if (Number.isNaN(h) || Number.isNaN(m)) return 0;
    return h * 60 + m;
  }

  private findNextAvailableSlot(): { start: string; end: string } | null {
    for (let hour = 8; hour < 20; hour++) {
      const start = `${String(hour).padStart(2, '0')}:00`;
      const end = `${String(hour + 1).padStart(2, '0')}:00`;
      const slotStart = `${this.data.date}T${start}:00`;
      const slotEnd = `${this.data.date}T${end}:00`;
      const overlaps = this.data.bookedSlots.some(
        (b) => b.startTime < slotEnd && b.endTime > slotStart
      );
      if (!overlaps) {
        return { start, end };
      }
    }
    return null;
  }
}

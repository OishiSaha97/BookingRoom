import { Component, signal } from '@angular/core';
import { FormControl, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';

@Component({
  selector: 'app-reject-booking-dialog',
  standalone: true,
  imports: [ReactiveFormsModule, MatDialogModule, MatButtonModule, MatFormFieldModule, MatInputModule],
  template: `
    <h2 mat-dialog-title>Reject Booking Request</h2>
    <mat-dialog-content>
      <p class="dialog-hint">Provide a reason for rejecting this booking (minimum 5 characters).</p>
      <mat-form-field appearance="outline" class="full-width">
        <mat-label>Rejection Reason</mat-label>
        <textarea
          matInput
          rows="3"
          [formControl]="commentControl"
          placeholder="e.g. Room reserved for faculty exam"
        ></textarea>
        <mat-hint align="end">{{ trimmedLength() }} / 5 min characters</mat-hint>
        @if (commentControl.hasError('required')) {
          <mat-error>Reason is required</mat-error>
        } @else if (trimmedLength() < 5) {
          <mat-error>Reason must be at least 5 characters</mat-error>
        }
      </mat-form-field>
    </mat-dialog-content>
    <mat-dialog-actions align="end">
      <button mat-button type="button" (click)="cancel()">Cancel</button>
      <button
        mat-flat-button
        color="warn"
        type="button"
        [disabled]="trimmedLength() < 5"
        (click)="submit()"
      >
        Reject Booking
      </button>
    </mat-dialog-actions>
  `,
  styles: [`
    .dialog-hint {
      margin: 0 0 12px;
      font-size: 13px;
      color: var(--cb-text-muted);
    }
  `]
})
export class RejectBookingDialogComponent {
  readonly commentControl = new FormControl('', {
    nonNullable: true,
    validators: [Validators.required]
  });

  readonly trimmedLength = signal(0);

  constructor(private readonly dialogRef: MatDialogRef<RejectBookingDialogComponent>) {
    this.commentControl.valueChanges.subscribe((val) => {
      this.trimmedLength.set(val.trim().length);
    });
  }

  cancel(): void {
    this.dialogRef.close(null);
  }

  submit(): void {
    const trimmed = this.commentControl.value.trim();
    if (trimmed.length >= 5) {
      this.dialogRef.close(trimmed);
    }
  }
}

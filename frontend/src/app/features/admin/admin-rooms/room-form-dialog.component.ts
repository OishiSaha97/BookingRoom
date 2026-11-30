import { Component, inject } from '@angular/core';
import {
  FormControl,
  FormGroup,
  ReactiveFormsModule,
  Validators
} from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import {
  MAT_DIALOG_DATA,
  MatDialogModule,
  MatDialogRef
} from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { MatSlideToggleModule } from '@angular/material/slide-toggle';
import { Room, RoomRequest, RoomType } from '../../../core/models/room.model';

export interface RoomFormDialogData {
  room?: Room | null;
}

@Component({
  selector: 'app-room-form-dialog',
  standalone: true,
  imports: [
    ReactiveFormsModule,
    MatDialogModule,
    MatFormFieldModule,
    MatInputModule,
    MatSelectModule,
    MatSlideToggleModule,
    MatButtonModule
  ],
  template: `
    <h2 mat-dialog-title>{{ data.room ? 'Edit Room' : 'Create New Room' }}</h2>
    <mat-dialog-content>
      <form [formGroup]="form" class="room-form" (ngSubmit)="submit()">
        <mat-form-field appearance="outline">
          <mat-label>Room Name *</mat-label>
          <input matInput formControlName="name" placeholder="e.g. Auditorium A" />
          @if (form.controls.name.hasError('required')) {
            <mat-error>Room name is required</mat-error>
          }
          @if (form.controls.name.hasError('minlength') || form.controls.name.hasError('maxlength')) {
            <mat-error>Must be between 2 and 80 characters</mat-error>
          }
        </mat-form-field>

        <mat-form-field appearance="outline">
          <mat-label>Building *</mat-label>
          <input matInput formControlName="building" placeholder="e.g. Science Block" />
          @if (form.controls.building.hasError('required')) {
            <mat-error>Building name is required</mat-error>
          }
          @if (form.controls.building.hasError('maxlength')) {
            <mat-error>Building name must be at most 80 characters</mat-error>
          }
        </mat-form-field>

        <mat-form-field appearance="outline">
          <mat-label>Floor</mat-label>
          <input matInput formControlName="floor" placeholder="e.g. 2nd Floor, Ground" />
          @if (form.controls.floor.hasError('maxlength')) {
            <mat-error>Floor must be at most 30 characters</mat-error>
          }
        </mat-form-field>

        <mat-form-field appearance="outline">
          <mat-label>Room Type *</mat-label>
          <mat-select formControlName="type">
            <mat-option value="LECTURE_ROOM">Lecture Room</mat-option>
            <mat-option value="LAB">Lab</mat-option>
            <mat-option value="MEETING_ROOM">Meeting Room</mat-option>
            <mat-option value="STUDY_ROOM">Study Room</mat-option>
          </mat-select>
        </mat-form-field>

        <mat-form-field appearance="outline">
          <mat-label>Capacity (1–500) *</mat-label>
          <input matInput type="number" formControlName="capacity" />
          @if (form.controls.capacity.hasError('required')) {
            <mat-error>Capacity is required</mat-error>
          }
          @if (form.controls.capacity.hasError('min') || form.controls.capacity.hasError('max')) {
            <mat-error>Capacity must be between 1 and 500</mat-error>
          }
        </mat-form-field>

        <mat-form-field appearance="outline">
          <mat-label>Equipment (comma-separated)</mat-label>
          <input matInput formControlName="equipment" placeholder="e.g. Projector, Whiteboard, Audio System" />
          @if (form.controls.equipment.hasError('maxlength')) {
            <mat-error>Equipment text must be at most 200 characters</mat-error>
          }
        </mat-form-field>

        <mat-form-field appearance="outline">
          <mat-label>Description</mat-label>
          <textarea
            matInput
            rows="3"
            formControlName="description"
            placeholder="Room details, accessibility notes, etc."
          ></textarea>
          @if (form.controls.description.hasError('maxlength')) {
            <mat-error>Description must be at most 500 characters</mat-error>
          }
        </mat-form-field>

        <div class="toggle-row">
          <mat-slide-toggle formControlName="requiresApproval" color="primary">
            Requires Admin Approval for bookings
          </mat-slide-toggle>
        </div>
      </form>
    </mat-dialog-content>
    <mat-dialog-actions align="end">
      <button mat-button type="button" (click)="dialogRef.close(null)">Cancel</button>
      <button
        mat-flat-button
        color="primary"
        type="button"
        [disabled]="form.invalid"
        (click)="submit()"
      >
        {{ data.room ? 'Save Changes' : 'Create Room' }}
      </button>
    </mat-dialog-actions>
  `,
  styles: [
    `
      .room-form {
        display: flex;
        flex-direction: column;
        gap: 12px;
        min-width: 320px;
        max-width: 500px;
        padding-top: 8px;
      }
      .toggle-row {
        margin: 8px 0 16px;
      }
    `
  ]
})
export class RoomFormDialogComponent {
  readonly dialogRef = inject(MatDialogRef<RoomFormDialogComponent>);
  readonly data = inject<RoomFormDialogData>(MAT_DIALOG_DATA);

  readonly form = new FormGroup({
    name: new FormControl(this.data.room?.name || '', {
      nonNullable: true,
      validators: [Validators.required, Validators.minLength(2), Validators.maxLength(80)]
    }),
    building: new FormControl(this.data.room?.building || '', {
      nonNullable: true,
      validators: [Validators.required, Validators.maxLength(80)]
    }),
    floor: new FormControl(this.data.room?.floor || '', {
      validators: [Validators.maxLength(30)]
    }),
    type: new FormControl<RoomType>(this.data.room?.type || 'LECTURE_ROOM', {
      nonNullable: true,
      validators: [Validators.required]
    }),
    capacity: new FormControl<number>(this.data.room?.capacity || 30, {
      nonNullable: true,
      validators: [Validators.required, Validators.min(1), Validators.max(500)]
    }),
    equipment: new FormControl(this.data.room?.equipment || '', {
      validators: [Validators.maxLength(200)]
    }),
    description: new FormControl(this.data.room?.description || '', {
      validators: [Validators.maxLength(500)]
    }),
    requiresApproval: new FormControl<boolean>(this.data.room?.requiresApproval || false, {
      nonNullable: true
    })
  });

  submit(): void {
    if (this.form.invalid) return;
    const val = this.form.getRawValue();
    const payload: RoomRequest = {
      name: val.name.trim(),
      building: val.building.trim(),
      floor: val.floor?.trim() || null,
      type: val.type,
      capacity: Number(val.capacity),
      equipment: val.equipment?.trim() || null,
      description: val.description?.trim() || null,
      requiresApproval: val.requiresApproval
    };
    this.dialogRef.close(payload);
  }
}

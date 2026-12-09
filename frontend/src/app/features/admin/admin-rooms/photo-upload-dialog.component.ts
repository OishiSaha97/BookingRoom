import { Component, inject, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import {
  MAT_DIALOG_DATA,
  MatDialogModule,
  MatDialogRef
} from '@angular/material/dialog';
import { MatIconModule } from '@angular/material/icon';
import { Room } from '../../../core/models/room.model';

export interface PhotoUploadDialogData {
  room: Room;
}

@Component({
  selector: 'app-photo-upload-dialog',
  standalone: true,
  imports: [MatDialogModule, MatButtonModule, MatIconModule],
  template: `
    <h2 mat-dialog-title>Upload Photo: {{ data.room.name }}</h2>
    <mat-dialog-content>
      <div class="upload-box">
        <input
          #fileInput
          type="file"
          accept="image/png, image/jpeg, image/webp"
          style="display: none"
          (change)="onFileSelected($event)"
        />

        <div
          class="preview-area"
          [class.dragging]="isDragging()"
          (click)="fileInput.click()"
          (dragover)="onDragOver($event)"
          (dragleave)="onDragLeave()"
          (drop)="onDrop($event)"
        >
          @if (previewUrl()) {
            <img [src]="previewUrl()" alt="Selected image preview" class="preview-img" />
          } @else if (data.room.hasPhoto && data.room.photoUrl) {
            <img [src]="data.room.photoUrl" alt="Current room photo" class="preview-img" />
          } @else {
            <div class="empty-upload">
              <mat-icon>add_photo_alternate</mat-icon>
              <span>Drag &amp; drop or click to select image (PNG, JPG, WEBP, max 2 MB)</span>
            </div>
          }
        </div>

        @if (selectedFile()) {
          <p class="file-name">Selected: {{ selectedFile()?.name }} ({{ formatSize(selectedFile()?.size || 0) }})</p>
        }

        @if (validationError()) {
          <p class="error-msg">{{ validationError() }}</p>
        }
      </div>
    </mat-dialog-content>
    <mat-dialog-actions align="end">
      <button mat-button type="button" (click)="dialogRef.close(null)">Cancel</button>
      <button
        mat-flat-button
        color="primary"
        type="button"
        [disabled]="!selectedFile() || !!validationError()"
        (click)="submit()"
      >
        Upload Photo
      </button>
    </mat-dialog-actions>
  `,
  styles: [
    `
      .upload-box {
        display: flex;
        flex-direction: column;
        align-items: center;
        gap: 12px;
        min-width: 300px;
        padding-top: 8px;
      }
      .preview-area {
        width: 100%;
        height: 200px;
        border: 2px dashed #cbd5e0;
        border-radius: 8px;
        cursor: pointer;
        display: flex;
        align-items: center;
        justify-content: center;
        overflow: hidden;
        background: #f7fafc;
        transition: border-color 0.2s;
        &:hover {
          border-color: #3182ce;
        }
      }
      .preview-img {
        width: 100%;
        height: 100%;
        object-fit: cover;
      }
      .empty-upload {
        display: flex;
        flex-direction: column;
        align-items: center;
        gap: 8px;
        color: #718096;
        text-align: center;
        padding: 16px;
        mat-icon {
          font-size: 48px;
          width: 48px;
          height: 48px;
        }
      }
      .file-name {
        margin: 0;
        font-size: 13px;
        color: #4a5568;
      }
      .error-msg {
        margin: 0;
        font-size: 13px;
        color: #e53e3e;
      }
    `
  ]
})
export class PhotoUploadDialogComponent {
  readonly dialogRef = inject(MatDialogRef<PhotoUploadDialogComponent>);
  readonly data = inject<PhotoUploadDialogData>(MAT_DIALOG_DATA);

  readonly selectedFile = signal<File | null>(null);
  readonly previewUrl = signal<string | null>(null);
  readonly validationError = signal<string | null>(null);
  readonly isDragging = signal<boolean>(false);

  onDragOver(event: DragEvent): void {
    event.preventDefault();
    this.isDragging.set(true);
  }

  onDragLeave(): void {
    this.isDragging.set(false);
  }

  onDrop(event: DragEvent): void {
    event.preventDefault();
    this.isDragging.set(false);
    const file = event.dataTransfer?.files?.[0];
    if (file) {
      this.handleFile(file);
    }
  }

  onFileSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    if (!input.files || input.files.length === 0) return;
    this.handleFile(input.files[0]);
  }

  private handleFile(file: File): void {
    const allowedTypes = ['image/png', 'image/jpeg', 'image/webp'];

    if (!allowedTypes.includes(file.type)) {
      this.validationError.set('Invalid file type. Only PNG, JPG, or WEBP images are allowed.');
      this.selectedFile.set(null);
      this.previewUrl.set(null);
      return;
    }

    const maxBytes = 2 * 1024 * 1024; // 2 MB
    if (file.size > maxBytes) {
      this.validationError.set('File is too large. Maximum size is 2 MB.');
      this.selectedFile.set(null);
      this.previewUrl.set(null);
      return;
    }

    this.validationError.set(null);
    this.selectedFile.set(file);

    const reader = new FileReader();
    reader.onload = () => {
      this.previewUrl.set(reader.result as string);
    };
    reader.readAsDataURL(file);
  }

  formatSize(bytes: number): string {
    if (bytes < 1024) return bytes + ' B';
    if (bytes < 1024 * 1024) return (bytes / 1024).toFixed(1) + ' KB';
    return (bytes / (1024 * 1024)).toFixed(2) + ' MB';
  }

  submit(): void {
    if (this.selectedFile()) {
      this.dialogRef.close(this.selectedFile());
    }
  }
}

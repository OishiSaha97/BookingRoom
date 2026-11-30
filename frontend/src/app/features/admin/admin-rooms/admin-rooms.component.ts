import { Component, OnDestroy, OnInit, inject, signal } from '@angular/core';
import { FormControl, ReactiveFormsModule } from '@angular/forms';
import { Subscription, debounceTime, distinctUntilChanged } from 'rxjs';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatDialog, MatDialogModule } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatPaginatorModule, PageEvent } from '@angular/material/paginator';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatSelectModule } from '@angular/material/select';
import { MatSlideToggleModule } from '@angular/material/slide-toggle';
import { MatSnackBar, MatSnackBarModule } from '@angular/material/snack-bar';
import { MatTableModule } from '@angular/material/table';
import {
  Room,
  RoomFilterParams,
  RoomRequest,
  RoomType
} from '../../../core/models/room.model';
import { ErrorMessageService } from '../../../core/services/error-message.service';
import { RoomService } from '../../../core/services/room.service';
import { ConfirmDialogComponent } from '../../../shared/components/confirm-dialog/confirm-dialog.component';
import { PhotoUploadDialogComponent } from './photo-upload-dialog.component';
import { RoomFormDialogComponent } from './room-form-dialog.component';

@Component({
  selector: 'app-admin-rooms',
  standalone: true,
  imports: [
    ReactiveFormsModule,
    MatCardModule,
    MatTableModule,
    MatButtonModule,
    MatIconModule,
    MatFormFieldModule,
    MatInputModule,
    MatSelectModule,
    MatSlideToggleModule,
    MatPaginatorModule,
    MatProgressSpinnerModule,
    MatDialogModule,
    MatSnackBarModule
  ],
  templateUrl: './admin-rooms.component.html',
  styleUrls: ['./admin-rooms.component.scss']
})
export class AdminRoomsComponent implements OnInit, OnDestroy {
  private readonly roomService = inject(RoomService);
  private readonly errorMessageService = inject(ErrorMessageService);
  private readonly dialog = inject(MatDialog);
  private readonly snackBar = inject(MatSnackBar);

  readonly rooms = signal<Room[]>([]);
  readonly loading = signal<boolean>(true);
  readonly errorMessage = signal<string | null>(null);

  readonly pageIndex = signal<number>(0);
  readonly pageSize = signal<number>(10);
  readonly totalElements = signal<number>(0);

  readonly searchControl = new FormControl<string>('', { nonNullable: true });
  readonly typeControl = new FormControl<RoomType | ''>('', { nonNullable: true });
  readonly activeControl = new FormControl<boolean | null>(null);

  readonly displayedColumns: string[] = [
    'photo',
    'name',
    'type',
    'capacity',
    'approval',
    'active',
    'actions'
  ];

  private readonly subs = new Subscription();

  ngOnInit(): void {
    this.subs.add(
      this.searchControl.valueChanges
        .pipe(debounceTime(300), distinctUntilChanged())
        .subscribe(() => {
          this.pageIndex.set(0);
          this.loadRooms();
        })
    );

    this.subs.add(
      this.typeControl.valueChanges.subscribe(() => {
        this.pageIndex.set(0);
        this.loadRooms();
      })
    );

    this.subs.add(
      this.activeControl.valueChanges.subscribe(() => {
        this.pageIndex.set(0);
        this.loadRooms();
      })
    );

    this.loadRooms();
  }

  ngOnDestroy(): void {
    this.subs.unsubscribe();
  }

  loadRooms(): void {
    this.loading.set(true);
    this.errorMessage.set(null);

    const params: RoomFilterParams = {
      page: this.pageIndex(),
      size: this.pageSize(),
      q: this.searchControl.value.trim() || undefined,
      type: this.typeControl.value || undefined,
      active: this.activeControl.value ?? undefined
    };

    this.roomService.listRooms(params).subscribe({
      next: (response) => {
        this.rooms.set(response.content);
        this.totalElements.set(response.totalElements);
        this.pageIndex.set(response.pageNumber);
        this.pageSize.set(response.pageSize);
        this.loading.set(false);
      },
      error: (err) => {
        this.errorMessage.set(this.errorMessageService.resolve(err));
        this.loading.set(false);
      }
    });
  }

  onPageChange(event: PageEvent): void {
    this.pageIndex.set(event.pageIndex);
    this.pageSize.set(event.pageSize);
    this.loadRooms();
  }

  openCreateDialog(): void {
    const ref = this.dialog.open(RoomFormDialogComponent, {
      data: { room: null },
      width: '520px'
    });

    ref.afterClosed().subscribe((result: RoomRequest | null) => {
      if (!result) return;
      this.roomService.createRoom(result).subscribe({
        next: (created) => {
          this.snackBar.open(`Room "${created.name}" created successfully`, 'Close', { duration: 3000 });
          this.loadRooms();
        },
        error: (err) => {
          this.snackBar.open(this.errorMessageService.resolve(err), 'Close', { duration: 5000 });
        }
      });
    });
  }

  openEditDialog(room: Room): void {
    const ref = this.dialog.open(RoomFormDialogComponent, {
      data: { room },
      width: '520px'
    });

    ref.afterClosed().subscribe((result: RoomRequest | null) => {
      if (!result) return;
      this.roomService.updateRoom(room.id, result).subscribe({
        next: (updated) => {
          this.snackBar.open(`Room "${updated.name}" updated`, 'Close', { duration: 3000 });
          this.loadRooms();
        },
        error: (err) => {
          this.snackBar.open(this.errorMessageService.resolve(err), 'Close', { duration: 5000 });
        }
      });
    });
  }

  toggleActive(room: Room, active: boolean): void {
    this.roomService.setActive(room.id, active).subscribe({
      next: (updated) => {
        this.rooms.update((list) =>
          list.map((r) => (r.id === updated.id ? updated : r))
        );
        this.snackBar.open(
          `Room "${room.name}" is now ${active ? 'active' : 'inactive'}`,
          'Close',
          { duration: 2500 }
        );
      },
      error: (err) => {
        this.snackBar.open(this.errorMessageService.resolve(err), 'Close', { duration: 5000 });
        this.loadRooms();
      }
    });
  }

  openPhotoDialog(room: Room): void {
    const ref = this.dialog.open(PhotoUploadDialogComponent, {
      data: { room },
      width: '420px'
    });

    ref.afterClosed().subscribe((file: File | null) => {
      if (!file) return;
      this.roomService.uploadPhoto(room.id, file).subscribe({
        next: (updated) => {
          this.snackBar.open(`Photo updated for "${room.name}"`, 'Close', { duration: 3000 });
          this.rooms.update((list) =>
            list.map((r) => (r.id === updated.id ? updated : r))
          );
        },
        error: (err) => {
          this.snackBar.open(this.errorMessageService.resolve(err), 'Close', { duration: 5000 });
        }
      });
    });
  }

  confirmDelete(room: Room): void {
    const ref = this.dialog.open(ConfirmDialogComponent, {
      data: {
        title: 'Delete Room',
        message: `Are you sure you want to delete room "${room.name}" (${room.building})? This action cannot be undone.`,
        confirmText: 'Delete',
        confirmColor: 'warn'
      }
    });

    ref.afterClosed().subscribe((confirmed: boolean) => {
      if (!confirmed) return;
      this.roomService.deleteRoom(room.id).subscribe({
        next: () => {
          this.snackBar.open(`Room "${room.name}" deleted`, 'Close', { duration: 3000 });
          this.loadRooms();
        },
        error: (err) => {
          this.snackBar.open(this.errorMessageService.resolve(err), 'Close', { duration: 5000 });
        }
      });
    });
  }

  formatType(type: RoomType): string {
    switch (type) {
      case 'LECTURE_ROOM':
        return 'Lecture Room';
      case 'LAB':
        return 'Laboratory';
      case 'MEETING_ROOM':
        return 'Meeting Room';
      case 'STUDY_ROOM':
        return 'Study Room';
      default:
        return type;
    }
  }
}

import { Component, OnDestroy, OnInit, inject, signal } from '@angular/core';
import { FormControl, ReactiveFormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { Subscription, debounceTime, distinctUntilChanged } from 'rxjs';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatChipsModule } from '@angular/material/chips';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatPaginatorModule, PageEvent } from '@angular/material/paginator';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatSelectModule } from '@angular/material/select';
import { Room, RoomFilterParams, RoomType } from '../../../core/models/room.model';
import { AuthService } from '../../../core/services/auth.service';
import { ErrorMessageService } from '../../../core/services/error-message.service';
import { RoomService } from '../../../core/services/room.service';

@Component({
  selector: 'app-room-list',
  standalone: true,
  imports: [
    ReactiveFormsModule,
    RouterLink,
    MatCardModule,
    MatButtonModule,
    MatIconModule,
    MatFormFieldModule,
    MatInputModule,
    MatSelectModule,
    MatChipsModule,
    MatPaginatorModule,
    MatProgressSpinnerModule
  ],
  templateUrl: './room-list.component.html',
  styleUrls: ['./room-list.component.scss']
})
export class RoomListComponent implements OnInit, OnDestroy {
  readonly authService = inject(AuthService);
  private readonly roomService = inject(RoomService);
  private readonly errorMessageService = inject(ErrorMessageService);

  readonly rooms = signal<Room[]>([]);
  readonly loading = signal<boolean>(true);
  readonly errorMessage = signal<string | null>(null);

  readonly pageIndex = signal<number>(0);
  readonly pageSize = signal<number>(12);
  readonly totalElements = signal<number>(0);

  readonly searchControl = new FormControl<string>('', { nonNullable: true });
  readonly typeControl = new FormControl<RoomType | ''>('', { nonNullable: true });
  readonly minCapacityControl = new FormControl<number | null>(null);
  readonly equipmentControl = new FormControl<string>('', { nonNullable: true });
  readonly sortControl = new FormControl<string>('name,asc', { nonNullable: true });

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
      this.minCapacityControl.valueChanges
        .pipe(debounceTime(300), distinctUntilChanged())
        .subscribe(() => {
          this.pageIndex.set(0);
          this.loadRooms();
        })
    );

    this.subs.add(
      this.equipmentControl.valueChanges
        .pipe(debounceTime(300), distinctUntilChanged())
        .subscribe(() => {
          this.pageIndex.set(0);
          this.loadRooms();
        })
    );

    this.subs.add(
      this.sortControl.valueChanges.subscribe(() => {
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
      sort: this.sortControl.value,
      q: this.searchControl.value.trim() || undefined,
      type: this.typeControl.value || undefined,
      minCapacity: this.minCapacityControl.value ?? undefined,
      equipment: this.equipmentControl.value.trim() || undefined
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

  resetFilters(): void {
    this.searchControl.setValue('', { emitEvent: false });
    this.typeControl.setValue('', { emitEvent: false });
    this.minCapacityControl.setValue(null, { emitEvent: false });
    this.equipmentControl.setValue('', { emitEvent: false });
    this.sortControl.setValue('name,asc', { emitEvent: false });
    this.pageIndex.set(0);
    this.loadRooms();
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

  getTypeIcon(type: RoomType): string {
    switch (type) {
      case 'LECTURE_ROOM':
        return 'school';
      case 'LAB':
        return 'science';
      case 'MEETING_ROOM':
        return 'groups';
      case 'STUDY_ROOM':
        return 'menu_book';
      default:
        return 'meeting_room';
    }
  }
}
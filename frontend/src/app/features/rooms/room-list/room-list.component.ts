import { Component, OnDestroy, OnInit, inject, signal } from '@angular/core';
import { FormControl, ReactiveFormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { Subscription, debounceTime, distinctUntilChanged } from 'rxjs';
import { MatBottomSheet, MatBottomSheetModule } from '@angular/material/bottom-sheet';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatChipsModule } from '@angular/material/chips';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatPaginatorModule, PageEvent } from '@angular/material/paginator';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatSelectModule } from '@angular/material/select';
import { MatTooltipModule } from '@angular/material/tooltip';
import { Room, RoomFilterParams, RoomType } from '../../../core/models/room.model';
import { AuthService } from '../../../core/services/auth.service';
import { ErrorMessageService } from '../../../core/services/error-message.service';
import { RoomService } from '../../../core/services/room.service';
import { RoomFiltersData, RoomFiltersSheetComponent } from './room-filters-sheet.component';

@Component({
  selector: 'app-room-list',
  standalone: true,
  imports: [
    ReactiveFormsModule,
    RouterLink,
    MatBottomSheetModule,
    MatCardModule,
    MatButtonModule,
    MatIconModule,
    MatFormFieldModule,
    MatInputModule,
    MatSelectModule,
    MatChipsModule,
    MatPaginatorModule,
    MatProgressSpinnerModule,
    MatTooltipModule
  ],
  templateUrl: './room-list.component.html',
  styleUrls: ['./room-list.component.scss']
})
export class RoomListComponent implements OnInit, OnDestroy {
  readonly authService = inject(AuthService);
  private readonly roomService = inject(RoomService);
  private readonly errorMessageService = inject(ErrorMessageService);
  private readonly bottomSheet = inject(MatBottomSheet);

  readonly rooms = signal<Room[]>([]);
  readonly loading = signal<boolean>(true);
  readonly errorMessage = signal<string | null>(null);

  readonly pageIndex = signal<number>(0);
  readonly pageSize = signal<number>(12);
  readonly totalElements = signal<number>(0);

  readonly searchControl = new FormControl<string>('', { nonNullable: true });
  readonly selectedType = signal<RoomType | ''>('');
  readonly minCapacity = signal<number>(0);
  readonly equipmentList = signal<string[]>([]);
  readonly sort = signal<string>('name,asc');

  readonly typeChips: Array<{ value: RoomType | ''; label: string; icon: string }> = [
    { value: '', label: 'All', icon: 'apps' },
    { value: 'LECTURE_ROOM', label: 'Lecture', icon: 'school' },
    { value: 'LAB', label: 'Lab', icon: 'science' },
    { value: 'MEETING_ROOM', label: 'Meeting', icon: 'groups' },
    { value: 'STUDY_ROOM', label: 'Study', icon: 'menu_book' }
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
    this.loadRooms();
  }

  ngOnDestroy(): void {
    this.subs.unsubscribe();
  }

  selectType(type: RoomType | ''): void {
    this.selectedType.set(type);
    this.pageIndex.set(0);
    this.loadRooms();
  }

  openFiltersSheet(): void {
    const ref = this.bottomSheet.open(RoomFiltersSheetComponent, {
      data: {
        minCapacity: this.minCapacity(),
        equipmentList: this.equipmentList(),
        sort: this.sort()
      } satisfies RoomFiltersData
    });

    ref.afterDismissed().subscribe((result?: RoomFiltersData) => {
      if (!result) return;
      this.minCapacity.set(result.minCapacity);
      this.equipmentList.set(result.equipmentList);
      this.sort.set(result.sort);
      this.pageIndex.set(0);
      this.loadRooms();
    });
  }

  hasActiveFilters(): boolean {
    return (
      Boolean(this.searchControl.value.trim()) ||
      Boolean(this.selectedType()) ||
      this.minCapacity() > 0 ||
      this.equipmentList().length > 0 ||
      this.sort() !== 'name,asc'
    );
  }

  loadRooms(): void {
    this.loading.set(true);
    this.errorMessage.set(null);

    const params: RoomFilterParams = {
      page: this.pageIndex(),
      size: this.pageSize(),
      sort: this.sort(),
      q: this.searchControl.value.trim() || undefined,
      type: this.selectedType() || undefined,
      minCapacity: this.minCapacity() > 0 ? this.minCapacity() : undefined,
      equipment: this.equipmentList().length > 0 ? this.equipmentList()[0] : undefined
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
    this.selectedType.set('');
    this.minCapacity.set(0);
    this.equipmentList.set([]);
    this.sort.set('name,asc');
    this.pageIndex.set(0);
    this.loadRooms();
  }

  getEquipmentItems(equipment?: string | null): string[] {
    if (!equipment) return [];
    return equipment
      .split(',')
      .map((s) => s.trim())
      .filter(Boolean)
      .slice(0, 4);
  }

  getEquipmentIcon(item: string): string {
    const lower = item.toLowerCase();
    if (lower.includes('projector')) return 'videocam';
    if (lower.includes('ac') || lower.includes('air')) return 'ac_unit';
    if (lower.includes('whiteboard') || lower.includes('board')) return 'edit_note';
    if (lower.includes('pc') || lower.includes('computer')) return 'computer';
    return 'check_circle_outline';
  }

  formatType(type: RoomType): string {
    switch (type) {
      case 'LECTURE_ROOM':
        return 'Lecture';
      case 'LAB':
        return 'Lab';
      case 'MEETING_ROOM':
        return 'Meeting';
      case 'STUDY_ROOM':
        return 'Study';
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

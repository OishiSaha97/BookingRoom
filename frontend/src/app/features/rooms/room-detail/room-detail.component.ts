import { Component, OnInit, inject, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { MatBottomSheet, MatBottomSheetModule } from '@angular/material/bottom-sheet';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatChipsModule } from '@angular/material/chips';
import { MatIconModule } from '@angular/material/icon';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { TimeSlotResponse } from '../../../core/models/availability.model';
import { Room, RoomType } from '../../../core/models/room.model';
import { AuthService } from '../../../core/services/auth.service';
import { BookingService } from '../../../core/services/booking.service';
import { ErrorMessageService } from '../../../core/services/error-message.service';
import { RoomService } from '../../../core/services/room.service';
import { BookingSheetComponent, BookingSheetData } from './booking-sheet.component';

export interface DateStripItem {
  iso: string;
  dayName: string;
  dayNum: string;
  month: string;
  isSunday: boolean;
}

export interface TimelineBlock {
  startHour: string;
  endHour: string;
  booked: boolean;
  status?: string;
}

@Component({
  selector: 'app-room-detail',
  standalone: true,
  imports: [
    RouterLink,
    MatBottomSheetModule,
    MatCardModule,
    MatButtonModule,
    MatIconModule,
    MatChipsModule,
    MatProgressSpinnerModule
  ],
  templateUrl: './room-detail.component.html',
  styleUrls: ['./room-detail.component.scss']
})
export class RoomDetailComponent implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly roomService = inject(RoomService);
  private readonly bookingService = inject(BookingService);
  private readonly errorMessageService = inject(ErrorMessageService);
  private readonly bottomSheet = inject(MatBottomSheet);
  readonly authService = inject(AuthService);

  readonly room = signal<Room | null>(null);
  readonly loading = signal<boolean>(true);
  readonly loadingTimeline = signal<boolean>(false);
  readonly errorMessage = signal<string | null>(null);

  readonly dateStrip: DateStripItem[] = this.build30DayStrip();
  readonly selectedDate = signal<string>(this.findFirstOpenDate());
  readonly bookedSlots = signal<TimeSlotResponse[]>([]);
  readonly timelineBlocks = signal<TimelineBlock[]>([]);

  ngOnInit(): void {
    const roomId = this.route.snapshot.paramMap.get('id');
    if (!roomId) {
      this.errorMessage.set('Invalid room identifier');
      this.loading.set(false);
      return;
    }
    this.loadRoom(roomId);
  }

  loadRoom(id: string): void {
    this.loading.set(true);
    this.errorMessage.set(null);

    this.roomService.getRoom(id).subscribe({
      next: (data) => {
        this.room.set(data);
        this.loading.set(false);
        this.loadAvailability(data.id, this.selectedDate());
      },
      error: (err) => {
        this.errorMessage.set(this.errorMessageService.resolve(err));
        this.loading.set(false);
      }
    });
  }

  selectDate(item: DateStripItem): void {
    if (item.isSunday) return;
    this.selectedDate.set(item.iso);
    const currentRoom = this.room();
    if (currentRoom) {
      this.loadAvailability(currentRoom.id, item.iso);
    }
  }

  loadAvailability(roomId: string, date: string): void {
    this.loadingTimeline.set(true);
    this.bookingService.availability(roomId, date).subscribe({
      next: (resp) => {
        const slots = resp.bookedSlots ?? [];
        this.bookedSlots.set(slots);
        this.timelineBlocks.set(this.buildTimeline(date, slots));
        this.loadingTimeline.set(false);
      },
      error: () => {
        this.bookedSlots.set([]);
        this.timelineBlocks.set(this.buildTimeline(date, []));
        this.loadingTimeline.set(false);
      }
    });
  }

  openBookingSheet(block: TimelineBlock): void {
    const currentRoom = this.room();
    if (!currentRoom || block.booked) return;

    const ref = this.bottomSheet.open(BookingSheetComponent, {
      data: {
        room: currentRoom,
        date: this.selectedDate(),
        startHour: block.startHour,
        endHour: block.endHour,
        bookedSlots: this.bookedSlots()
      } satisfies BookingSheetData
    });

    ref.afterDismissed().subscribe((booked) => {
      if (booked) {
        this.loadAvailability(currentRoom.id, this.selectedDate());
      }
    });
  }

  private buildTimeline(date: string, slots: TimeSlotResponse[]): TimelineBlock[] {
    const blocks: TimelineBlock[] = [];
    for (let hour = 8; hour < 20; hour++) {
      const startHour = `${String(hour).padStart(2, '0')}:00`;
      const endHour = `${String(hour + 1).padStart(2, '0')}:00`;
      const blockStart = `${date}T${startHour}:00`;
      const blockEnd = `${date}T${endHour}:00`;
      const match = slots.find((s) => s.startTime < blockEnd && s.endTime > blockStart);
      blocks.push({
        startHour,
        endHour,
        booked: Boolean(match),
        status: match?.status
      });
    }
    return blocks;
  }

  private build30DayStrip(): DateStripItem[] {
    const days: DateStripItem[] = [];
    const today = new Date();
    for (let i = 0; i <= 30; i++) {
      const d = new Date(today.getFullYear(), today.getMonth(), today.getDate() + i);
      const yyyy = d.getFullYear();
      const mm = String(d.getMonth() + 1).padStart(2, '0');
      const dd = String(d.getDate()).padStart(2, '0');
      days.push({
        iso: `${yyyy}-${mm}-${dd}`,
        dayName: d.toLocaleDateString('en-US', { weekday: 'short' }),
        dayNum: dd,
        month: d.toLocaleDateString('en-US', { month: 'short' }),
        isSunday: d.getDay() === 0
      });
    }
    return days;
  }

  private findFirstOpenDate(): string {
    return this.dateStrip.find((d) => !d.isSunday)?.iso ?? this.dateStrip[0].iso;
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

  parseEquipment(equipment: string): string[] {
    return equipment
      .split(',')
      .map((item) => item.trim())
      .filter((item) => item.length > 0);
  }
}

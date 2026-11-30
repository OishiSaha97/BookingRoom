import { Component, OnInit, inject, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatChipsModule } from '@angular/material/chips';
import { MatIconModule } from '@angular/material/icon';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { Room, RoomType } from '../../../core/models/room.model';
import { AuthService } from '../../../core/services/auth.service';
import { ErrorMessageService } from '../../../core/services/error-message.service';
import { RoomService } from '../../../core/services/room.service';

@Component({
  selector: 'app-room-detail',
  standalone: true,
  imports: [
    RouterLink,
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
  private readonly errorMessageService = inject(ErrorMessageService);
  readonly authService = inject(AuthService);

  readonly room = signal<Room | null>(null);
  readonly loading = signal<boolean>(true);
  readonly errorMessage = signal<string | null>(null);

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
      },
      error: (err) => {
        this.errorMessage.set(this.errorMessageService.resolve(err));
        this.loading.set(false);
      }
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

import { DatePipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatIconModule } from '@angular/material/icon';
import { BookingResponse } from '../../core/models/booking.model';
import { AuthService } from '../../core/services/auth.service';
import { BookingService } from '../../core/services/booking.service';
import { StatusChipComponent } from '../../shared/components/status-chip/status-chip.component';

interface UserDashboardData {
  upcomingBookings: BookingResponse[];
  pendingCount: number;
  approvedCount: number;
  rejectedCount: number;
  cancelledCount: number;
  totalCount: number;
}

@Component({
  selector: 'app-dashboard',
  standalone: true,
  imports: [DatePipe, RouterLink, MatCardModule, MatButtonModule, MatIconModule, StatusChipComponent],
  template: `
    <div class="page-container">
      <header class="dash-header">
        <div>
          <h1>Welcome, {{ authService.currentUser()?.fullName }}</h1>
          <p class="dash-sub">Your campus room booking overview</p>
        </div>
        <a mat-flat-button color="primary" routerLink="/rooms">
          <mat-icon>add</mat-icon>
          Book a room
        </a>
      </header>

      @if (loading()) {
        <div class="skeleton-box hero-skel"></div>
        <div class="tiles-grid">
          @for (i of [1, 2, 3, 4]; track i) {
            <div class="skeleton-box tile-skel"></div>
          }
        </div>
      } @else {
        @if (dashboard(); as d) {
        <!-- Next Upcoming Booking Hero Card -->
        <mat-card class="hero-card">
          <mat-card-header>
            <mat-icon mat-card-avatar class="hero-icon">event</mat-icon>
            <mat-card-title>Next Upcoming Booking</mat-card-title>
            <mat-card-subtitle>Your nearest scheduled room reservation</mat-card-subtitle>
          </mat-card-header>
          <mat-card-content>
            @if (d.upcomingBookings.length > 0) {
              @let nextBooking = d.upcomingBookings[0];
              <div class="hero-booking">
                <div>
                  <h3>{{ nextBooking.title }}</h3>
                  <p>{{ nextBooking.roomName }} · {{ nextBooking.building }}</p>
                  <p class="hero-time">
                    {{ nextBooking.startTime | date:'EEE, MMM d, y · HH:mm' }} – {{ nextBooking.endTime | date:'HH:mm' }}
                  </p>
                </div>
                <app-status-chip [status]="nextBooking.status"></app-status-chip>
              </div>
            } @else {
              <p class="no-upcoming">No upcoming bookings yet. Find an available room to get started!</p>
            }
          </mat-card-content>
          <mat-card-actions>
            <a mat-button color="primary" routerLink="/my-bookings">View My Bookings</a>
            <a mat-flat-button color="primary" routerLink="/rooms">Book a room</a>
          </mat-card-actions>
        </mat-card>

        <!-- Status Count Tiles -->
        <div class="tiles-grid">
          <mat-card class="stat-tile pending-tile">
            <span class="tile-label">Pending</span>
            <strong class="tile-value">{{ d.pendingCount }}</strong>
          </mat-card>
          <mat-card class="stat-tile approved-tile">
            <span class="tile-label">Approved</span>
            <strong class="tile-value">{{ d.approvedCount }}</strong>
          </mat-card>
          <mat-card class="stat-tile rejected-tile">
            <span class="tile-label">Rejected</span>
            <strong class="tile-value">{{ d.rejectedCount }}</strong>
          </mat-card>
          <mat-card class="stat-tile cancelled-tile">
            <span class="tile-label">Cancelled</span>
            <strong class="tile-value">{{ d.cancelledCount }}</strong>
          </mat-card>
        </div>
        }
      }
    </div>
  `,
  styles: [`
    .dash-header {
      display: flex;
      justify-content: space-between;
      align-items: center;
      flex-wrap: wrap;
      gap: 12px;
      margin-bottom: 20px;
      h1 { margin: 0 0 4px; }
      .dash-sub { margin: 0; color: var(--cb-text-muted); }
    }
    .hero-card {
      margin-bottom: 20px;
      border-radius: 12px;
    }
    .hero-icon {
      color: var(--cb-primary);
    }
    .hero-booking {
      display: flex;
      justify-content: space-between;
      align-items: flex-start;
      gap: 12px;
      margin-top: 12px;
      h3 { margin: 0 0 4px; }
      p { margin: 0 0 4px; color: var(--cb-text-muted); }
      .hero-time { color: var(--cb-text); font-weight: 500; }
    }
    .no-upcoming {
      margin-top: 12px;
      color: var(--cb-text-muted);
    }
    .tiles-grid {
      display: grid;
      grid-template-columns: repeat(auto-fit, minmax(160px, 1fr));
      gap: 14px;
    }
    .stat-tile {
      padding: 18px;
      border-radius: 12px;
      display: flex;
      flex-direction: column;
      gap: 6px;
    }
    .tile-label { font-size: 13px; font-weight: 600; }
    .tile-value { font-size: 28px; }
    .pending-tile { border-left: 4px solid #f59e0b; }
    .approved-tile { border-left: 4px solid #10b981; }
    .rejected-tile { border-left: 4px solid #ef4444; }
    .cancelled-tile { border-left: 4px solid #6b7280; }
    .hero-skel { height: 150px; margin-bottom: 20px; }
    .tile-skel { height: 90px; }
  `]
})
export class DashboardComponent implements OnInit {
  readonly authService = inject(AuthService);
  private readonly bookingService = inject(BookingService);

  readonly loading = signal(true);
  readonly dashboard = signal<UserDashboardData | null>(null);

  ngOnInit(): void {
    this.bookingService.getUserDashboard().subscribe({
      next: (data) => {
        this.dashboard.set(data);
        this.loading.set(false);
      },
      error: () => {
        this.dashboard.set({
          upcomingBookings: [],
          pendingCount: 0,
          approvedCount: 0,
          rejectedCount: 0,
          cancelledCount: 0,
          totalCount: 0
        });
        this.loading.set(false);
      }
    });
  }
}

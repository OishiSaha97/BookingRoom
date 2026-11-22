import { Component, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatIconModule } from '@angular/material/icon';
import { AuthService } from '../../core/services/auth.service';

@Component({
  selector: 'app-dashboard',
  standalone: true,
  imports: [RouterLink, MatCardModule, MatButtonModule, MatIconModule],
  template: `
    <div class="page-container">
      <h1>Welcome, {{ authService.currentUser()?.fullName }}</h1>
      <mat-card class="welcome-card">
        <mat-card-header>
          <mat-icon mat-card-avatar color="primary">verified_user</mat-icon>
          <mat-card-title>Signed in as {{ authService.currentUser()?.role }}</mat-card-title>
          <mat-card-subtitle>{{ authService.currentUser()?.email }}</mat-card-subtitle>
        </mat-card-header>
        <mat-card-content>
          <p>
            Authentication and profile management are active. Room catalog and booking widgets will
            appear here in Steps 2 and 3.
          </p>
        </mat-card-content>
        <mat-card-actions>
          <a mat-flat-button color="primary" routerLink="/profile">Manage Profile</a>
        </mat-card-actions>
      </mat-card>
    </div>
  `,
  styles: `
    .welcome-card {
      max-width: 640px;
      margin-top: 16px;
    }
  `
})
export class DashboardComponent {
  readonly authService = inject(AuthService);
}

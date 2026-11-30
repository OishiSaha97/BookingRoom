import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';

@Component({
  selector: 'app-not-found',
  standalone: true,
  imports: [RouterLink, MatCardModule, MatButtonModule],
  template: `
    <div class="auth-page-wrapper">
      <mat-card class="auth-card">
        <mat-card-header>
          <mat-card-title>404 - Page Not Found</mat-card-title>
          <mat-card-subtitle>The page you are looking for does not exist.</mat-card-subtitle>
        </mat-card-header>
        <mat-card-actions>
          <a mat-flat-button color="primary" routerLink="/rooms">Browse Rooms</a>
        </mat-card-actions>
      </mat-card>
    </div>
  `
})
export class NotFoundComponent {}

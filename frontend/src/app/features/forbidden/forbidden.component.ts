import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';

@Component({
  selector: 'app-forbidden',
  standalone: true,
  imports: [RouterLink, MatCardModule, MatButtonModule],
  template: `
    <div class="auth-page-wrapper">
      <mat-card class="auth-card">
        <mat-card-header>
          <mat-card-title>403 - Access Denied</mat-card-title>
          <mat-card-subtitle>You do not have permission to view this page.</mat-card-subtitle>
        </mat-card-header>
        <mat-card-actions>
          <a mat-flat-button color="primary" routerLink="/dashboard">Back to Dashboard</a>
        </mat-card-actions>
      </mat-card>
    </div>
  `
})
export class ForbiddenComponent {}

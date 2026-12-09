import { Component, OnInit, inject, signal } from '@angular/core';
import { AdminService } from '../../../core/services/admin.service';
import { PageResponse } from '../../../models/page-response.model';
import { AdminUser } from '../../../models/user.model';
import { MatSnackBar, MatSnackBarModule } from '@angular/material/snack-bar';
import { MatDialog, MatDialogModule } from '@angular/material/dialog';
import { ConfirmDialogComponent } from '../../../shared/components/confirm-dialog/confirm-dialog.component';
import { MatTableModule } from '@angular/material/table';
import { MatSlideToggleModule } from '@angular/material/slide-toggle';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatCardModule } from '@angular/material/card';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatPaginatorModule, PageEvent } from '@angular/material/paginator';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { FormsModule } from '@angular/forms';

@Component({
  selector: 'app-admin-users',
  standalone: true,
  imports: [
    MatTableModule,
    MatSlideToggleModule,
    MatSnackBarModule,
    MatProgressSpinnerModule,
    MatCardModule,
    MatButtonModule,
    MatIconModule,
    MatPaginatorModule,
    MatFormFieldModule,
    MatInputModule,
    MatDialogModule,
    FormsModule
  ],
  templateUrl: './admin-users.component.html',
  styleUrls: ['./admin-users.component.scss']
})
export class AdminUsersComponent implements OnInit {
  private readonly admin = inject(AdminService);
  private readonly snackBar = inject(MatSnackBar);
  private readonly dialog = inject(MatDialog);

  readonly users = signal<AdminUser[]>([]);
  readonly loading = signal<boolean>(false);
  readonly totalElements = signal<number>(0);
  readonly pageIndex = signal<number>(0);
  readonly pageSize = signal<number>(10);
  readonly searchQuery = signal<string>('');

  readonly displayedColumns: string[] = ['email', 'name', 'role', 'enabled'];

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.admin.listUsers(this.pageIndex(), this.pageSize(), this.searchQuery() || undefined).subscribe({
      next: (data: PageResponse<AdminUser>) => {
        this.users.set(data.content);
        this.totalElements.set(data.totalElements);
        this.pageIndex.set(data.pageNumber);
        this.loading.set(false);
      },
      error: () => {
        this.snackBar.open('Failed to load users', 'Close', { duration: 3000 });
        this.loading.set(false);
      }
    });
  }

  enableDisable(id: string, enabled: boolean): void {
    const actionLabel = enabled ? 'enable' : 'disable';
    const ref = this.dialog.open(ConfirmDialogComponent, {
      data: {
        title: `${enabled ? 'Enable' : 'Disable'} User`,
        message: `Are you sure you want to ${actionLabel} this user account?`,
        confirmText: enabled ? 'Enable' : 'Disable',
        cancelText: 'Cancel'
      }
    });

    ref.afterClosed().subscribe((confirmed: boolean) => {
      if (!confirmed) {
        this.load();
        return;
      }
      this.admin.setUserEnabled(id, enabled).subscribe({
        next: () => {
          this.snackBar.open(`User ${enabled ? 'enabled' : 'disabled'}`, 'Close', { duration: 2000 });
          this.load();
        },
        error: () => {
          this.snackBar.open('Failed to update user', 'Close', { duration: 3000 });
          this.load();
        }
      });
    });
  }

  onSearch(): void {
    this.pageIndex.set(0);
    this.load();
  }

  onPageChange(event: PageEvent): void {
    this.pageIndex.set(event.pageIndex);
    this.pageSize.set(event.pageSize);
    this.load();
  }
}
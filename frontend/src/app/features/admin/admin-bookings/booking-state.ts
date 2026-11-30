import { inject, signal } from '@angular/core';
import { AdminService } from '../../../../core/services/admin.service';
import { AdminBooking, AdminDashboardResponse } from '../../../../models/admin-booking.model';
import { PageResponse } from '../../../../models/page-response.model';
import { MatSnackBar } from '@angular/material/snack-bar';
import { MatDialog } from '@angular/material/dialog';
import { ConfirmDialogComponent } from '../../../shared/components/confirm-dialog/confirm-dialog.component';

export const AdminBookingsState = {
  inject: inject,
  signal: signal,
  Service: AdminService,
  SnackBar: MatSnackBar,
  Dialog: MatDialog,
  ConfirmDialog: ConfirmDialogComponent
};
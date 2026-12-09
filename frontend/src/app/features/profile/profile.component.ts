import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatSnackBar, MatSnackBarModule } from '@angular/material/snack-bar';
import { finalize } from 'rxjs';
import { AuthService } from '../../core/services/auth.service';
import { ErrorMessageService } from '../../core/services/error-message.service';

@Component({
  selector: 'app-profile',
  standalone: true,
  imports: [
    ReactiveFormsModule,
    MatCardModule,
    MatFormFieldModule,
    MatInputModule,
    MatButtonModule,
    MatIconModule,
    MatProgressSpinnerModule,
    MatSnackBarModule
  ],
  templateUrl: './profile.component.html',
  styleUrl: './profile.component.scss'
})
export class ProfileComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  readonly authService = inject(AuthService);
  private readonly errorMessageService = inject(ErrorMessageService);
  private readonly snackBar = inject(MatSnackBar);

  readonly loadingProfile = signal(false);
  readonly savingProfile = signal(false);
  readonly savingPassword = signal(false);
  readonly profileError = signal<string | null>(null);
  readonly passwordError = signal<string | null>(null);
  readonly hideCurrentPassword = signal(true);
  readonly hideNewPassword = signal(true);

  readonly profileForm = this.fb.nonNullable.group({
    fullName: ['', [Validators.required, Validators.minLength(2), Validators.maxLength(120)]]
  });

  readonly passwordForm = this.fb.nonNullable.group({
    currentPassword: ['', [Validators.required]],
    newPassword: ['', [Validators.required, Validators.minLength(8), Validators.maxLength(100)]]
  });

  ngOnInit(): void {
    const cached = this.authService.currentUser();
    if (cached) {
      this.profileForm.patchValue({ fullName: cached.fullName });
    }

    this.loadingProfile.set(true);
    this.authService
      .fetchProfile()
      .pipe(finalize(() => this.loadingProfile.set(false)))
      .subscribe({
        next: (user) => {
          this.profileForm.patchValue({ fullName: user.fullName });
        },
        error: (err: unknown) => {
          const msg = this.errorMessageService.getMessage(err, 'Failed to load profile.');
          this.profileError.set(msg);
        }
      });
  }

  saveProfile(): void {
    if (this.profileForm.invalid || this.savingProfile()) {
      this.profileForm.markAllAsTouched();
      return;
    }

    this.savingProfile.set(true);
    this.profileError.set(null);

    this.authService
      .updateProfile(this.profileForm.getRawValue())
      .pipe(finalize(() => this.savingProfile.set(false)))
      .subscribe({
        next: (user) => {
          this.profileForm.patchValue({ fullName: user.fullName });
          this.snackBar.open('Profile updated.', 'Close', { duration: 3000 });
        },
        error: (err: unknown) => {
          const msg = this.errorMessageService.getMessage(err, 'Failed to update profile.');
          this.profileError.set(msg);
          this.snackBar.open(msg, 'Close', { duration: 4000 });
        }
      });
  }

  changePassword(): void {
    if (this.passwordForm.invalid || this.savingPassword()) {
      this.passwordForm.markAllAsTouched();
      return;
    }

    this.savingPassword.set(true);
    this.passwordError.set(null);

    this.authService
      .changePassword(this.passwordForm.getRawValue())
      .pipe(finalize(() => this.savingPassword.set(false)))
      .subscribe({
        next: () => {
          this.passwordForm.reset();
          this.snackBar.open('Password changed successfully.', 'Close', { duration: 3000 });
        },
        error: (err: unknown) => {
          const msg = this.errorMessageService.getMessage(err, 'Failed to change password.');
          this.passwordError.set(msg);
          this.snackBar.open(msg, 'Close', { duration: 4000 });
        }
      });
  }
}

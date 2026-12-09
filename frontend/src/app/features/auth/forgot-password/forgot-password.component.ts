import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatSelectModule } from '@angular/material/select';
import { MatSnackBar, MatSnackBarModule } from '@angular/material/snack-bar';
import { finalize } from 'rxjs';
import { AuthService } from '../../../core/services/auth.service';
import { ErrorMessageService } from '../../../core/services/error-message.service';

@Component({
  selector: 'app-forgot-password',
  standalone: true,
  imports: [
    ReactiveFormsModule,
    RouterLink,
    MatCardModule,
    MatFormFieldModule,
    MatInputModule,
    MatSelectModule,
    MatButtonModule,
    MatIconModule,
    MatProgressSpinnerModule,
    MatSnackBarModule
  ],
  templateUrl: './forgot-password.component.html',
  styleUrl: '../login/login.component.scss'
})
export class ForgotPasswordComponent {
  private readonly fb = inject(FormBuilder);
  private readonly authService = inject(AuthService);
  private readonly errorMessageService = inject(ErrorMessageService);
  private readonly snackBar = inject(MatSnackBar);
  private readonly router = inject(Router);

  readonly loading = signal(false);
  readonly errorMessage = signal<string | null>(null);
  readonly hidePassword = signal(true);
  readonly questions = signal<string[]>([]);
  readonly verifiedEmail = signal<string>('');
  readonly resetToken = signal<string | null>(null);

  readonly emailForm = this.fb.nonNullable.group({
    email: ['', [Validators.required, Validators.email, Validators.maxLength(255)]]
  });

  readonly verifyForm = this.fb.nonNullable.group({
    securityQuestion: ['', [Validators.required]],
    securityAnswer: ['', [Validators.required, Validators.minLength(2), Validators.maxLength(120)]]
  });

  readonly passwordForm = this.fb.nonNullable.group({
    newPassword: ['', [Validators.required, Validators.minLength(8), Validators.maxLength(100)]]
  });

  lookupQuestion(): void {
    if (this.emailForm.invalid || this.loading()) {
      this.emailForm.markAllAsTouched();
      return;
    }

    this.loading.set(true);
    this.errorMessage.set(null);

    this.authService
      .getSecurityQuestion(this.emailForm.getRawValue())
      .pipe(finalize(() => this.loading.set(false)))
      .subscribe({
        next: (resp) => {
          this.verifiedEmail.set(resp.email);
          this.questions.set(resp.securityQuestions);
          this.verifyForm.controls.securityQuestion.setValue(resp.securityQuestions[0] ?? '');
        },
        error: (err: unknown) => {
          const msg = this.errorMessageService.getMessage(err, 'Could not load security questions.');
          this.errorMessage.set(msg);
          this.snackBar.open(msg, 'Close', { duration: 5000 });
        }
      });
  }

  verifyAnswer(): void {
    if (this.verifyForm.invalid || this.loading()) {
      this.verifyForm.markAllAsTouched();
      return;
    }

    this.loading.set(true);
    this.errorMessage.set(null);

    const { securityQuestion, securityAnswer } = this.verifyForm.getRawValue();
    this.authService
      .verifySecurityAnswer({
        email: this.verifiedEmail(),
        securityQuestion,
        securityAnswer
      })
      .pipe(finalize(() => this.loading.set(false)))
      .subscribe({
        next: (resp) => {
          this.resetToken.set(resp.resetToken);
          this.snackBar.open('Verified! Set your new password within 15 minutes.', 'Close', { duration: 4000 });
        },
        error: (err: unknown) => {
          const msg = this.errorMessageService.getMessage(err, 'Verification failed.');
          this.errorMessage.set(msg);
          this.snackBar.open(msg, 'Close', { duration: 5000 });
        }
      });
  }

  submitReset(): void {
    if (this.passwordForm.invalid || this.loading() || !this.resetToken()) {
      this.passwordForm.markAllAsTouched();
      return;
    }

    this.loading.set(true);
    this.errorMessage.set(null);

    this.authService
      .resetPassword({
        email: this.verifiedEmail(),
        resetToken: this.resetToken()!,
        newPassword: this.passwordForm.controls.newPassword.value
      })
      .pipe(finalize(() => this.loading.set(false)))
      .subscribe({
        next: () => {
          this.snackBar.open('Password reset! Please sign in with your new password.', 'Close', { duration: 4000 });
          void this.router.navigate(['/login']);
        },
        error: (err: unknown) => {
          const msg = this.errorMessageService.getMessage(err, 'Password reset failed.');
          this.errorMessage.set(msg);
          this.snackBar.open(msg, 'Close', { duration: 5000 });
        }
      });
  }

  backToEmail(): void {
    this.questions.set([]);
    this.resetToken.set(null);
    this.errorMessage.set(null);
    this.verifyForm.reset();
    this.passwordForm.reset();
  }
}

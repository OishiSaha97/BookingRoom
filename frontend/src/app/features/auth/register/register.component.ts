import { Component, inject, signal } from '@angular/core';
import { AbstractControl, FormArray, FormBuilder, FormGroup, ReactiveFormsModule, ValidationErrors, Validators } from '@angular/forms';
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
import { SECURITY_QUESTIONS } from '../../../core/models/auth.model';
import { AuthService } from '../../../core/services/auth.service';
import { ErrorMessageService } from '../../../core/services/error-message.service';

export const CUSTOM_QUESTION_VALUE = '__CUSTOM__';

@Component({
  selector: 'app-register',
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
  templateUrl: './register.component.html',
  styleUrl: './register.component.scss'
})
export class RegisterComponent {
  private readonly fb = inject(FormBuilder);
  private readonly authService = inject(AuthService);
  private readonly errorMessageService = inject(ErrorMessageService);
  private readonly snackBar = inject(MatSnackBar);
  private readonly router = inject(Router);

  readonly securityQuestions = SECURITY_QUESTIONS;
  readonly customOption = CUSTOM_QUESTION_VALUE;
  readonly loading = signal(false);
  readonly errorMessage = signal<string | null>(null);
  readonly hidePassword = signal(true);
  readonly hideConfirmPassword = signal(true);

  readonly form = this.fb.nonNullable.group(
    {
      fullName: ['', [Validators.required, Validators.minLength(2), Validators.maxLength(120)]],
      email: ['', [Validators.required, Validators.email, Validators.maxLength(255)]],
      password: ['', [Validators.required, Validators.minLength(8), Validators.maxLength(100)]],
      confirmPassword: ['', [Validators.required]],
      securityQuestions: this.fb.array([this.createQuestionGroup(), this.createQuestionGroup()])
    },
    { validators: [RegisterComponent.passwordsMatchValidator] }
  );

  private static passwordsMatchValidator(control: AbstractControl): ValidationErrors | null {
    const password = control.get('password')?.value;
    const confirmControl = control.get('confirmPassword');
    if (!confirmControl) {
      return null;
    }
    if (confirmControl.value && password !== confirmControl.value) {
      confirmControl.setErrors({ ...(confirmControl.errors ?? {}), passwordMismatch: true });
      return { passwordMismatch: true };
    }
    if (confirmControl.hasError('passwordMismatch')) {
      const { passwordMismatch: _, ...rest } = confirmControl.errors ?? {};
      confirmControl.setErrors(Object.keys(rest).length ? rest : null);
    }
    return null;
  }

  get questionsArray(): FormArray<FormGroup> {
    return this.form.controls.securityQuestions as unknown as FormArray<FormGroup>;
  }

  private createQuestionGroup(): FormGroup {
    return this.fb.nonNullable.group({
      selectedQuestion: ['', [Validators.required]],
      customQuestion: [''],
      answer: ['', [Validators.required, Validators.minLength(2), Validators.maxLength(120)]]
    });
  }

  onQuestionSelect(index: number): void {
    const group = this.questionsArray.at(index);
    const customCtrl = group.get('customQuestion');
    if (group.get('selectedQuestion')?.value === CUSTOM_QUESTION_VALUE) {
      customCtrl?.setValidators([Validators.required, Validators.minLength(5), Validators.maxLength(255)]);
    } else {
      customCtrl?.clearValidators();
      customCtrl?.setValue('');
    }
    customCtrl?.updateValueAndValidity();
  }

  addQuestion(): void {
    if (this.questionsArray.length < 5) {
      this.questionsArray.push(this.createQuestionGroup());
    }
  }

  removeQuestion(index: number): void {
    if (this.questionsArray.length > 2) {
      this.questionsArray.removeAt(index);
    }
  }

  submit(): void {
    if (this.form.invalid || this.loading()) {
      this.form.markAllAsTouched();
      return;
    }

    const mappedQuestions = this.questionsArray.controls.map((group) => {
      const selected = String(group.get('selectedQuestion')?.value ?? '');
      const question = selected === CUSTOM_QUESTION_VALUE
        ? String(group.get('customQuestion')?.value ?? '').trim()
        : selected;
      const answer = String(group.get('answer')?.value ?? '').trim();
      return { question, answer };
    });

    const uniqueKeys = new Set(mappedQuestions.map((q) => q.question.toLowerCase()));
    if (uniqueKeys.size !== mappedQuestions.length) {
      this.errorMessage.set('Please select distinct security questions.');
      return;
    }

    this.loading.set(true);
    this.errorMessage.set(null);

    const { fullName, email, password } = this.form.getRawValue();
    this.authService
      .register({ fullName, email, password, securityQuestions: mappedQuestions })
      .pipe(finalize(() => this.loading.set(false)))
      .subscribe({
        next: () => {
          this.snackBar.open('Account created! Please sign in.', 'Close', { duration: 4000 });
          void this.router.navigate(['/login']);
        },
        error: (err: unknown) => {
          const fieldErrors = this.errorMessageService.getFieldErrors(err);
          for (const item of fieldErrors) {
            const control = this.form.get(item.field);
            if (control) {
              control.setErrors({ server: item.message });
              control.markAsTouched();
            }
          }
          const msg = this.errorMessageService.getMessage(err, 'Registration failed.');
          this.errorMessage.set(msg);
          this.snackBar.open(msg, 'Close', { duration: 4000 });
        }
      });
  }
}

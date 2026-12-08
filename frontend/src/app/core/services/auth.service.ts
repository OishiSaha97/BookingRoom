import { HttpClient } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { Observable, tap } from 'rxjs';
import { environment } from '../../../environments/environment';
import {
  AuthResponse,
  ChangePasswordRequest,
  ForgotPasswordQuestionRequest,
  LoginRequest,
  RegisterRequest,
  ResetPasswordRequest,
  ResetTokenResponse,
  Role,
  SecurityQuestionResponse,
  UpdateProfileRequest,
  User,
  VerifySecurityAnswerRequest
} from '../models/auth.model';

const TOKEN_STORAGE_KEY = 'campusbook_token';
const USER_STORAGE_KEY = 'campusbook_user';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly router = inject(Router);
  private readonly apiUrl = environment.apiUrl;

  private readonly userSignal = signal<User | null>(this.loadStoredUser());
  private readonly tokenSignal = signal<string | null>(this.loadStoredToken());

  readonly currentUser = this.userSignal.asReadonly();
  readonly isAuthenticated = computed(() => Boolean(this.tokenSignal()));
  readonly isAdmin = computed(() => this.userSignal()?.role === 'ADMIN');

  register(payload: RegisterRequest): Observable<User> {
    return this.http.post<User>(`${this.apiUrl}/auth/register`, payload);
  }

  login(payload: LoginRequest): Observable<AuthResponse> {
    return this.http.post<AuthResponse>(`${this.apiUrl}/auth/login`, payload).pipe(
      tap((response) => {
        this.setSession(response.accessToken, response.user);
      })
    );
  }

  fetchProfile(): Observable<User> {
    return this.http.get<User>(`${this.apiUrl}/users/me`).pipe(
      tap((user) => {
        this.updateStoredUser(user);
      })
    );
  }

  updateProfile(payload: UpdateProfileRequest): Observable<User> {
    return this.http.put<User>(`${this.apiUrl}/users/me`, payload).pipe(
      tap((user) => {
        this.updateStoredUser(user);
      })
    );
  }

  changePassword(payload: ChangePasswordRequest): Observable<void> {
    return this.http.put<void>(`${this.apiUrl}/users/me/password`, payload);
  }

  getSecurityQuestion(payload: ForgotPasswordQuestionRequest): Observable<SecurityQuestionResponse> {
    return this.http.post<SecurityQuestionResponse>(`${this.apiUrl}/auth/forgot-password/question`, payload);
  }

  verifySecurityAnswer(payload: VerifySecurityAnswerRequest): Observable<ResetTokenResponse> {
    return this.http.post<ResetTokenResponse>(`${this.apiUrl}/auth/forgot-password/verify`, payload);
  }

  resetPassword(payload: ResetPasswordRequest): Observable<void> {
    return this.http.post<void>(`${this.apiUrl}/auth/forgot-password/reset`, payload);
  }

  getToken(): string | null {
    return this.tokenSignal();
  }

  hasRole(role: Role): boolean {
    return this.userSignal()?.role === role;
  }

  clearSession(): void {
    localStorage.removeItem(TOKEN_STORAGE_KEY);
    localStorage.removeItem(USER_STORAGE_KEY);
    this.tokenSignal.set(null);
    this.userSignal.set(null);
  }

  logout(): void {
    this.clearSession();
    void this.router.navigate(['/login']);
  }

  private setSession(token: string, user: User): void {
    localStorage.setItem(TOKEN_STORAGE_KEY, token);
    localStorage.setItem(USER_STORAGE_KEY, JSON.stringify(user));
    this.tokenSignal.set(token);
    this.userSignal.set(user);
  }

  private updateStoredUser(user: User): void {
    localStorage.setItem(USER_STORAGE_KEY, JSON.stringify(user));
    this.userSignal.set(user);
  }

  private loadStoredToken(): string | null {
    return localStorage.getItem(TOKEN_STORAGE_KEY);
  }

  private loadStoredUser(): User | null {
    const raw = localStorage.getItem(USER_STORAGE_KEY);
    if (!raw) {
      return null;
    }
    try {
      return JSON.parse(raw) as User;
    } catch {
      localStorage.removeItem(USER_STORAGE_KEY);
      return null;
    }
  }
}

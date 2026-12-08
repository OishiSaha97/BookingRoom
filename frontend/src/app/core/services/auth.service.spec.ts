import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';
import { AuthResponse, User } from '../models/auth.model';
import { AuthService } from './auth.service';

describe('AuthService', () => {
  let service: AuthService;
  let httpMock: HttpTestingController;
  let routerSpy: jasmine.SpyObj<Router>;

  const sampleUser: User = {
    id: '6738a1b2c3d4e5f60708090a',
    email: 'user1@test.com',
    fullName: 'Oishi Rahman',
    role: 'USER',
    enabled: true,
    createdAt: '2026-11-16T10:00:00'
  };

  beforeEach(() => {
    localStorage.clear();
    routerSpy = jasmine.createSpyObj<Router>('Router', ['navigate']);
    routerSpy.navigate.and.returnValue(Promise.resolve(true));

    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: Router, useValue: routerSpy }
      ]
    });

    service = TestBed.inject(AuthService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
    localStorage.clear();
  });

  it('should store token and user in localStorage on login', () => {
    const authResponse: AuthResponse = {
      accessToken: 'jwt-abc-123',
      tokenType: 'Bearer',
      expiresInSeconds: 7200,
      user: sampleUser
    };

    service.login({ email: 'user1@test.com', password: 'Password123!' }).subscribe((res) => {
      expect(res.accessToken).toBe('jwt-abc-123');
    });

    const req = httpMock.expectOne('/api/auth/login');
    expect(req.request.method).toBe('POST');
    req.flush(authResponse);

    expect(service.isAuthenticated()).toBeTrue();
    expect(service.getToken()).toBe('jwt-abc-123');
    expect(service.currentUser()?.email).toBe('user1@test.com');
    expect(localStorage.getItem('campusbook_token')).toBe('jwt-abc-123');
  });

  it('should clear session and navigate to /login on logout', () => {
    localStorage.setItem('campusbook_token', 'jwt-abc-123');
    localStorage.setItem('campusbook_user', JSON.stringify(sampleUser));

    service.logout();

    expect(service.isAuthenticated()).toBeFalse();
    expect(service.getToken()).toBeNull();
    expect(localStorage.getItem('campusbook_token')).toBeNull();
    expect(routerSpy.navigate).toHaveBeenCalledWith(['/login']);
  });

  it('should update stored user on updateProfile', () => {
    const updatedUser: User = { ...sampleUser, fullName: 'Updated Name' };

    service.updateProfile({ fullName: 'Updated Name' }).subscribe((user) => {
      expect(user.fullName).toBe('Updated Name');
    });

    const req = httpMock.expectOne('/api/users/me');
    expect(req.request.method).toBe('PUT');
    req.flush(updatedUser);

    expect(service.currentUser()?.fullName).toBe('Updated Name');
  });

  it('should fetch security questions, verify answer, and reset password', () => {
    service.getSecurityQuestion({ email: 'user@test.com' }).subscribe((res) => {
      expect(res.securityQuestions.length).toBe(2);
    });
    const qReq = httpMock.expectOne('/api/auth/forgot-password/question');
    expect(qReq.request.method).toBe('POST');
    qReq.flush({ email: 'user@test.com', securityQuestions: ['Q1', 'Q2'] });

    service.verifySecurityAnswer({ email: 'user@test.com', securityQuestion: 'Q1', securityAnswer: 'Ans1' }).subscribe((res) => {
      expect(res.resetToken).toBe('token-123');
    });
    const vReq = httpMock.expectOne('/api/auth/forgot-password/verify');
    expect(vReq.request.method).toBe('POST');
    vReq.flush({ email: 'user@test.com', resetToken: 'token-123', expiresInMinutes: 15 });

    service.resetPassword({ email: 'user@test.com', resetToken: 'token-123', newPassword: 'NewPass123!' }).subscribe();
    const rReq = httpMock.expectOne('/api/auth/forgot-password/reset');
    expect(rReq.request.method).toBe('POST');
    expect(rReq.request.body).toEqual({ email: 'user@test.com', resetToken: 'token-123', newPassword: 'NewPass123!' });
    rReq.flush(null);
  });
});

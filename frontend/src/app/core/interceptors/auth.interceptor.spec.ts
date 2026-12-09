import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';
import { AuthService } from '../services/auth.service';
import { authInterceptor } from './auth.interceptor';

describe('authInterceptor', () => {
  let http: HttpClient;
  let httpMock: HttpTestingController;
  let authServiceSpy: jasmine.SpyObj<AuthService>;
  let routerSpy: jasmine.SpyObj<Router>;

  beforeEach(() => {
    authServiceSpy = jasmine.createSpyObj<AuthService>('AuthService', ['getToken', 'clearSession']);
    routerSpy = jasmine.createSpyObj<Router>('Router', ['navigate']);
    routerSpy.navigate.and.returnValue(Promise.resolve(true));

    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([authInterceptor])),
        provideHttpClientTesting(),
        { provide: AuthService, useValue: authServiceSpy },
        { provide: Router, useValue: routerSpy }
      ]
    });

    http = TestBed.inject(HttpClient);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
  });

  it('should attach Authorization header for API requests when token exists', () => {
    authServiceSpy.getToken.and.returnValue('test-jwt-token');

    http.get('/api/users/me').subscribe();

    const req = httpMock.expectOne('/api/users/me');
    expect(req.request.headers.get('Authorization')).toBe('Bearer test-jwt-token');
    req.flush({});
  });

  it('should not attach Authorization header to /api/auth/login', () => {
    authServiceSpy.getToken.and.returnValue('test-jwt-token');

    http.post('/api/auth/login', {}).subscribe();

    const req = httpMock.expectOne('/api/auth/login');
    expect(req.request.headers.has('Authorization')).toBeFalse();
    req.flush({});
  });

  it('should clear session and redirect to /login on 401 from protected endpoint', () => {
    authServiceSpy.getToken.and.returnValue('expired-token');

    http.get('/api/users/me').subscribe({
      error: () => {
        // expected
      }
    });

    const req = httpMock.expectOne('/api/users/me');
    req.flush({ error: 'INVALID_TOKEN' }, { status: 401, statusText: 'Unauthorized' });

    expect(authServiceSpy.clearSession).toHaveBeenCalled();
    expect(routerSpy.navigate).toHaveBeenCalledWith(['/login']);
  });

  it('should not redirect on 401 from /api/auth/login', () => {
    authServiceSpy.getToken.and.returnValue(null);

    http.post('/api/auth/login', {}).subscribe({
      error: () => {
        // expected
      }
    });

    const req = httpMock.expectOne('/api/auth/login');
    req.flush({ error: 'INVALID_CREDENTIALS' }, { status: 401, statusText: 'Unauthorized' });

    expect(authServiceSpy.clearSession).not.toHaveBeenCalled();
    expect(routerSpy.navigate).not.toHaveBeenCalled();
  });

  it('should not redirect on 401 from /api/auth/forgot-password/verify', () => {
    authServiceSpy.getToken.and.returnValue(null);

    http.post('/api/auth/forgot-password/verify', {}).subscribe({
      error: () => {
        // expected
      }
    });

    const req = httpMock.expectOne('/api/auth/forgot-password/verify');
    req.flush({ error: 'INVALID_SECURITY_ANSWER' }, { status: 401, statusText: 'Unauthorized' });

    expect(authServiceSpy.clearSession).not.toHaveBeenCalled();
    expect(routerSpy.navigate).not.toHaveBeenCalled();
  });
});

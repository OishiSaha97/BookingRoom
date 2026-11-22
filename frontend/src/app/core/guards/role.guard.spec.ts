import { TestBed } from '@angular/core/testing';
import { ActivatedRouteSnapshot, Router, RouterStateSnapshot, UrlTree, provideRouter } from '@angular/router';
import { Role } from '../models/auth.model';
import { AuthService } from '../services/auth.service';
import { roleGuard } from './role.guard';

describe('roleGuard', () => {
  let router: Router;
  let isAuth: boolean;
  let currentRole: Role;

  beforeEach(() => {
    isAuth = true;
    currentRole = 'USER';
    TestBed.configureTestingModule({
      providers: [
        provideRouter([]),
        {
          provide: AuthService,
          useValue: {
            isAuthenticated: () => isAuth,
            hasRole: (role: Role) => currentRole === role
          }
        }
      ]
    });
    router = TestBed.inject(Router);
  });

  it('should allow ADMIN to access ADMIN-protected route', () => {
    currentRole = 'ADMIN';
    const guard = roleGuard('ADMIN');
    const result = TestBed.runInInjectionContext(() =>
      guard({} as ActivatedRouteSnapshot, {} as RouterStateSnapshot)
    );
    expect(result).toBeTrue();
  });

  it('should redirect USER to /forbidden on ADMIN-protected route', () => {
    currentRole = 'USER';
    const guard = roleGuard('ADMIN');
    const result = TestBed.runInInjectionContext(() =>
      guard({} as ActivatedRouteSnapshot, {} as RouterStateSnapshot)
    );
    expect(result instanceof UrlTree).toBeTrue();
    expect(router.serializeUrl(result as UrlTree)).toBe('/forbidden');
  });

  it('should redirect unauthenticated visitor to /login', () => {
    isAuth = false;
    const guard = roleGuard('ADMIN');
    const result = TestBed.runInInjectionContext(() =>
      guard({} as ActivatedRouteSnapshot, {} as RouterStateSnapshot)
    );
    expect(result instanceof UrlTree).toBeTrue();
    expect(router.serializeUrl(result as UrlTree)).toBe('/login');
  });
});

import { TestBed } from '@angular/core/testing';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideHttpClient } from '@angular/common/http';
import { AdminService } from './admin.service';

describe('AdminService', () => {
  let service: AdminService;
  let httpTesting: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()]
    });
    service = TestBed.inject(AdminService);
    httpTesting = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpTesting.verify();
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });

  it('should approve and reject bookings via PATCH', () => {
    service.approveBooking('b-1').subscribe();
    const approveReq = httpTesting.expectOne('/api/admin/bookings/b-1/approve');
    expect(approveReq.request.method).toBe('PATCH');
    approveReq.flush({});

    service.rejectBooking('b-2', 'Room closed').subscribe();
    const rejectReq = httpTesting.expectOne('/api/admin/bookings/b-2/reject');
    expect(rejectReq.request.method).toBe('PATCH');
    expect(rejectReq.request.body).toEqual({ comment: 'Room closed' });
    rejectReq.flush({});
  });

  it('should toggle user enabled status via PATCH', () => {
    service.setUserEnabled('u-1', false).subscribe();
    const req = httpTesting.expectOne('/api/admin/users/u-1/enabled');
    expect(req.request.method).toBe('PATCH');
    expect(req.request.body).toEqual({ enabled: false });
    req.flush({});
  });
});

import { TestBed } from '@angular/core/testing';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideHttpClient } from '@angular/common/http';
import { BookingService } from './booking.service';
import { environment } from '../../../environments/environment';

describe('BookingService', () => {
  let service: BookingService;
  let httpTesting: HttpTestingController;
  const apiUrl = `${environment.apiUrl}`;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()]
    });
    service = TestBed.inject(BookingService);
    httpTesting = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpTesting.verify();
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });

  it('should fetch my bookings with pagination and optional status', () => {
    service.getMyBookings(0, 10, 'PENDING').subscribe();
    const req = httpTesting.expectOne(`${apiUrl}/bookings/my?page=0&size=10&status=PENDING`);
    expect(req.request.method).toBe('GET');
    req.flush({ content: [], pageNumber: 0, pageSize: 10, totalElements: 0, totalPages: 0, first: true, last: true });
  });

  it('should cancel a booking via PATCH', () => {
    service.cancelBooking('b-1').subscribe();
    const req = httpTesting.expectOne(`${apiUrl}/bookings/b-1/cancel`);
    expect(req.request.method).toBe('PATCH');
    req.flush(null);
  });
});

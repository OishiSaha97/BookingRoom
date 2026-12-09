import { TestBed } from '@angular/core/testing';
import { NoopAnimationsModule } from '@angular/platform-browser/animations';
import { provideRouter } from '@angular/router';
import { of } from 'rxjs';
import { MyBookingsComponent } from './my-bookings.component';
import { BookingService } from '../../../core/services/booking.service';

describe('MyBookingsComponent', () => {
  it('should load my bookings on init', () => {
    const bookingServiceSpy = jasmine.createSpyObj<BookingService>('BookingService', [
      'getMyBookings',
      'cancelBooking'
    ]);
    bookingServiceSpy.getMyBookings.and.returnValue(
      of({ content: [], pageNumber: 0, pageSize: 10, totalElements: 0, totalPages: 0, first: true, last: true })
    );

    TestBed.configureTestingModule({
      imports: [MyBookingsComponent, NoopAnimationsModule],
      providers: [provideRouter([]), { provide: BookingService, useValue: bookingServiceSpy }]
    });

    const fixture = TestBed.createComponent(MyBookingsComponent);
    fixture.detectChanges();

    expect(fixture.componentInstance).toBeTruthy();
    expect(bookingServiceSpy.getMyBookings).toHaveBeenCalledWith(0, 10, undefined);
  });
});

import { TestBed } from '@angular/core/testing';
import { NoopAnimationsModule } from '@angular/platform-browser/animations';
import { of } from 'rxjs';
import { AdminBookingsComponent } from './admin-bookings.component';
import { AdminService } from '../../../core/services/admin.service';

describe('AdminBookingsComponent', () => {
  it('should load bookings on init', () => {
    const adminServiceSpy = jasmine.createSpyObj<AdminService>('AdminService', [
      'getBookings',
      'approveBooking',
      'rejectBooking'
    ]);
    adminServiceSpy.getBookings.and.returnValue(
      of({ content: [], pageNumber: 0, pageSize: 10, totalElements: 0, totalPages: 0, first: true, last: true })
    );

    TestBed.configureTestingModule({
      imports: [AdminBookingsComponent, NoopAnimationsModule],
      providers: [{ provide: AdminService, useValue: adminServiceSpy }]
    });

    const fixture = TestBed.createComponent(AdminBookingsComponent);
    fixture.detectChanges();

    expect(fixture.componentInstance).toBeTruthy();
    expect(adminServiceSpy.getBookings).toHaveBeenCalled();
  });
});

import { TestBed } from '@angular/core/testing';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideHttpClient } from '@angular/common/http';
import { RoomService } from './room.service';
import { PageResponse, Room, RoomRequest } from '../models/room.model';
import { environment } from '../../../environments/environment';

describe('RoomService', () => {
  let service: RoomService;
  let httpTesting: HttpTestingController;
  const baseUrl = `${environment.apiUrl}/rooms`;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting()
      ]
    });
    service = TestBed.inject(RoomService);
    httpTesting = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpTesting.verify();
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });

  it('should query rooms with params', () => {
    const mockPage: PageResponse<Room> = {
      content: [],
      pageNumber: 0,
      pageSize: 10,
      totalElements: 0,
      totalPages: 0,
      first: true,
      last: true
    };

    service.listRooms({ q: 'lab', type: 'LAB', page: 0, size: 10 }).subscribe((res) => {
      expect(res.content.length).toBe(0);
    });

    const req = httpTesting.expectOne((r) => r.url === baseUrl && r.params.get('q') === 'lab');
    expect(req.request.method).toBe('GET');
    req.flush(mockPage);
  });

  it('should create room via POST', () => {
    const request: RoomRequest = {
      name: 'Lab 1',
      building: 'Engineering',
      floor: '1',
      type: 'LAB',
      capacity: 25,
      equipment: 'WiFi',
      description: 'Desc',
      requiresApproval: false
    };

    const mockResponse: Room = {
      id: 'r1',
      ...request,
      active: true,
      hasPhoto: false
    };

    service.createRoom(request).subscribe((room) => {
      expect(room.id).toBe('r1');
      expect(room.name).toBe('Lab 1');
    });

    const req = httpTesting.expectOne(baseUrl);
    expect(req.request.method).toBe('POST');
    req.flush(mockResponse);
  });

  it('should get room details by ID', () => {
    service.getRoom('r1').subscribe((room) => {
      expect(room.id).toBe('r1');
    });

    const req = httpTesting.expectOne(`${baseUrl}/r1`);
    expect(req.request.method).toBe('GET');
    req.flush({ id: 'r1', name: 'Room 1', building: 'Hall', type: 'LECTURE_ROOM', capacity: 50, active: true, requiresApproval: false, hasPhoto: false });
  });

  it('should toggle active state via PATCH', () => {
    service.setActive('r1', false).subscribe((room) => {
      expect(room.active).toBeFalse();
    });

    const req = httpTesting.expectOne(`${baseUrl}/r1/active`);
    expect(req.request.method).toBe('PATCH');
    expect(req.request.body).toEqual({ active: false });
    req.flush({ id: 'r1', name: 'Room 1', building: 'Hall', type: 'LECTURE_ROOM', capacity: 50, active: false, requiresApproval: false, hasPhoto: false });
  });

  it('should delete room via DELETE', () => {
    service.deleteRoom('r1').subscribe();
    const req = httpTesting.expectOne(`${baseUrl}/r1`);
    expect(req.request.method).toBe('DELETE');
    req.flush(null);
  });
});

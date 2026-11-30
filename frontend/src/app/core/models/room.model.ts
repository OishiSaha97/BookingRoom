export type RoomType = 'LECTURE_ROOM' | 'LAB' | 'MEETING_ROOM' | 'STUDY_ROOM';

export interface Room {
  id: string;
  name: string;
  building: string;
  floor?: string | null;
  type: RoomType;
  capacity: number;
  equipment?: string | null;
  description?: string | null;
  requiresApproval: boolean;
  active: boolean;
  hasPhoto: boolean;
  photoUrl?: string | null;
  createdAt?: string;
}

export interface RoomRequest {
  name: string;
  building: string;
  floor?: string | null;
  type: RoomType;
  capacity: number;
  equipment?: string | null;
  description?: string | null;
  requiresApproval: boolean;
}

export interface RoomActiveRequest {
  active: boolean;
}

export interface PageResponse<T> {
  content: T[];
  pageNumber: number;
  pageSize: number;
  totalElements: number;
  totalPages: number;
  last: boolean;
  first: boolean;
}

export interface RoomFilterParams {
  page?: number;
  size?: number;
  sort?: string;
  q?: string;
  type?: RoomType | '';
  minCapacity?: number | null;
  equipment?: string;
  active?: boolean | null;
}

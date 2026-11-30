export interface AdminUser {
  id: string;
  email: string;
  fullName: string;
  role: 'USER' | 'ADMIN';
  enabled: boolean;
}

export interface UserEnabledRequest {
  enabled: boolean;
}
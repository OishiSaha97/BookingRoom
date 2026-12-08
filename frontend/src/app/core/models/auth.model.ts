export type Role = 'USER' | 'ADMIN';

export interface User {
  id: string;
  email: string;
  fullName: string;
  role: Role;
  enabled: boolean;
  createdAt: string;
}

export interface SecurityQuestionItem {
  question: string;
  answer: string;
}

export interface RegisterRequest {
  email: string;
  fullName: string;
  password: string;
  securityQuestions?: SecurityQuestionItem[];
}

export interface ForgotPasswordQuestionRequest {
  email: string;
}

export interface SecurityQuestionResponse {
  email: string;
  securityQuestions: string[];
}

export interface VerifySecurityAnswerRequest {
  email: string;
  securityQuestion: string;
  securityAnswer: string;
}

export interface ResetTokenResponse {
  email: string;
  resetToken: string;
  expiresInMinutes: number;
}

export interface ResetPasswordRequest {
  email: string;
  resetToken: string;
  newPassword: string;
}

export interface LoginRequest {
  email: string;
  password: string;
}

export interface AuthResponse {
  accessToken: string;
  tokenType: string;
  expiresInSeconds: number;
  user: User;
}

export interface UpdateProfileRequest {
  fullName: string;
}

export interface ChangePasswordRequest {
  currentPassword: string;
  newPassword: string;
}

export const SECURITY_QUESTIONS: readonly string[] = [
  'What was the name of your first school teacher?',
  'What was your childhood nickname?',
  'What was the name of your first pet?',
  'What street did you live on in third grade?',
  'What was the first movie you saw in a cinema?',
  'What was your favorite toy as a child?',
  'What was the name of your best friend in primary school?',
  'What was the first song you learned by heart?',
  'What was your first mobile phone model?',
  'What is the name of the first place you traveled to outside your city?',
  'What was your favorite food as a child?',
  'What was the name of your first boss?',
  'What was the first game you ever played?',
  'What was the name of the first book you remember reading?',
  "What was your grandmother's favorite dish?",
  'What was your dream job as a child?',
  'What was the name of your childhood neighbor?',
  'What was the first thing you bought with your own money?',
  'What was the first website you remember using?',
  'What is the name of the street where you first learned to ride a bike?'
];

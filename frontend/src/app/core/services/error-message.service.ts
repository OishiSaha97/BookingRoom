import { HttpErrorResponse } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { ApiError, FieldErrorItem } from '../models/api-error.model';

const ERROR_CODE_MESSAGES: Readonly<Record<string, string>> = {
  EMAIL_ALREADY_EXISTS: 'An account with this email already exists.',
  INVALID_CREDENTIALS: 'Invalid email or password.',
  ACCOUNT_DISABLED: 'Your account has been disabled. Please contact an administrator.',
  INVALID_CURRENT_PASSWORD: 'Your current password is incorrect.',
  INVALID_SECURITY_ANSWER: 'Incorrect security answer. Please try again.',
  SECURITY_QUESTION_NOT_SET: 'No security questions are configured for this account.',
  TOO_MANY_RESET_ATTEMPTS: 'Too many failed attempts within 5 minutes. Password reset is locked for 1 hour.',
  INVALID_RESET_TOKEN: 'Your reset token is invalid or expired. Please verify your security question again.',
  VALIDATION_ERROR: 'Please fix the highlighted form errors.',
  UNAUTHORIZED: 'Please sign in to continue.',
  INVALID_TOKEN: 'Your session has expired. Please sign in again.',
  ACCESS_DENIED: 'You do not have permission to perform this action.',
  NOT_FOUND: 'The requested resource was not found.',
  ROOM_NOT_FOUND: 'The requested room was not found or is currently inactive.',
  ROOM_ALREADY_EXISTS: 'A room with this name and building already exists.',
  ROOM_PHOTO_NOT_FOUND: 'No photo found for this room.',
  FILE_TOO_LARGE: 'File exceeds the maximum size limit of 2 MB.',
  INVALID_FILE_TYPE: 'Invalid file type. Please upload a PNG, JPG, or WEBP image.',
  INVALID_SORT_FIELD: 'Invalid sort field selected.',
  INTERNAL_ERROR: 'Something went wrong on the server. Please try again.'
};

@Injectable({ providedIn: 'root' })
export class ErrorMessageService {
  resolve(error: unknown, fallback = 'An unexpected error occurred.'): string {
    return this.getMessage(error, fallback);
  }

  getMessage(error: unknown, fallback = 'An unexpected error occurred.'): string {
    if (error instanceof HttpErrorResponse) {
      if (error.status === 0) {
        return 'Cannot reach the server. Please make sure the backend is running.';
      }
      const apiError = this.extractApiError(error);
      if (apiError) {
        return ERROR_CODE_MESSAGES[apiError.error] ?? apiError.message ?? fallback;
      }
    }
    return fallback;
  }

  getFieldErrors(error: unknown): FieldErrorItem[] {
    if (error instanceof HttpErrorResponse) {
      const apiError = this.extractApiError(error);
      if (apiError && Array.isArray(apiError.fieldErrors)) {
        return apiError.fieldErrors;
      }
    }
    return [];
  }

  private extractApiError(error: HttpErrorResponse): ApiError | null {
    const body = error.error as Partial<ApiError> | null;
    if (body && typeof body === 'object' && typeof body.error === 'string') {
      return {
        timestamp: body.timestamp ?? '',
        status: body.status ?? error.status,
        error: body.error,
        message: body.message ?? '',
        path: body.path ?? '',
        fieldErrors: Array.isArray(body.fieldErrors) ? body.fieldErrors : []
      };
    }
    return null;
  }
}

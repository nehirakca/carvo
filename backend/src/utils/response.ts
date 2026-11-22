import { Response } from 'express';

export interface ApiResponse<T = any> {
  success: boolean;
  message: string;
  data?: T;
}

export function sendSuccess<T>(res: Response, data: T, message = 'İşlem başarılı', statusCode = 200) {
  return res.status(statusCode).json({
    success: true,
    message,
    data,
  });
}

export function sendError(res: Response, message = 'Bir hata oluştu', statusCode = 400, data: any = null) {
  return res.status(statusCode).json({
    success: false,
    message,
    data,
  });
}

import axios, { AxiosError, InternalAxiosRequestConfig } from 'axios'
import type {
  ApiResponse,
  AuthResponse,
  LoginRequest,
  RegisterRequest,
  TimeSlot,
  CreateTimeSlotRequest,
  UpdateTimeSlotRequest,
  Reservation,
  CreateReservationRequest,
  UpdateReservationStatusRequest,
  PageResponse,
} from '@/types'

const API_BASE_URL = process.env.NEXT_PUBLIC_API_URL ?? 'http://localhost:8080/api'

export const apiClient = axios.create({
  baseURL: API_BASE_URL,
  headers: {
    'Content-Type': 'application/json',
  },
  timeout: 10000,
})

// 요청 인터셉터: JWT 토큰 자동 첨부
apiClient.interceptors.request.use(
  (config: InternalAxiosRequestConfig) => {
    if (typeof window !== 'undefined') {
      const token = localStorage.getItem('accessToken')
      if (token) {
        config.headers.Authorization = `Bearer ${token}`
      }
    }
    return config
  },
  (error) => Promise.reject(error)
)

// 응답 인터셉터: 401 시 토큰 갱신 처리
apiClient.interceptors.response.use(
  (response) => response,
  async (error: AxiosError) => {
    const originalRequest = error.config as InternalAxiosRequestConfig & {
      _retry?: boolean
    }

    if (error.response?.status === 401 && !originalRequest._retry) {
      originalRequest._retry = true

      const refreshToken = localStorage.getItem('refreshToken')
      if (refreshToken) {
        try {
          const { data } = await axios.post(`${API_BASE_URL}/auth/refresh`, {
            refreshToken,
          })
          const { accessToken, refreshToken: newRefreshToken } = data.data
          localStorage.setItem('accessToken', accessToken)
          localStorage.setItem('refreshToken', newRefreshToken)

          originalRequest.headers.Authorization = `Bearer ${accessToken}`
          return apiClient(originalRequest)
        } catch {
          // 리프레시 실패 시 로그아웃
          localStorage.removeItem('accessToken')
          localStorage.removeItem('refreshToken')
          localStorage.removeItem('user')
          window.location.href = '/login'
        }
      } else {
        window.location.href = '/login'
      }
    }

    return Promise.reject(error)
  }
)

// ===== Auth API =====
export const authApi = {
  register: (data: RegisterRequest) =>
    apiClient.post<ApiResponse<AuthResponse>>('/auth/register', data),

  login: (data: LoginRequest) =>
    apiClient.post<ApiResponse<AuthResponse>>('/auth/login', data),

  refresh: (refreshToken: string) =>
    apiClient.post<ApiResponse<AuthResponse>>('/auth/refresh', { refreshToken }),
}

// ===== TimeSlot API =====
export const timeSlotApi = {
  getSlots: (startDate: string, endDate: string) =>
    apiClient.get<ApiResponse<TimeSlot[]>>('/timeslots', { params: { startDate, endDate } }),

  getAvailableSlots: (startDate?: string, endDate?: string) =>
    apiClient.get<ApiResponse<TimeSlot[]>>('/timeslots/available', { params: { startDate, endDate } }),

  // 관리자 전용
  createSlot: (data: CreateTimeSlotRequest) =>
    apiClient.post<ApiResponse<TimeSlot>>('/admin/timeslots', data),

  updateSlot: (id: number, data: UpdateTimeSlotRequest) =>
    apiClient.put<ApiResponse<TimeSlot>>(`/admin/timeslots/${id}`, data),

  deleteSlot: (id: number) =>
    apiClient.delete<ApiResponse<null>>(`/admin/timeslots/${id}`),
}

// ===== Reservation API =====
export const reservationApi = {
  // 사용자
  create: (data: CreateReservationRequest) =>
    apiClient.post<ApiResponse<Reservation>>('/reservations', data),

  getMyReservations: (page = 0, size = 10) =>
    apiClient.get<ApiResponse<PageResponse<Reservation>>>('/reservations/my', { params: { page, size } }),

  cancel: (id: number) =>
    apiClient.patch<ApiResponse<Reservation>>(`/reservations/${id}/cancel`),

  // 관리자
  getAllReservations: () =>
    apiClient.get<ApiResponse<Reservation[]>>('/admin/reservations'),

  getCalendarReservations: (startDate: string, endDate: string) =>
    apiClient.get<ApiResponse<Reservation[]>>('/admin/reservations/calendar', { params: { startDate, endDate } }),

  updateStatus: (id: number, data: UpdateReservationStatusRequest) =>
    apiClient.patch<ApiResponse<Reservation>>(`/admin/reservations/${id}/status`, data),
}

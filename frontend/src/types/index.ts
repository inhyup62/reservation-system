// ===== API 응답 공통 타입 =====
export interface ApiResponse<T> {
  success: boolean
  message: string
  data: T
}

export interface PageResponse<T> {
  content: T[]
  totalElements: number
  totalPages: number
  size: number
  number: number
  first: boolean
  last: boolean
}

// ===== 인증 타입 =====
export interface UserInfo {
  id: number
  email: string
  name: string
  phone: string | null
  role: 'ADMIN' | 'USER'
}

export interface AuthResponse {
  accessToken: string
  refreshToken: string
  tokenType: string
  user: UserInfo
}

export interface LoginRequest {
  email: string
  password: string
}

export interface RegisterRequest {
  email: string
  password: string
  name: string
  phone?: string
}

// ===== 시간 슬롯 타입 =====
export interface TimeSlot {
  id: number
  slotDate: string       // "YYYY-MM-DD"
  startTime: string      // "HH:mm:ss"
  endTime: string        // "HH:mm:ss"
  maxCapacity: number
  currentCount: number
  available: boolean
  note: string | null
}

export interface CreateTimeSlotRequest {
  slotDate: string
  startTime: string
  endTime: string
  maxCapacity?: number
  note?: string
}

export interface UpdateTimeSlotRequest {
  startTime?: string
  endTime?: string
  maxCapacity?: number
  available?: boolean
  note?: string
}

// ===== 예약 타입 =====
export type ReservationStatus = 'PENDING' | 'CONFIRMED' | 'CANCELLED' | 'COMPLETED'

export interface Reservation {
  id: number
  userId: number
  userEmail: string
  userName: string
  timeSlotId: number
  slotDate: string
  startTime: string
  endTime: string
  serviceName: string
  customerName: string
  customerPhone: string
  notes: string | null
  adminMemo: string | null
  status: ReservationStatus
  createdAt: string
  updatedAt: string
}

export interface CreateReservationRequest {
  timeSlotId: number
  serviceName: string
  customerName: string
  customerPhone: string
  notes?: string
}

export interface UpdateReservationStatusRequest {
  status: ReservationStatus
  adminMemo?: string
}

// ===== 달력 이벤트 타입 =====
export interface CalendarEvent {
  id: string
  title: string
  start: string
  end: string
  backgroundColor: string
  borderColor: string
  extendedProps: {
    reservation?: Reservation
    timeSlot?: TimeSlot
    status?: ReservationStatus
    available?: boolean
  }
}

// ===== 상태 라벨 =====
export const STATUS_LABELS: Record<ReservationStatus, string> = {
  PENDING: '예약 대기',
  CONFIRMED: '예약 확정',
  CANCELLED: '예약 취소',
  COMPLETED: '서비스 완료',
}

export const STATUS_COLORS: Record<ReservationStatus, string> = {
  PENDING: '#f59e0b',
  CONFIRMED: '#10b981',
  CANCELLED: '#ef4444',
  COMPLETED: '#6b7280',
}

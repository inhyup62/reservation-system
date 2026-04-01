import { type ClassValue, clsx } from 'clsx'
import { twMerge } from 'tailwind-merge'
import { format, parseISO } from 'date-fns'
import { ko } from 'date-fns/locale'

export function cn(...inputs: ClassValue[]) {
  return twMerge(clsx(inputs))
}

export function formatDate(dateStr: string): string {
  return format(parseISO(dateStr), 'yyyy년 MM월 dd일 (EEE)', { locale: ko })
}

export function formatTime(timeStr: string): string {
  const [hour, minute] = timeStr.split(':')
  return `${hour}:${minute}`
}

export function formatDateTime(dateTimeStr: string): string {
  return format(parseISO(dateTimeStr), 'yyyy.MM.dd HH:mm', { locale: ko })
}

export function formatPhoneNumber(phone: string): string {
  return phone.replace(/(\d{3})(\d{3,4})(\d{4})/, '$1-$2-$3')
}

export function getMonthRange(year: number, month: number) {
  const start = new Date(year, month - 1, 1)
  const end = new Date(year, month, 0)
  return {
    startDate: format(start, 'yyyy-MM-dd'),
    endDate: format(end, 'yyyy-MM-dd'),
  }
}

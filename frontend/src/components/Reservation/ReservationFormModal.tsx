'use client'

import { useState } from 'react'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { useMutation, useQuery } from '@tanstack/react-query'
import { reservationApi, timeSlotApi } from '@/lib/api'
import { TimeSlot } from '@/types'
import { useAuthStore } from '@/lib/authStore'
import toast from 'react-hot-toast'
import { format, addDays, startOfMonth, endOfMonth } from 'date-fns'
import { X, Loader2, Calendar, Clock, ChevronLeft, ChevronRight } from 'lucide-react'

const reservationSchema = z.object({
  timeSlotId: z.number({ required_error: '시간을 선택해주세요' }).min(1, '시간을 선택해주세요'),
  serviceName: z.string().min(1, '서비스 종류를 입력해주세요').max(100),
  customerName: z.string().min(2, '이름은 2자 이상이어야 합니다').max(50),
  customerPhone: z
    .string()
    .regex(/^\d{10,11}$/, '올바른 전화번호 형식이 아닙니다 (- 없이 입력)'),
  notes: z.string().max(500).optional(),
})

type ReservationForm = z.infer<typeof reservationSchema>

interface ReservationFormModalProps {
  onClose: () => void
  onSuccess: () => void
}

export default function ReservationFormModal({ onClose, onSuccess }: ReservationFormModalProps) {
  const { user } = useAuthStore()
  const [selectedDate, setSelectedDate] = useState<string | null>(null)
  const [currentMonth, setCurrentMonth] = useState(new Date())

  const today = format(new Date(), 'yyyy-MM-dd')
  const monthStart = format(startOfMonth(currentMonth), 'yyyy-MM-dd')
  const monthEnd = format(endOfMonth(currentMonth), 'yyyy-MM-dd')

  const { data: slotsData } = useQuery({
    queryKey: ['available-slots', monthStart, monthEnd],
    queryFn: () => timeSlotApi.getAvailableSlots(monthStart, monthEnd),
    enabled: true,
  })

  const availableSlots: TimeSlot[] = slotsData?.data?.data ?? []

  const { data: dailySlotsData } = useQuery({
    queryKey: ['available-slots', selectedDate],
    queryFn: () =>
      timeSlotApi.getAvailableSlots(selectedDate!, selectedDate!),
    enabled: !!selectedDate,
  })

  const dailySlots: TimeSlot[] = dailySlotsData?.data?.data ?? []

  const datesWithSlots = new Set(availableSlots.map((s) => s.slotDate))

  const {
    register,
    handleSubmit,
    setValue,
    watch,
    formState: { errors },
  } = useForm<ReservationForm>({
    resolver: zodResolver(reservationSchema),
    defaultValues: {
      customerName: user?.name ?? '',
      customerPhone: user?.phone ?? '',
    },
  })

  const selectedSlotId = watch('timeSlotId')

  const createMutation = useMutation({
    mutationFn: (data: ReservationForm) => reservationApi.create(data),
    onSuccess: () => {
      toast.success('예약이 신청되었습니다! 확정 후 알림이 발송됩니다.')
      onSuccess()
    },
    onError: (err: unknown) => {
      const msg =
        (err as { response?: { data?: { message?: string } } })?.response?.data?.message ??
        '예약 신청에 실패했습니다.'
      toast.error(msg)
    },
  })

  // 달력 날짜 생성 (해당 월의 모든 날짜)
  const daysInMonth = Array.from(
    { length: new Date(currentMonth.getFullYear(), currentMonth.getMonth() + 1, 0).getDate() },
    (_, i) =>
      format(
        new Date(currentMonth.getFullYear(), currentMonth.getMonth(), i + 1),
        'yyyy-MM-dd'
      )
  )
  const firstDayOfWeek = new Date(
    currentMonth.getFullYear(),
    currentMonth.getMonth(),
    1
  ).getDay() // 0=일

  const emptyDays = Array(firstDayOfWeek).fill(null)

  return (
    <div className="fixed inset-0 bg-black/50 flex items-center justify-center z-50 p-4">
      <div className="bg-white rounded-2xl shadow-xl w-full max-w-2xl max-h-[90vh] overflow-y-auto">
        <div className="flex items-center justify-between p-6 border-b sticky top-0 bg-white z-10">
          <h2 className="text-lg font-semibold text-gray-900">예약 신청</h2>
          <button onClick={onClose} className="p-1 hover:bg-gray-100 rounded-lg">
            <X className="w-5 h-5" />
          </button>
        </div>

        <form onSubmit={handleSubmit((data) => createMutation.mutate(data))} className="p-6 space-y-6">
          {/* 날짜 선택 캘린더 */}
          <div>
            <label className="block text-sm font-medium text-gray-700 mb-3">
              <Calendar className="w-4 h-4 inline mr-1" />날짜 선택 *
            </label>

            <div className="border border-gray-200 rounded-xl p-4">
              {/* 월 네비게이션 */}
              <div className="flex items-center justify-between mb-3">
                <button
                  type="button"
                  onClick={() => setCurrentMonth(addDays(currentMonth, -30))}
                  className="p-1 hover:bg-gray-100 rounded"
                >
                  <ChevronLeft className="w-4 h-4" />
                </button>
                <span className="text-sm font-semibold">
                  {format(currentMonth, 'yyyy년 MM월')}
                </span>
                <button
                  type="button"
                  onClick={() => setCurrentMonth(addDays(currentMonth, 30))}
                  className="p-1 hover:bg-gray-100 rounded"
                >
                  <ChevronRight className="w-4 h-4" />
                </button>
              </div>

              <div className="grid grid-cols-7 gap-1 text-center text-xs text-gray-500 mb-1">
                {['일', '월', '화', '수', '목', '금', '토'].map((d) => (
                  <div key={d} className="py-1 font-medium">{d}</div>
                ))}
              </div>
              <div className="grid grid-cols-7 gap-1">
                {emptyDays.map((_, i) => <div key={`empty-${i}`} />)}
                {daysInMonth.map((dateStr) => {
                  const isPast = dateStr < today
                  const hasSlots = datesWithSlots.has(dateStr)
                  const isSelected = selectedDate === dateStr

                  return (
                    <button
                      key={dateStr}
                      type="button"
                      disabled={isPast || !hasSlots}
                      onClick={() => {
                        setSelectedDate(dateStr)
                        setValue('timeSlotId', 0 as unknown as number)
                      }}
                      className={`
                        aspect-square flex items-center justify-center rounded-lg text-sm font-medium transition-colors
                        ${isSelected ? 'bg-blue-600 text-white' : ''}
                        ${!isSelected && hasSlots && !isPast ? 'bg-blue-50 text-blue-700 hover:bg-blue-100 cursor-pointer' : ''}
                        ${isPast || !hasSlots ? 'text-gray-300 cursor-not-allowed' : ''}
                      `}
                    >
                      {parseInt(dateStr.split('-')[2])}
                    </button>
                  )
                })}
              </div>
              <p className="text-xs text-gray-400 mt-2">
                <span className="inline-block w-3 h-3 bg-blue-50 border border-blue-200 rounded mr-1" />
                예약 가능한 날짜
              </p>
            </div>
          </div>

          {/* 시간 슬롯 선택 */}
          {selectedDate && (
            <div>
              <label className="block text-sm font-medium text-gray-700 mb-3">
                <Clock className="w-4 h-4 inline mr-1" />시간 선택 *
              </label>
              {dailySlots.length === 0 ? (
                <p className="text-gray-400 text-sm text-center py-4 bg-gray-50 rounded-lg">
                  선택한 날짜에 예약 가능한 시간이 없습니다
                </p>
              ) : (
                <div className="grid grid-cols-3 sm:grid-cols-4 gap-2">
                  {dailySlots.map((slot) => (
                    <button
                      key={slot.id}
                      type="button"
                      onClick={() => setValue('timeSlotId', slot.id)}
                      className={`px-3 py-2 rounded-lg text-sm border transition-colors ${
                        selectedSlotId === slot.id
                          ? 'bg-blue-600 border-blue-600 text-white'
                          : 'border-gray-200 hover:border-blue-400 hover:bg-blue-50'
                      }`}
                    >
                      <p className="font-medium">
                        {slot.startTime.slice(0, 5)}
                      </p>
                      <p className={`text-xs ${selectedSlotId === slot.id ? 'text-blue-100' : 'text-gray-400'}`}>
                        잔여 {slot.maxCapacity - slot.currentCount}
                      </p>
                    </button>
                  ))}
                </div>
              )}
              {errors.timeSlotId && (
                <p className="text-red-500 text-xs mt-1">{errors.timeSlotId.message}</p>
              )}
            </div>
          )}

          {/* 서비스 종류 */}
          <div>
            <label className="block text-sm font-medium text-gray-700 mb-1.5">서비스 종류 *</label>
            <input
              type="text"
              {...register('serviceName')}
              placeholder="예: 커트, 진료, 상담 등"
              className="w-full px-3 py-2 border border-gray-300 rounded-lg text-sm focus:outline-none focus:ring-2 focus:ring-blue-500"
            />
            {errors.serviceName && (
              <p className="text-red-500 text-xs mt-1">{errors.serviceName.message}</p>
            )}
          </div>

          {/* 예약자 정보 */}
          <div className="grid grid-cols-2 gap-4">
            <div>
              <label className="block text-sm font-medium text-gray-700 mb-1.5">예약자 이름 *</label>
              <input
                type="text"
                {...register('customerName')}
                className="w-full px-3 py-2 border border-gray-300 rounded-lg text-sm focus:outline-none focus:ring-2 focus:ring-blue-500"
              />
              {errors.customerName && (
                <p className="text-red-500 text-xs mt-1">{errors.customerName.message}</p>
              )}
            </div>
            <div>
              <label className="block text-sm font-medium text-gray-700 mb-1.5">연락처 *</label>
              <input
                type="tel"
                {...register('customerPhone')}
                placeholder="01012345678"
                className="w-full px-3 py-2 border border-gray-300 rounded-lg text-sm focus:outline-none focus:ring-2 focus:ring-blue-500"
              />
              {errors.customerPhone && (
                <p className="text-red-500 text-xs mt-1">{errors.customerPhone.message}</p>
              )}
            </div>
          </div>

          {/* 요청사항 */}
          <div>
            <label className="block text-sm font-medium text-gray-700 mb-1.5">요청사항 (선택)</label>
            <textarea
              {...register('notes')}
              rows={3}
              placeholder="특이사항이나 요청사항을 입력해주세요"
              className="w-full px-3 py-2 border border-gray-300 rounded-lg text-sm focus:outline-none focus:ring-2 focus:ring-blue-500 resize-none"
            />
          </div>

          <div className="flex gap-3">
            <button
              type="button"
              onClick={onClose}
              className="flex-1 px-4 py-2.5 border border-gray-300 text-gray-700 rounded-lg text-sm font-medium hover:bg-gray-50"
            >
              취소
            </button>
            <button
              type="submit"
              disabled={createMutation.isPending}
              className="flex-1 bg-blue-600 hover:bg-blue-700 disabled:bg-blue-400 text-white px-4 py-2.5 rounded-lg text-sm font-medium flex items-center justify-center gap-2"
            >
              {createMutation.isPending && <Loader2 className="w-4 h-4 animate-spin" />}
              예약 신청
            </button>
          </div>
        </form>
      </div>
    </div>
  )
}

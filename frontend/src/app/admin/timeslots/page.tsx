'use client'

import { useState } from 'react'
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { timeSlotApi } from '@/lib/api'
import { TimeSlot } from '@/types'
import { format, addDays, startOfWeek } from 'date-fns'
import { ko } from 'date-fns/locale'
import toast from 'react-hot-toast'
import { Plus, Trash2, Edit2, ChevronLeft, ChevronRight, Settings } from 'lucide-react'
import TimeSlotFormModal from '@/components/TimeSlot/TimeSlotFormModal'

export default function AdminTimeSlotsPage() {
  const queryClient = useQueryClient()
  const [currentDate, setCurrentDate] = useState(new Date())
  const [showModal, setShowModal] = useState(false)
  const [editingSlot, setEditingSlot] = useState<TimeSlot | null>(null)

  const weekStart = startOfWeek(currentDate, { weekStartsOn: 1 }) // 월요일 시작
  const weekEnd = addDays(weekStart, 6)

  const startDate = format(weekStart, 'yyyy-MM-dd')
  const endDate = format(weekEnd, 'yyyy-MM-dd')

  const { data, isLoading } = useQuery({
    queryKey: ['timeslots', startDate, endDate],
    queryFn: () => timeSlotApi.getSlots(startDate, endDate),
  })

  const slots: TimeSlot[] = data?.data?.data ?? []

  const deleteSlotMutation = useMutation({
    mutationFn: (id: number) => timeSlotApi.deleteSlot(id),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['timeslots'] })
      toast.success('시간 슬롯이 삭제되었습니다.')
    },
    onError: (err: unknown) => {
      const msg =
        (err as { response?: { data?: { message?: string } } })?.response?.data?.message ??
        '삭제에 실패했습니다.'
      toast.error(msg)
    },
  })

  const weekDays = Array.from({ length: 7 }, (_, i) => addDays(weekStart, i))

  const getSlotsByDate = (date: Date) => {
    const dateStr = format(date, 'yyyy-MM-dd')
    return slots.filter((s) => s.slotDate === dateStr)
  }

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-2xl font-bold text-gray-900">시간 슬롯 관리</h1>
          <p className="text-gray-500 text-sm mt-1">예약 가능한 시간대를 설정하세요</p>
        </div>
        <button
          onClick={() => { setEditingSlot(null); setShowModal(true) }}
          className="flex items-center gap-2 bg-blue-600 hover:bg-blue-700 text-white px-4 py-2 rounded-lg text-sm font-medium transition-colors"
        >
          <Plus className="w-4 h-4" /> 슬롯 추가
        </button>
      </div>

      {/* 주간 네비게이션 */}
      <div className="bg-white rounded-xl border border-gray-200 p-4">
        <div className="flex items-center justify-between mb-4">
          <button
            onClick={() => setCurrentDate(addDays(currentDate, -7))}
            className="p-2 hover:bg-gray-100 rounded-lg"
          >
            <ChevronLeft className="w-4 h-4" />
          </button>
          <h2 className="font-semibold text-gray-900">
            {format(weekStart, 'yyyy년 MM월 dd일', { locale: ko })} ~{' '}
            {format(weekEnd, 'MM월 dd일', { locale: ko })}
          </h2>
          <button
            onClick={() => setCurrentDate(addDays(currentDate, 7))}
            className="p-2 hover:bg-gray-100 rounded-lg"
          >
            <ChevronRight className="w-4 h-4" />
          </button>
        </div>

        {isLoading ? (
          <div className="flex justify-center py-8">
            <div className="w-6 h-6 border-4 border-blue-200 border-t-blue-600 rounded-full animate-spin" />
          </div>
        ) : (
          <div className="grid grid-cols-7 gap-2">
            {weekDays.map((day) => {
              const daySlots = getSlotsByDate(day)
              const isToday = format(day, 'yyyy-MM-dd') === format(new Date(), 'yyyy-MM-dd')
              const isPast = day < new Date(format(new Date(), 'yyyy-MM-dd'))

              return (
                <div key={day.toISOString()} className="min-h-[120px]">
                  <div
                    className={`text-center p-2 rounded-lg mb-2 ${
                      isToday ? 'bg-blue-600 text-white' : 'bg-gray-50 text-gray-600'
                    }`}
                  >
                    <p className="text-xs font-medium">
                      {format(day, 'EEE', { locale: ko })}
                    </p>
                    <p className={`text-lg font-bold ${isToday ? '' : 'text-gray-800'}`}>
                      {format(day, 'd')}
                    </p>
                  </div>

                  <div className="space-y-1">
                    {daySlots.map((slot) => (
                      <div
                        key={slot.id}
                        className={`p-1.5 rounded text-xs border ${
                          !slot.available || slot.currentCount >= slot.maxCapacity
                            ? 'bg-red-50 border-red-200 text-red-600'
                            : 'bg-blue-50 border-blue-200 text-blue-700'
                        }`}
                      >
                        <div className="flex items-center justify-between">
                          <span className="font-medium">
                            {slot.startTime.slice(0, 5)}
                          </span>
                          <div className="flex gap-0.5">
                            <button
                              onClick={() => { setEditingSlot(slot); setShowModal(true) }}
                              className="hover:text-blue-600"
                            >
                              <Edit2 className="w-3 h-3" />
                            </button>
                            {!isPast && (
                              <button
                                onClick={() => deleteSlotMutation.mutate(slot.id)}
                                className="hover:text-red-600"
                              >
                                <Trash2 className="w-3 h-3" />
                              </button>
                            )}
                          </div>
                        </div>
                        <p className="text-gray-500">
                          {slot.currentCount}/{slot.maxCapacity}명
                        </p>
                      </div>
                    ))}
                  </div>
                </div>
              )
            })}
          </div>
        )}
      </div>

      {showModal && (
        <TimeSlotFormModal
          editingSlot={editingSlot}
          onClose={() => { setShowModal(false); setEditingSlot(null) }}
          onSuccess={() => {
            queryClient.invalidateQueries({ queryKey: ['timeslots'] })
            setShowModal(false)
            setEditingSlot(null)
          }}
        />
      )}
    </div>
  )
}

'use client'

import { useState } from 'react'
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { reservationApi, timeSlotApi } from '@/lib/api'
import { Reservation, TimeSlot, STATUS_LABELS, STATUS_COLORS } from '@/types'
import { useAuthStore } from '@/lib/authStore'
import { formatDate, formatTime, formatDateTime } from '@/lib/utils'
import { useRouter } from 'next/navigation'
import toast from 'react-hot-toast'
import { Calendar, Clock, Plus, LogOut, XCircle } from 'lucide-react'
import ReservationFormModal from '@/components/Reservation/ReservationFormModal'

export default function DashboardPage() {
  const router = useRouter()
  const queryClient = useQueryClient()
  const { user, logout } = useAuthStore()
  const [showReservationModal, setShowReservationModal] = useState(false)
  const [page, setPage] = useState(0)

  const { data: myReservationsData, isLoading } = useQuery({
    queryKey: ['my-reservations', page],
    queryFn: () => reservationApi.getMyReservations(page, 10),
  })

  const cancelMutation = useMutation({
    mutationFn: (id: number) => reservationApi.cancel(id),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['my-reservations'] })
      toast.success('예약이 취소되었습니다.')
    },
    onError: (err: unknown) => {
      const msg =
        (err as { response?: { data?: { message?: string } } })?.response?.data?.message ??
        '예약 취소에 실패했습니다.'
      toast.error(msg)
    },
  })

  const handleLogout = () => {
    logout()
    router.push('/login')
  }

  const reservationsPage = myReservationsData?.data?.data
  const reservations: Reservation[] = reservationsPage?.content ?? []

  const upcomingReservations = reservations.filter(
    (r) =>
      (r.status === 'PENDING' || r.status === 'CONFIRMED') &&
      r.slotDate >= new Date().toISOString().split('T')[0]
  )

  return (
    <div className="min-h-screen bg-gray-50">
      {/* 헤더 */}
      <header className="bg-white border-b border-gray-200 px-6 py-4">
        <div className="max-w-5xl mx-auto flex items-center justify-between">
          <div className="flex items-center gap-2">
            <Calendar className="w-6 h-6 text-blue-600" />
            <span className="font-bold text-gray-900">예약 시스템</span>
          </div>
          <div className="flex items-center gap-4">
            <span className="text-sm text-gray-600">{user?.name}님</span>
            <button
              onClick={handleLogout}
              className="text-sm text-gray-500 hover:text-red-600 flex items-center gap-1"
            >
              <LogOut className="w-4 h-4" /> 로그아웃
            </button>
          </div>
        </div>
      </header>

      <main className="max-w-5xl mx-auto px-6 py-8 space-y-6">
        {/* 상단 액션 */}
        <div className="flex items-center justify-between">
          <div>
            <h1 className="text-2xl font-bold text-gray-900">내 예약</h1>
            <p className="text-gray-500 text-sm mt-1">예약 현황을 확인하고 관리하세요</p>
          </div>
          <button
            onClick={() => setShowReservationModal(true)}
            className="flex items-center gap-2 bg-blue-600 hover:bg-blue-700 text-white px-5 py-2.5 rounded-lg font-medium text-sm transition-colors"
          >
            <Plus className="w-4 h-4" /> 새 예약
          </button>
        </div>

        {/* 예정된 예약 요약 */}
        {upcomingReservations.length > 0 && (
          <div className="bg-blue-50 border border-blue-200 rounded-xl p-5">
            <h2 className="text-sm font-semibold text-blue-800 mb-3">예정된 예약</h2>
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
              {upcomingReservations.slice(0, 2).map((r) => (
                <div key={r.id} className="bg-white rounded-lg p-4 flex items-center gap-3">
                  <div className="w-10 h-10 bg-blue-100 rounded-lg flex items-center justify-center">
                    <Clock className="w-5 h-5 text-blue-600" />
                  </div>
                  <div>
                    <p className="font-medium text-gray-900 text-sm">{r.serviceName}</p>
                    <p className="text-gray-500 text-xs">
                      {r.slotDate} {formatTime(r.startTime)}
                    </p>
                  </div>
                </div>
              ))}
            </div>
          </div>
        )}

        {/* 예약 목록 */}
        {isLoading ? (
          <div className="flex justify-center py-12">
            <div className="w-8 h-8 border-4 border-blue-200 border-t-blue-600 rounded-full animate-spin" />
          </div>
        ) : reservations.length === 0 ? (
          <div className="bg-white rounded-xl border border-gray-200 p-12 text-center">
            <Calendar className="w-12 h-12 text-gray-200 mx-auto mb-4" />
            <p className="text-gray-400 font-medium">예약 내역이 없습니다</p>
            <p className="text-gray-300 text-sm mt-1">새 예약을 신청해보세요</p>
            <button
              onClick={() => setShowReservationModal(true)}
              className="mt-4 bg-blue-600 text-white px-5 py-2 rounded-lg text-sm font-medium hover:bg-blue-700"
            >
              예약하기
            </button>
          </div>
        ) : (
          <div className="space-y-3">
            {reservations.map((reservation) => (
              <div
                key={reservation.id}
                className="bg-white rounded-xl border border-gray-200 p-5 flex flex-col sm:flex-row sm:items-center gap-4"
              >
                <div className="flex-1">
                  <div className="flex items-center gap-2 mb-1">
                    <span className="font-semibold text-gray-900">{reservation.serviceName}</span>
                    <span
                      className="text-xs px-2 py-0.5 rounded-full font-medium"
                      style={{
                        backgroundColor: STATUS_COLORS[reservation.status] + '20',
                        color: STATUS_COLORS[reservation.status],
                      }}
                    >
                      {STATUS_LABELS[reservation.status]}
                    </span>
                  </div>
                  <div className="flex items-center gap-4 text-sm text-gray-500">
                    <span className="flex items-center gap-1">
                      <Calendar className="w-3.5 h-3.5" />
                      {formatDate(reservation.slotDate)}
                    </span>
                    <span className="flex items-center gap-1">
                      <Clock className="w-3.5 h-3.5" />
                      {formatTime(reservation.startTime)} ~ {formatTime(reservation.endTime)}
                    </span>
                  </div>
                  {reservation.notes && (
                    <p className="text-gray-400 text-xs mt-1 truncate">{reservation.notes}</p>
                  )}
                  {reservation.adminMemo && (
                    <p className="text-blue-600 text-xs mt-1">관리자 메모: {reservation.adminMemo}</p>
                  )}
                  <p className="text-gray-300 text-xs mt-1">
                    신청일: {formatDateTime(reservation.createdAt)}
                  </p>
                </div>

                {(reservation.status === 'PENDING' || reservation.status === 'CONFIRMED') && (
                  <button
                    onClick={() => {
                      if (window.confirm('예약을 취소하시겠습니까?')) {
                        cancelMutation.mutate(reservation.id)
                      }
                    }}
                    className="flex items-center gap-1.5 text-sm text-red-500 hover:text-red-700 border border-red-200 hover:border-red-400 px-3 py-1.5 rounded-lg transition-colors whitespace-nowrap"
                  >
                    <XCircle className="w-4 h-4" /> 예약 취소
                  </button>
                )}
              </div>
            ))}

            {/* 페이지네이션 */}
            {reservationsPage && reservationsPage.totalPages > 1 && (
              <div className="flex justify-center gap-2 pt-2">
                <button
                  onClick={() => setPage(Math.max(0, page - 1))}
                  disabled={reservationsPage.first}
                  className="px-4 py-2 text-sm border border-gray-300 rounded-lg disabled:opacity-50 hover:bg-gray-50"
                >
                  이전
                </button>
                <span className="px-4 py-2 text-sm text-gray-600">
                  {page + 1} / {reservationsPage.totalPages}
                </span>
                <button
                  onClick={() => setPage(page + 1)}
                  disabled={reservationsPage.last}
                  className="px-4 py-2 text-sm border border-gray-300 rounded-lg disabled:opacity-50 hover:bg-gray-50"
                >
                  다음
                </button>
              </div>
            )}
          </div>
        )}
      </main>

      {showReservationModal && (
        <ReservationFormModal
          onClose={() => setShowReservationModal(false)}
          onSuccess={() => {
            queryClient.invalidateQueries({ queryKey: ['my-reservations'] })
            setShowReservationModal(false)
          }}
        />
      )}
    </div>
  )
}

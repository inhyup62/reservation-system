'use client'

import { useState } from 'react'
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { reservationApi } from '@/lib/api'
import { Reservation, ReservationStatus, STATUS_LABELS, STATUS_COLORS } from '@/types'
import { formatDate, formatTime } from '@/lib/utils'
import toast from 'react-hot-toast'
import { CheckCircle, XCircle, Calendar, ChevronDown } from 'lucide-react'

const STATUS_OPTIONS: { value: ReservationStatus; label: string }[] = [
  { value: 'PENDING', label: '전체 보기' },
  { value: 'CONFIRMED', label: '확정' },
  { value: 'CANCELLED', label: '취소' },
  { value: 'COMPLETED', label: '완료' },
]

export default function AdminReservationsPage() {
  const queryClient = useQueryClient()
  const [filterStatus, setFilterStatus] = useState<ReservationStatus | 'ALL'>('ALL')
  const [selectedReservation, setSelectedReservation] = useState<Reservation | null>(null)
  const [adminMemo, setAdminMemo] = useState('')

  const { data, isLoading } = useQuery({
    queryKey: ['admin', 'reservations', 'all'],
    queryFn: () => reservationApi.getAllReservations(),
    refetchInterval: 30000, // 30초마다 갱신
  })

  const reservations: Reservation[] = data?.data?.data ?? []

  const filtered =
    filterStatus === 'ALL'
      ? reservations
      : reservations.filter((r) => r.status === filterStatus)

  const updateStatusMutation = useMutation({
    mutationFn: ({
      id,
      status,
      adminMemo,
    }: {
      id: number
      status: ReservationStatus
      adminMemo?: string
    }) => reservationApi.updateStatus(id, { status, adminMemo }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['admin', 'reservations'] })
      toast.success('예약 상태가 변경되었습니다.')
      setSelectedReservation(null)
      setAdminMemo('')
    },
    onError: () => toast.error('상태 변경에 실패했습니다.'),
  })

  const handleStatusChange = (reservation: Reservation, status: ReservationStatus) => {
    updateStatusMutation.mutate({ id: reservation.id, status, adminMemo })
  }

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-2xl font-bold text-gray-900">예약 관리</h1>
          <p className="text-gray-500 text-sm mt-1">
            전체 {reservations.length}건 / 표시 {filtered.length}건
          </p>
        </div>

        {/* 상태 필터 */}
        <div className="flex gap-2 flex-wrap">
          {[
            { value: 'ALL', label: '전체' },
            ...STATUS_OPTIONS.filter((s) => s.value !== 'PENDING'),
            { value: 'PENDING', label: '대기' },
          ].map((opt) => (
            <button
              key={opt.value}
              onClick={() => setFilterStatus(opt.value as ReservationStatus | 'ALL')}
              className={`px-3 py-1.5 rounded-lg text-sm font-medium transition-colors ${
                filterStatus === opt.value
                  ? 'bg-blue-600 text-white'
                  : 'bg-white border border-gray-300 text-gray-600 hover:bg-gray-50'
              }`}
            >
              {opt.label}
            </button>
          ))}
        </div>
      </div>

      {/* 예약 목록 */}
      {isLoading ? (
        <div className="flex justify-center py-12">
          <div className="w-8 h-8 border-4 border-blue-200 border-t-blue-600 rounded-full animate-spin" />
        </div>
      ) : filtered.length === 0 ? (
        <div className="bg-white rounded-xl border border-gray-200 p-12 text-center">
          <Calendar className="w-10 h-10 text-gray-300 mx-auto mb-3" />
          <p className="text-gray-400">예약 내역이 없습니다</p>
        </div>
      ) : (
        <div className="bg-white rounded-xl border border-gray-200 overflow-hidden">
          <table className="w-full text-sm">
            <thead className="bg-gray-50 border-b border-gray-200">
              <tr>
                <th className="text-left px-4 py-3 font-medium text-gray-600">예약자</th>
                <th className="text-left px-4 py-3 font-medium text-gray-600">서비스</th>
                <th className="text-left px-4 py-3 font-medium text-gray-600">날짜/시간</th>
                <th className="text-left px-4 py-3 font-medium text-gray-600">상태</th>
                <th className="text-left px-4 py-3 font-medium text-gray-600">관리</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-gray-100">
              {filtered.map((reservation) => (
                <tr key={reservation.id} className="hover:bg-gray-50">
                  <td className="px-4 py-3">
                    <p className="font-medium text-gray-900">{reservation.customerName}</p>
                    <p className="text-gray-500 text-xs">{reservation.customerPhone}</p>
                  </td>
                  <td className="px-4 py-3">
                    <p className="text-gray-700">{reservation.serviceName}</p>
                    {reservation.notes && (
                      <p className="text-gray-400 text-xs truncate max-w-[150px]">
                        {reservation.notes}
                      </p>
                    )}
                  </td>
                  <td className="px-4 py-3 text-gray-600">
                    <p>{reservation.slotDate}</p>
                    <p className="text-xs text-gray-500">
                      {formatTime(reservation.startTime)} ~ {formatTime(reservation.endTime)}
                    </p>
                  </td>
                  <td className="px-4 py-3">
                    <span
                      className="inline-flex px-2 py-1 rounded-full text-xs font-medium"
                      style={{
                        backgroundColor: STATUS_COLORS[reservation.status] + '20',
                        color: STATUS_COLORS[reservation.status],
                      }}
                    >
                      {STATUS_LABELS[reservation.status]}
                    </span>
                  </td>
                  <td className="px-4 py-3">
                    <div className="flex gap-1">
                      {reservation.status === 'PENDING' && (
                        <>
                          <button
                            onClick={() => handleStatusChange(reservation, 'CONFIRMED')}
                            className="flex items-center gap-1 px-2 py-1 bg-emerald-50 text-emerald-700 rounded text-xs hover:bg-emerald-100"
                          >
                            <CheckCircle className="w-3 h-3" /> 확정
                          </button>
                          <button
                            onClick={() => handleStatusChange(reservation, 'CANCELLED')}
                            className="flex items-center gap-1 px-2 py-1 bg-red-50 text-red-600 rounded text-xs hover:bg-red-100"
                          >
                            <XCircle className="w-3 h-3" /> 취소
                          </button>
                        </>
                      )}
                      {reservation.status === 'CONFIRMED' && (
                        <>
                          <button
                            onClick={() => handleStatusChange(reservation, 'COMPLETED')}
                            className="flex items-center gap-1 px-2 py-1 bg-gray-100 text-gray-700 rounded text-xs hover:bg-gray-200"
                          >
                            완료
                          </button>
                          <button
                            onClick={() => handleStatusChange(reservation, 'CANCELLED')}
                            className="flex items-center gap-1 px-2 py-1 bg-red-50 text-red-600 rounded text-xs hover:bg-red-100"
                          >
                            <XCircle className="w-3 h-3" /> 취소
                          </button>
                        </>
                      )}
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  )
}

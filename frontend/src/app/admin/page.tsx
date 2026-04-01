'use client'

import { useQuery } from '@tanstack/react-query'
import { reservationApi } from '@/lib/api'
import { Reservation, STATUS_LABELS, STATUS_COLORS } from '@/types'
import { format } from 'date-fns'
import { ko } from 'date-fns/locale'
import { CalendarDays, Clock, CheckCircle, XCircle, AlertCircle } from 'lucide-react'

export default function AdminDashboardPage() {
  const { data: reservationsData } = useQuery({
    queryKey: ['admin', 'reservations', 'all'],
    queryFn: () => reservationApi.getAllReservations(),
  })

  const reservations: Reservation[] = reservationsData?.data?.data ?? []

  const stats = {
    total: reservations.length,
    pending: reservations.filter((r) => r.status === 'PENDING').length,
    confirmed: reservations.filter((r) => r.status === 'CONFIRMED').length,
    cancelled: reservations.filter((r) => r.status === 'CANCELLED').length,
    completed: reservations.filter((r) => r.status === 'COMPLETED').length,
    today: reservations.filter(
      (r) =>
        r.slotDate === format(new Date(), 'yyyy-MM-dd') && r.status !== 'CANCELLED'
    ).length,
  }

  const recentReservations = [...reservations]
    .sort((a, b) => new Date(b.createdAt).getTime() - new Date(a.createdAt).getTime())
    .slice(0, 5)

  const todayReservations = reservations
    .filter(
      (r) =>
        r.slotDate === format(new Date(), 'yyyy-MM-dd') && r.status !== 'CANCELLED'
    )
    .sort((a, b) => a.startTime.localeCompare(b.startTime))

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold text-gray-900">대시보드</h1>
        <p className="text-gray-500 text-sm mt-1">
          {format(new Date(), 'yyyy년 MM월 dd일 (EEE)', { locale: ko })} 기준
        </p>
      </div>

      {/* 통계 카드 */}
      <div className="grid grid-cols-2 md:grid-cols-3 lg:grid-cols-5 gap-4">
        <StatCard icon={<CalendarDays className="w-5 h-5 text-blue-600" />} label="전체 예약" value={stats.total} color="blue" />
        <StatCard icon={<Clock className="w-5 h-5 text-amber-600" />} label="오늘 예약" value={stats.today} color="amber" />
        <StatCard icon={<AlertCircle className="w-5 h-5 text-orange-600" />} label="대기 중" value={stats.pending} color="orange" />
        <StatCard icon={<CheckCircle className="w-5 h-5 text-emerald-600" />} label="확정" value={stats.confirmed} color="emerald" />
        <StatCard icon={<XCircle className="w-5 h-5 text-red-500" />} label="취소" value={stats.cancelled} color="red" />
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        {/* 오늘 예약 */}
        <div className="bg-white rounded-xl border border-gray-200 p-5">
          <h2 className="font-semibold text-gray-900 mb-4">오늘의 예약</h2>
          {todayReservations.length === 0 ? (
            <p className="text-gray-400 text-sm text-center py-6">오늘 예약이 없습니다</p>
          ) : (
            <div className="space-y-3">
              {todayReservations.map((r) => (
                <div key={r.id} className="flex items-center justify-between p-3 bg-gray-50 rounded-lg">
                  <div>
                    <p className="text-sm font-medium text-gray-900">{r.customerName}</p>
                    <p className="text-xs text-gray-500">
                      {r.startTime.slice(0, 5)} · {r.serviceName}
                    </p>
                  </div>
                  <span
                    className="text-xs font-medium px-2 py-1 rounded-full"
                    style={{
                      backgroundColor: STATUS_COLORS[r.status] + '20',
                      color: STATUS_COLORS[r.status],
                    }}
                  >
                    {STATUS_LABELS[r.status]}
                  </span>
                </div>
              ))}
            </div>
          )}
        </div>

        {/* 최근 예약 신청 */}
        <div className="bg-white rounded-xl border border-gray-200 p-5">
          <h2 className="font-semibold text-gray-900 mb-4">최근 예약 신청</h2>
          {recentReservations.length === 0 ? (
            <p className="text-gray-400 text-sm text-center py-6">예약 내역이 없습니다</p>
          ) : (
            <div className="space-y-3">
              {recentReservations.map((r) => (
                <div key={r.id} className="flex items-center justify-between p-3 bg-gray-50 rounded-lg">
                  <div>
                    <p className="text-sm font-medium text-gray-900">{r.customerName}</p>
                    <p className="text-xs text-gray-500">
                      {r.slotDate} {r.startTime.slice(0, 5)}
                    </p>
                  </div>
                  <span
                    className="text-xs font-medium px-2 py-1 rounded-full"
                    style={{
                      backgroundColor: STATUS_COLORS[r.status] + '20',
                      color: STATUS_COLORS[r.status],
                    }}
                  >
                    {STATUS_LABELS[r.status]}
                  </span>
                </div>
              ))}
            </div>
          )}
        </div>
      </div>
    </div>
  )
}

function StatCard({
  icon,
  label,
  value,
  color,
}: {
  icon: React.ReactNode
  label: string
  value: number
  color: string
}) {
  const bgMap: Record<string, string> = {
    blue: 'bg-blue-50',
    amber: 'bg-amber-50',
    orange: 'bg-orange-50',
    emerald: 'bg-emerald-50',
    red: 'bg-red-50',
  }
  return (
    <div className="bg-white rounded-xl border border-gray-200 p-5">
      <div className={`w-10 h-10 ${bgMap[color]} rounded-lg flex items-center justify-center mb-3`}>
        {icon}
      </div>
      <p className="text-2xl font-bold text-gray-900">{value}</p>
      <p className="text-xs text-gray-500 mt-0.5">{label}</p>
    </div>
  )
}

'use client'

import { useState } from 'react'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { useMutation, useQuery } from '@tanstack/react-query'
import { timeSlotApi } from '@/lib/api'
import { TimeSlot } from '@/types'
import toast from 'react-hot-toast'
import { X, Loader2 } from 'lucide-react'

const createSchema = z
  .object({
    slotDate: z.string().min(1, '날짜를 선택해주세요'),
    startTime: z.string().min(1, '시작 시간을 입력해주세요'),
    endTime: z.string().min(1, '종료 시간을 입력해주세요'),
    maxCapacity: z.number().min(1, '최소 1명 이상').max(100),
    note: z.string().max(200).optional(),
  })
  .refine((data) => data.endTime > data.startTime, {
    message: '종료 시간은 시작 시간 이후여야 합니다',
    path: ['endTime'],
  })

const updateSchema = z.object({
  available: z.boolean().optional(),
  note: z.string().max(200).optional(),
  maxCapacity: z.number().min(1).max(100).optional(),
})

type CreateForm = z.infer<typeof createSchema>

interface TimeSlotFormModalProps {
  editingSlot: TimeSlot | null
  onClose: () => void
  onSuccess: () => void
}

export default function TimeSlotFormModal({
  editingSlot,
  onClose,
  onSuccess,
}: TimeSlotFormModalProps) {
  const isEditing = !!editingSlot

  const {
    register,
    handleSubmit,
    formState: { errors },
  } = useForm<CreateForm>({
    resolver: isEditing ? undefined : zodResolver(createSchema),
    defaultValues: isEditing
      ? {
          slotDate: editingSlot.slotDate,
          startTime: editingSlot.startTime.slice(0, 5),
          endTime: editingSlot.endTime.slice(0, 5),
          maxCapacity: editingSlot.maxCapacity,
          note: editingSlot.note ?? '',
        }
      : { maxCapacity: 1 },
  })

  const createMutation = useMutation({
    mutationFn: (data: CreateForm) =>
      timeSlotApi.createSlot({
        slotDate: data.slotDate,
        startTime: data.startTime + ':00',
        endTime: data.endTime + ':00',
        maxCapacity: data.maxCapacity,
        note: data.note || undefined,
      }),
    onSuccess: () => {
      toast.success('시간 슬롯이 생성되었습니다.')
      onSuccess()
    },
    onError: (err: unknown) => {
      const msg =
        (err as { response?: { data?: { message?: string } } })?.response?.data?.message ??
        '생성에 실패했습니다.'
      toast.error(msg)
    },
  })

  const updateMutation = useMutation({
    mutationFn: (data: CreateForm) =>
      timeSlotApi.updateSlot(editingSlot!.id, {
        startTime: data.startTime + ':00',
        endTime: data.endTime + ':00',
        maxCapacity: data.maxCapacity,
        note: data.note || undefined,
      }),
    onSuccess: () => {
      toast.success('시간 슬롯이 수정되었습니다.')
      onSuccess()
    },
    onError: (err: unknown) => {
      const msg =
        (err as { response?: { data?: { message?: string } } })?.response?.data?.message ??
        '수정에 실패했습니다.'
      toast.error(msg)
    },
  })

  const isLoading = createMutation.isPending || updateMutation.isPending

  const onSubmit = (data: CreateForm) => {
    if (isEditing) {
      updateMutation.mutate(data)
    } else {
      createMutation.mutate(data)
    }
  }

  // 오늘 이후 날짜만 선택 가능
  const today = new Date().toISOString().split('T')[0]

  return (
    <div className="fixed inset-0 bg-black/50 flex items-center justify-center z-50 p-4">
      <div className="bg-white rounded-2xl shadow-xl w-full max-w-md">
        <div className="flex items-center justify-between p-6 border-b">
          <h2 className="text-lg font-semibold text-gray-900">
            {isEditing ? '시간 슬롯 수정' : '시간 슬롯 추가'}
          </h2>
          <button onClick={onClose} className="p-1 hover:bg-gray-100 rounded-lg">
            <X className="w-5 h-5" />
          </button>
        </div>

        <form onSubmit={handleSubmit(onSubmit)} className="p-6 space-y-4">
          <div>
            <label className="block text-sm font-medium text-gray-700 mb-1.5">날짜 *</label>
            <input
              type="date"
              {...register('slotDate')}
              min={today}
              disabled={isEditing}
              className="w-full px-3 py-2 border border-gray-300 rounded-lg text-sm focus:outline-none focus:ring-2 focus:ring-blue-500 disabled:bg-gray-50"
            />
            {errors.slotDate && (
              <p className="text-red-500 text-xs mt-1">{errors.slotDate.message}</p>
            )}
          </div>

          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="block text-sm font-medium text-gray-700 mb-1.5">시작 시간 *</label>
              <input
                type="time"
                {...register('startTime')}
                className="w-full px-3 py-2 border border-gray-300 rounded-lg text-sm focus:outline-none focus:ring-2 focus:ring-blue-500"
              />
              {errors.startTime && (
                <p className="text-red-500 text-xs mt-1">{errors.startTime.message}</p>
              )}
            </div>
            <div>
              <label className="block text-sm font-medium text-gray-700 mb-1.5">종료 시간 *</label>
              <input
                type="time"
                {...register('endTime')}
                className="w-full px-3 py-2 border border-gray-300 rounded-lg text-sm focus:outline-none focus:ring-2 focus:ring-blue-500"
              />
              {errors.endTime && (
                <p className="text-red-500 text-xs mt-1">{errors.endTime.message}</p>
              )}
            </div>
          </div>

          <div>
            <label className="block text-sm font-medium text-gray-700 mb-1.5">최대 수용 인원 *</label>
            <input
              type="number"
              {...register('maxCapacity', { valueAsNumber: true })}
              min={1}
              max={100}
              className="w-full px-3 py-2 border border-gray-300 rounded-lg text-sm focus:outline-none focus:ring-2 focus:ring-blue-500"
            />
            {errors.maxCapacity && (
              <p className="text-red-500 text-xs mt-1">{errors.maxCapacity.message}</p>
            )}
          </div>

          <div>
            <label className="block text-sm font-medium text-gray-700 mb-1.5">메모 (선택)</label>
            <input
              type="text"
              {...register('note')}
              placeholder="특이사항 등 메모"
              className="w-full px-3 py-2 border border-gray-300 rounded-lg text-sm focus:outline-none focus:ring-2 focus:ring-blue-500"
            />
          </div>

          <div className="flex gap-3 pt-2">
            <button
              type="button"
              onClick={onClose}
              className="flex-1 px-4 py-2.5 border border-gray-300 text-gray-700 rounded-lg text-sm font-medium hover:bg-gray-50"
            >
              취소
            </button>
            <button
              type="submit"
              disabled={isLoading}
              className="flex-1 bg-blue-600 hover:bg-blue-700 disabled:bg-blue-400 text-white px-4 py-2.5 rounded-lg text-sm font-medium flex items-center justify-center gap-2"
            >
              {isLoading && <Loader2 className="w-4 h-4 animate-spin" />}
              {isEditing ? '수정' : '추가'}
            </button>
          </div>
        </form>
      </div>
    </div>
  )
}

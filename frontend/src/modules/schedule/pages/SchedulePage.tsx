import { useEffect, useMemo, useState } from 'react'
import { useQuery } from '@tanstack/react-query'
import { useSearchParams } from 'react-router-dom'
import {
  createAvailabilitySlot,
  createBookingFromSlot,
  deleteAvailabilitySlot,
  getMyTutorWeeklyAvailability,
  getTutorAvailabilitySlots,
  getAvailableSlotInstancesByTutor,
  createWeeklyAvailability,
  updateWeeklyAvailability,
  updateAvailabilitySlot,
  type SlotInstanceDto,
} from '@/modules/schedule/api/scheduleApi'
import { getActorType } from '@/shared/utils/actorType'
import { getMyTutorProfile } from '@/modules/tutor/api/tutorApi'
import { ConfirmDialog } from '@/shared/components/ConfirmDialog'
import { useAuth } from '@/modules/auth/api/useAuth'

const DAYS = ['MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY', 'SUNDAY']
const DAY_LABELS: Record<string, string> = {
  MONDAY: 'Понедельник',
  TUESDAY: 'Вторник',
  WEDNESDAY: 'Среда',
  THURSDAY: 'Четверг',
  FRIDAY: 'Пятница',
  SATURDAY: 'Суббота',
  SUNDAY: 'Воскресенье',
}

import { formatDate, extractTimeFromBackend, formatSlotDateTime, parseRuDateTime } from '@/shared/utils/dateParsing'

function toIsoDate(date: Date) {
  return date.toISOString().slice(0, 10)
}

export function SchedulePage() {
  const { isAuthenticated } = useAuth()
  const [searchParams] = useSearchParams()
  const actorType = isAuthenticated ? (getActorType() ?? 'STUDENT') : 'STUDENT'
  const tutorIdFromQuery = (searchParams.get('tutorId') || '').trim()
  const [selectedTutorId, setSelectedTutorId] = useState(tutorIdFromQuery)
  const [slotForm, setSlotForm] = useState({ day_of_week: 'MONDAY', start_time: '10:00', end_time: '11:00', active: true })
  const [weeklyForm, setWeeklyForm] = useState<Array<{ day_of_week: string; start_time: string; end_time: string }>>([
    { day_of_week: 'MONDAY', start_time: '10:00', end_time: '12:00' },
  ])
  const [selectedSlotInstance, setSelectedSlotInstance] = useState<SlotInstanceDto | null>(null)
  const [editingAvailabilityId, setEditingAvailabilityId] = useState<string | null>(null)
  const [editingAvailabilityForm, setEditingAvailabilityForm] = useState<{ day_of_week: string; start_time: string; end_time: string; active: boolean }>({
    day_of_week: 'MONDAY',
    start_time: '10:00',
    end_time: '11:00',
    active: true,
  })
  const [isBookingConfirmOpen, setIsBookingConfirmOpen] = useState(false)
  const [isBookingNow, setIsBookingNow] = useState(false)
  const [message, setMessage] = useState<string | null>(null)
  const [error, setError] = useState<string | null>(null)

  const fromDate = useMemo(() => toIsoDate(new Date()), [])
  const toDate = useMemo(() => {
    const date = new Date()
    date.setDate(date.getDate() + 30)
    return toIsoDate(date)
  }, [])

  const { data: myTutorProfile } = useQuery({
    queryKey: ['my-tutor-profile-for-schedule'],
    queryFn: getMyTutorProfile,
    enabled: isAuthenticated && actorType === 'TUTOR',
  })

  const tutorIdForView = useMemo(() => {
    if (actorType === 'TUTOR') {
      return tutorIdFromQuery || myTutorProfile?.id || ''
    }
    return tutorIdFromQuery || selectedTutorId.trim()
  }, [actorType, myTutorProfile?.id, selectedTutorId, tutorIdFromQuery])

  const canEditTutorSchedule =
    isAuthenticated && actorType === 'TUTOR' && Boolean(myTutorProfile?.id) && tutorIdForView === myTutorProfile?.id

  const { data: weeklyAvailability, refetch: refetchWeekly } = useQuery({
    queryKey: ['weekly-availability', tutorIdForView],
    queryFn: () => getMyTutorWeeklyAvailability(tutorIdForView),
    enabled: tutorIdForView.length > 0,
  })

  const { data: availabilitySlots, refetch: refetchSlots } = useQuery({
    queryKey: ['availability-slots', tutorIdForView],
    queryFn: () => getTutorAvailabilitySlots(tutorIdForView),
    enabled: canEditTutorSchedule,
  })

  const { data: slotInstances, refetch: refetchSlotInstances } = useQuery({
    queryKey: ['available-slot-instances', tutorIdForView, fromDate, toDate],
    queryFn: () => getAvailableSlotInstancesByTutor(tutorIdForView, fromDate, toDate, 0, 200),
    enabled: tutorIdForView.length > 0,
  })

  useEffect(() => {
    if (!canEditTutorSchedule || !weeklyAvailability || weeklyAvailability.length === 0) return
    const slots = weeklyAvailability[0].time_slots || []
    if (slots.length === 0) return
    setWeeklyForm(
      slots.slice(0, 7).map((slot) => ({
        day_of_week: slot.day_of_week,
        start_time: slot.start_time,
        end_time: slot.end_time,
      })),
    )
  }, [canEditTutorSchedule, weeklyAvailability])

  const groupedByDate = useMemo(() => {
    const grouped: Record<string, SlotInstanceDto[]> = {}
    for (const slot of slotInstances || []) {
      if (!grouped[slot.date]) grouped[slot.date] = []
      grouped[slot.date].push(slot)
    }
    return grouped
  }, [slotInstances])

  const heading = tutorIdFromQuery
    ? 'Расписание преподавателя'
    : canEditTutorSchedule
      ? 'Мое расписание преподавателя'
      : 'Расписание'

  return (
    <div className="container mx-auto px-4 py-6 md:py-8">
      <h1 className="text-2xl font-bold mb-2">{heading}</h1>
      <p className="text-gray-600 mb-6">
        Просмотр графика работы и доступных слотов для записи.
      </p>
      {message && <div className="mb-4 rounded-lg bg-green-50 border border-green-200 text-green-700 px-3 py-2 text-sm">{message}</div>}
      {error && <div className="mb-4 rounded-lg bg-red-50 border border-red-200 text-red-700 px-3 py-2 text-sm">{error}</div>}

      {actorType === 'STUDENT' && !tutorIdFromQuery && (
        <div className="bg-white border border-gray-200 rounded-2xl p-4 md:p-5 mb-6">
          <h2 className="font-semibold text-gray-900 mb-3">Выбор преподавателя</h2>
          <input
            value={selectedTutorId}
            onChange={(e) => setSelectedTutorId(e.target.value)}
            placeholder="Введите tutorId для просмотра расписания"
            className="w-full max-w-xl border border-gray-200 rounded-xl px-3 py-2"
          />
        </div>
      )}

      <div className="space-y-6 mb-6">
        <div className="bg-white border border-gray-200 rounded-2xl p-4 md:p-5">
          <h2 className="font-semibold text-gray-900 mb-3">Общий график работы</h2>
          {!weeklyAvailability || weeklyAvailability.length === 0 ? (
            <p className="text-gray-500 text-sm">График работы не заполнен.</p>
          ) : (
            <div className="space-y-2 mb-4">
              {weeklyAvailability.flatMap((item) => item.time_slots || [])
                .sort((a, b) => {
                  const order: Record<string, number> = { MONDAY: 1, TUESDAY: 2, WEDNESDAY: 3, THURSDAY: 4, FRIDAY: 5, SATURDAY: 6, SUNDAY: 7 }
                  return (order[a.day_of_week] || 99) - (order[b.day_of_week] || 99)
                })
                .map((slot) => (
                <div key={slot.id || `${slot.day_of_week}-${slot.start_time}-${slot.end_time}`} className="text-sm text-gray-700">
                  {DAY_LABELS[slot.day_of_week] || slot.day_of_week} {slot.start_time}-{slot.end_time}
                </div>
              ))}
            </div>
          )}

          {canEditTutorSchedule && (
            <>
              <div className="space-y-2">
                {weeklyForm.map((slot, index) => (
                  <div key={`${slot.day_of_week}-${index}`} className="grid grid-cols-1 md:grid-cols-4 gap-2">
                    <select
                      value={slot.day_of_week}
                      onChange={(e) =>
                        setWeeklyForm((prev) =>
                          prev.map((item, i) => (i === index ? { ...item, day_of_week: e.target.value } : item)),
                        )
                      }
                      className="border border-gray-200 rounded-lg px-2 py-2 text-sm"
                    >
                      {DAYS.map((day) => <option key={day} value={day}>{DAY_LABELS[day]}</option>)}
                    </select>
                    <input
                      type="time"
                      value={slot.start_time}
                      onChange={(e) =>
                        setWeeklyForm((prev) =>
                          prev.map((item, i) => (i === index ? { ...item, start_time: e.target.value } : item)),
                        )
                      }
                      className="border border-gray-200 rounded-lg px-2 py-2 text-sm"
                    />
                    <input
                      type="time"
                      value={slot.end_time}
                      onChange={(e) =>
                        setWeeklyForm((prev) =>
                          prev.map((item, i) => (i === index ? { ...item, end_time: e.target.value } : item)),
                        )
                      }
                      className="border border-gray-200 rounded-lg px-2 py-2 text-sm"
                    />
                    <button
                      onClick={() => setWeeklyForm((prev) => prev.filter((_, i) => i !== index))}
                      className="border border-red-200 text-red-700 rounded-lg px-2 py-2 text-sm hover:bg-red-50"
                    >
                      Удалить
                    </button>
                  </div>
                ))}
              </div>
              <div className="mt-3 flex flex-wrap gap-2">
                <button
                  onClick={() => {
                    if (weeklyForm.length >= 7) return
                    setWeeklyForm((prev) => [...prev, { day_of_week: 'MONDAY', start_time: '10:00', end_time: '11:00' }])
                  }}
                  className="px-3 py-2 rounded-lg border border-gray-200 text-sm hover:bg-gray-50"
                >
                  Добавить день
                </button>
                <button
                  onClick={async () => {
                    try {
                      setError(null)
                      if (weeklyAvailability && weeklyAvailability.length > 0) {
                        await updateWeeklyAvailability(weeklyAvailability[0].id, weeklyForm.slice(0, 7))
                      } else {
                        await createWeeklyAvailability(weeklyForm.slice(0, 7))
                      }
                      setMessage('Общий график сохранен')
                      await refetchWeekly()
                    } catch (err) {
                      setError(err instanceof Error ? err.message : 'Ошибка сохранения общего графика')
                    }
                  }}
                  className="px-3 py-2 rounded-lg bg-blue-600 text-white text-sm hover:bg-blue-700"
                >
                  Сохранить график
                </button>
              </div>
            </>
          )}
        </div>

        <div className="bg-white border border-gray-200 rounded-2xl p-4 md:p-5">
          <h2 className="font-semibold text-gray-900 mb-3">Слоты для записи</h2>

          {canEditTutorSchedule && (
            <div className="grid grid-cols-1 md:grid-cols-5 gap-2 mb-4">
              <select
                value={slotForm.day_of_week}
                onChange={(e) => setSlotForm((prev) => ({ ...prev, day_of_week: e.target.value }))}
                className="border border-gray-200 rounded-lg px-2 py-2 text-sm"
              >
                {DAYS.map((day) => <option key={day} value={day}>{DAY_LABELS[day]}</option>)}
              </select>
              <input
                type="time"
                value={slotForm.start_time}
                onChange={(e) => setSlotForm((prev) => ({ ...prev, start_time: e.target.value }))}
                className="border border-gray-200 rounded-lg px-2 py-2 text-sm"
              />
              <input
                type="time"
                value={slotForm.end_time}
                onChange={(e) => setSlotForm((prev) => ({ ...prev, end_time: e.target.value }))}
                className="border border-gray-200 rounded-lg px-2 py-2 text-sm"
              />
              <label className="inline-flex items-center gap-2 border border-gray-200 rounded-lg px-2 py-2 text-sm">
                <input
                  type="checkbox"
                  checked={slotForm.active}
                  onChange={(e) => setSlotForm((prev) => ({ ...prev, active: e.target.checked }))}
                />
                Активен
              </label>
              <button
                onClick={async () => {
                  try {
                    setError(null)
                    await createAvailabilitySlot(slotForm)
                    setMessage('Слот добавлен')
                    await refetchSlots()
                    await refetchSlotInstances()
                  } catch (err) {
                    setError(err instanceof Error ? err.message : 'Ошибка добавления слота')
                  }
                }}
                className="px-3 py-2 rounded-lg bg-blue-600 text-white text-sm hover:bg-blue-700"
              >
                Добавить
              </button>
            </div>
          )}

          {canEditTutorSchedule && availabilitySlots && availabilitySlots.length > 0 && (
            <div className="space-y-2 mb-4">
              {availabilitySlots.map((slot) => (
                <div key={slot.id} className="border border-gray-200 rounded-lg p-2 text-xs space-y-2">
                  {editingAvailabilityId === slot.id ? (
                    <div className="grid grid-cols-1 md:grid-cols-5 gap-2">
                      <select
                        value={editingAvailabilityForm.day_of_week}
                        onChange={(e) => setEditingAvailabilityForm((prev) => ({ ...prev, day_of_week: e.target.value }))}
                        className="border border-gray-200 rounded-lg px-2 py-1 text-xs"
                      >
                        {DAYS.map((day) => <option key={day} value={day}>{DAY_LABELS[day]}</option>)}
                      </select>
                      <input
                        type="time"
                        value={editingAvailabilityForm.start_time}
                        onChange={(e) => setEditingAvailabilityForm((prev) => ({ ...prev, start_time: e.target.value }))}
                        className="border border-gray-200 rounded-lg px-2 py-1 text-xs"
                      />
                      <input
                        type="time"
                        value={editingAvailabilityForm.end_time}
                        onChange={(e) => setEditingAvailabilityForm((prev) => ({ ...prev, end_time: e.target.value }))}
                        className="border border-gray-200 rounded-lg px-2 py-1 text-xs"
                      />
                      <label className="inline-flex items-center gap-1 border border-gray-200 rounded-lg px-2 py-1 text-xs">
                        <input
                          type="checkbox"
                          checked={editingAvailabilityForm.active}
                          onChange={(e) => setEditingAvailabilityForm((prev) => ({ ...prev, active: e.target.checked }))}
                        />
                        Активен
                      </label>
                      <div className="flex gap-1">
                        <button
                          onClick={async () => {
                            try {
                              await updateAvailabilitySlot(slot.id, editingAvailabilityForm)
                              setEditingAvailabilityId(null)
                              await refetchSlots()
                              await refetchSlotInstances()
                            } catch (err) {
                              setError(err instanceof Error ? err.message : 'Ошибка обновления слота')
                            }
                          }}
                          className="px-2 py-1 rounded border border-blue-200 text-blue-700 hover:bg-blue-50"
                        >
                          Сохранить
                        </button>
                        <button
                          onClick={() => setEditingAvailabilityId(null)}
                          className="px-2 py-1 rounded border border-gray-200 hover:bg-gray-50"
                        >
                          Отмена
                        </button>
                      </div>
                    </div>
                  ) : (
                    <div className="flex items-center justify-between gap-2">
                      <span>
                        {DAY_LABELS[slot.day_of_week] || slot.day_of_week}: {slot.start_time}-{slot.end_time} · {slot.active ? 'Активен' : 'Неактивен'}
                      </span>
                      <div className="flex gap-1">
                        <button
                          onClick={() => {
                            setEditingAvailabilityId(slot.id)
                            setEditingAvailabilityForm({
                              day_of_week: slot.day_of_week,
                              start_time: slot.start_time,
                              end_time: slot.end_time,
                              active: slot.active,
                            })
                          }}
                          className="px-2 py-1 rounded border border-gray-200 hover:bg-gray-50"
                        >
                          Изменить
                        </button>
                        <button
                          onClick={async () => {
                            try {
                              await deleteAvailabilitySlot(slot.id)
                              await refetchSlots()
                              await refetchSlotInstances()
                            } catch (err) {
                              setError(err instanceof Error ? err.message : 'Ошибка удаления слота')
                            }
                          }}
                          className="px-2 py-1 rounded border border-red-200 text-red-700 hover:bg-red-50"
                        >
                          Удалить
                        </button>
                      </div>
                    </div>
                  )}
                </div>
              ))}
            </div>
          )}

          {!slotInstances || slotInstances.length === 0 ? (
            <p className="text-gray-500 text-sm">Нет доступных слотов на ближайшие 30 дней.</p>
          ) : (
            <div className="space-y-3">
              {Object.entries(groupedByDate)
                .sort(([a], [b]) => {
                  
                  const dateA = new Date(a)
                  const dateB = new Date(b)
                  if (Number.isNaN(dateA.getTime()) || Number.isNaN(dateB.getTime())) {
                    return 0
                  }
                  return dateA.getTime() - dateB.getTime()
                })
                .map(([date, slots]) => (
                <div key={date} className="border border-gray-200 rounded-lg p-3">
                  <div className="text-sm font-medium text-gray-800 mb-2">
                    {formatDate(date)}
                  </div>
                  <div className="space-y-2">
                    {slots.map((slot) => {
                      const startLabel = extractTimeFromBackend(slot.startTime)
                      const endLabel = extractTimeFromBackend(slot.endTime)
                      return (
                      <div key={slot.id} className="flex items-center justify-between gap-2 text-sm">
                        <span>{startLabel} – {endLabel}</span>
                        {actorType === 'STUDENT' && (
                          <button
                            type="button"
                            disabled={isBookingNow}
                            onClick={() => {
                              setSelectedSlotInstance(slot)
                              setIsBookingConfirmOpen(true)
                            }}
                            className="px-3 py-1 rounded-lg bg-blue-600 text-white hover:bg-blue-700 disabled:opacity-50"
                          >
                            Забронировать
                          </button>
                        )}
                      </div>
                    )
                    })}
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>
      </div>

      <ConfirmDialog
        open={isBookingConfirmOpen}
        title="Подтверждение бронирования"
        message="Забронировать выбранный слот?"
        confirmText="Забронировать"
        cancelText="Отмена"
        onCancel={() => {
          setIsBookingConfirmOpen(false)
          setSelectedSlotInstance(null)
        }}
        onConfirm={async () => {
          if (!selectedSlotInstance) return
          setIsBookingConfirmOpen(false)
          try {
            setIsBookingNow(true)
            setError(null)
            await createBookingFromSlot({ slot_instance_id: selectedSlotInstance.id })
            setMessage('Бронирование успешно создано')
            await refetchSlotInstances()
          } catch (err) {
            const text = err instanceof Error ? err.message : 'Ошибка бронирования'
            if (text.includes('TIME_ALREADY_BOOKED')) {
              setError('К сожалению, этот слот уже заняли')
              await refetchSlotInstances()
            } else {
              setError(text)
            }
          } finally {
            setIsBookingNow(false)
            setSelectedSlotInstance(null)
          }
        }}
      />
    </div>
  )
}

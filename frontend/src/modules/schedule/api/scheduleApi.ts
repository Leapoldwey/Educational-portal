import { scheduleClient } from '@/shared/api/clients'

const PREFIX = '/api/v1'

export type BookingStatus = 'PENDING' | 'CONFIRMED' | 'REJECTED' | 'CANCELLED'

export interface BookingDto {
  id: string
  tutor_id: string
  student_id: string
  start_time: string
  end_time: string
  status: BookingStatus
  meeting_url?: string
}

export interface UpdatingBookingRequest {
  start_time?: string
  end_time?: string
}

export interface CreatingBookingRequest {
  counterparty_id: string
  start_time: string
  end_time: string
}

export interface PageBookingDto {
  totalElements: number
  totalPages: number
  size: number
  content: BookingDto[]
  number: number
  first: boolean
  last: boolean
  empty: boolean
}

export interface AvailabilitySlotDto {
  id: string
  tutor_id: string
  day_of_week: string
  start_time: string
  end_time: string
  active: boolean
}

export interface WeeklyTimeSlotDto {
  id?: string
  day_of_week: string
  start_time: string
  end_time: string
}

export interface WeeklyAvailabilityDto {
  id: string
  tutor_id: string
  time_slots: WeeklyTimeSlotDto[]
}

export interface CreateAvailabilitySlotRequest {
  day_of_week: string
  start_time: string
  end_time: string
  active: boolean
}

export interface CreateFromSlotRequest {
  slot_instance_id: string
}

export interface SlotInstanceDto {
  id: string
  availability_slot_id: string
  date: string
  startTime: string
  endTime: string
  status: 'AVAILABLE' | 'BOOKED' | string
}

export interface StudentReminderDto {
  id: string
  student_id: string
  start_time: string
  end_time: string
  title: string
  note?: string
}

export interface CreateStudentReminderRequest {
  start_time?: string
  end_time?: string
  title: string
  note?: string
}

export async function getStudentBookings(studentId: string, page = 0, size = 20) {
  const params = new URLSearchParams({ page: page.toString(), size: size.toString() })
  const { data } = await scheduleClient.get<PageBookingDto>(`${PREFIX}/bookings/student/${studentId}?${params}`)
  return data
}

export async function getTutorBookings(tutorId: string, page = 0, size = 20) {
  const params = new URLSearchParams({ page: page.toString(), size: size.toString() })
  const { data } = await scheduleClient.get<PageBookingDto>(`${PREFIX}/bookings/tutor/${tutorId}?${params}`)
  return data
}

export async function getConfirmedTutorBookings(tutorId: string, page = 0, size = 20) {
  const params = new URLSearchParams({ page: page.toString(), size: size.toString() })
  const { data } = await scheduleClient.get<PageBookingDto>(`${PREFIX}/bookings/confirmed-for-tutor/${tutorId}?${params}`)
  return data
}

export async function getConfirmedStudentBookings(studentId: string, page = 0, size = 20) {
  const params = new URLSearchParams({ page: page.toString(), size: size.toString() })
  const { data } = await scheduleClient.get<PageBookingDto>(`${PREFIX}/bookings/confirmed-for-student/${studentId}?${params}`)
  return data
}

export async function getCompletedTutorBookings(tutorId: string, page = 0, size = 20) {
  const params = new URLSearchParams({ page: page.toString(), size: size.toString() })
  const { data } = await scheduleClient.get<PageBookingDto>(`${PREFIX}/bookings/completed-for-tutor/${tutorId}?${params}`)
  return data
}

export async function getCompletedStudentBookings(studentId: string, page = 0, size = 20) {
  const params = new URLSearchParams({ page: page.toString(), size: size.toString() })
  const { data } = await scheduleClient.get<PageBookingDto>(`${PREFIX}/bookings/completed-for-student/${studentId}?${params}`)
  return data
}

export async function getCanceledTutorBookings(tutorId: string, page = 0, size = 20) {
  const params = new URLSearchParams({ page: page.toString(), size: size.toString() })
  const { data } = await scheduleClient.get<PageBookingDto>(`${PREFIX}/bookings/canceled-for-tutor/${tutorId}?${params}`)
  return data
}

export async function getCanceledStudentBookings(studentId: string, page = 0, size = 20) {
  const params = new URLSearchParams({ page: page.toString(), size: size.toString() })
  const { data } = await scheduleClient.get<PageBookingDto>(`${PREFIX}/bookings/canceled-for-student/${studentId}?${params}`)
  return data
}

export async function getTutorAvailabilitySlots(tutorId: string) {
  const { data } = await scheduleClient.get<{ content: AvailabilitySlotDto[] }>(
    `${PREFIX}/availability/by-tutor/${tutorId}`,
    { params: { page: 0, size: 200 } },
  )
  return data.content || []
}

export async function getAvailableSlotInstancesByTutor(
  tutorId: string,
  from: string,
  to: string,
  page = 0,
  size = 200,
) {
  const { data } = await scheduleClient.get<{ content: any[] }>(
    `${PREFIX}/availability/available/by-tutor/${tutorId}`,
    { params: { from, to, page, size } },
  )
  const list = (data.content || []).map((item) => ({
    id: item.id,
    availability_slot_id: item.availability_slot_id || item.availabilitySlotId,
    date: item.date,
    startTime: item.startTime || item.start_time,
    endTime: item.endTime || item.end_time,
    status: item.status,
  })) as SlotInstanceDto[]
  return list
}

export async function createAvailabilitySlot(payload: CreateAvailabilitySlotRequest) {
  const { data } = await scheduleClient.post<AvailabilitySlotDto>(`${PREFIX}/availability`, payload)
  return data
}

export async function updateAvailabilitySlot(id: string, payload: Partial<CreateAvailabilitySlotRequest>) {
  const { data } = await scheduleClient.put<AvailabilitySlotDto>(`${PREFIX}/availability/${id}`, payload)
  return data
}

export async function deleteAvailabilitySlot(id: string) {
  await scheduleClient.delete(`${PREFIX}/availability/${id}`)
}

export async function getMyTutorWeeklyAvailability(tutorId: string) {
  const { data } = await scheduleClient.get<{ content: WeeklyAvailabilityDto[] }>(
    `${PREFIX}/weekly/by-tutor/${tutorId}`,
    { params: { page: 0, size: 50 } },
  )
  return data.content || []
}

export async function createWeeklyAvailability(time_slots: WeeklyTimeSlotDto[]) {
  const { data } = await scheduleClient.post<WeeklyAvailabilityDto>(`${PREFIX}/weekly`, { time_slots })
  return data
}

export async function updateWeeklyAvailability(id: string, time_slots: WeeklyTimeSlotDto[]) {
  const { data } = await scheduleClient.put<WeeklyAvailabilityDto>(`${PREFIX}/weekly/${id}`, { time_slots })
  return data
}

export async function createBookingFromSlot(payload: CreateFromSlotRequest) {
  const { data } = await scheduleClient.post<BookingDto>(`${PREFIX}/bookings/fromSlot`, payload)
  return data
}

export async function confirmBooking(bookingId: string) {
  const { data } = await scheduleClient.post<BookingDto>(`${PREFIX}/bookings/confirm/${bookingId}`)
  return data
}

export async function rejectBooking(bookingId: string) {
  const { data } = await scheduleClient.post<BookingDto>(`${PREFIX}/bookings/reject/${bookingId}`)
  return data
}

export async function cancelBooking(bookingId: string, actorType: 'STUDENT' | 'TUTOR') {
  const { data } = await scheduleClient.post<BookingDto>(
    `${PREFIX}/bookings/cancel/${bookingId}`,
    undefined,
    { headers: { 'X-Actor-Type': actorType } },
  )
  return data
}

export async function updateBooking(bookingId: string, payload: UpdatingBookingRequest, actorType: 'STUDENT' | 'TUTOR') {
  const { data } = await scheduleClient.put<BookingDto>(`${PREFIX}/bookings/${bookingId}`, payload, {
    headers: { 'X-Actor-Type': actorType },
  })
  return data
}

export async function createBooking(payload: CreatingBookingRequest, actorType: 'STUDENT' | 'TUTOR') {
  const { data } = await scheduleClient.post<BookingDto>(`${PREFIX}/bookings`, payload, {
    headers: { 'X-Actor-Type': actorType },
  })
  return data
}

export async function getMyStudentReminders(page = 0, size = 20) {
  const { data } = await scheduleClient.get<{ content: StudentReminderDto[] }>(
    `${PREFIX}/reminders/by-student`,
    { params: { page, size } },
  )
  return data.content || []
}

export interface UpdateStudentReminderRequest {
  start_time?: string
  end_time?: string
  title?: string
  note?: string
}

export async function createStudentReminder(payload: CreateStudentReminderRequest) {
  const { data } = await scheduleClient.post<StudentReminderDto>(`${PREFIX}/reminders`, payload)
  return data
}

export async function updateStudentReminder(reminderId: string, payload: UpdateStudentReminderRequest) {
  const { data } = await scheduleClient.put<StudentReminderDto>(`${PREFIX}/reminders/${reminderId}`, payload)
  return data
}

export async function deleteStudentReminder(reminderId: string) {
  await scheduleClient.delete(`${PREFIX}/reminders/${reminderId}`)
}

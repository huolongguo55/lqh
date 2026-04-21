import type { AppointmentSlotResponse } from '@/types/appointment'

export const getSlotsByDate = (
  slots: AppointmentSlotResponse[],
  selectedDate: string
): AppointmentSlotResponse[] => slots.filter((slot) => slot.date === selectedDate)

export const getInitialSlotDate = (
  slots: Array<{ date: string }>,
  fallbackDate: string
): string => slots[0]?.date || fallbackDate

export const addDaysToDateValue = (dateValue: string, days: number): string => {
  const date = new Date(`${dateValue}T00:00:00`)
  date.setDate(date.getDate() + days)
  const year = date.getFullYear()
  const month = `${date.getMonth() + 1}`.padStart(2, '0')
  const day = `${date.getDate()}`.padStart(2, '0')
  return `${year}-${month}-${day}`
}

export const mergeSlotsForDate = (
  currentSlots: AppointmentSlotResponse[],
  selectedDate: string,
  queriedSlots: AppointmentSlotResponse[]
): AppointmentSlotResponse[] => [
  ...currentSlots.filter((slot) => slot.date !== selectedDate),
  ...queriedSlots
]

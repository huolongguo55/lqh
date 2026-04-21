import { describe, expect, it } from 'vitest'
import {
  addDaysToDateValue,
  getInitialSlotDate,
  getSlotsByDate,
  mergeSlotsForDate
} from './slotDateNavigation'
import type { AppointmentSlotResponse } from '@/types/appointment'

const buildSlot = (date: string, time: string, status: AppointmentSlotResponse['status'] = 'available'): AppointmentSlotResponse => ({
  date,
  time,
  status,
  booked_count: 0,
  capacity: 8
})

describe('slot date navigation', () => {
  it('filters slots for one selected date', () => {
    const slots = [
      buildSlot('2026-04-22', '08:00'),
      buildSlot('2026-04-23', '09:00'),
      buildSlot('2026-04-22', '10:00')
    ]

    expect(getSlotsByDate(slots, '2026-04-22').map((slot) => slot.time)).toEqual(['08:00', '10:00'])
  })

  it('uses the first slot date as the initial selected date', () => {
    expect(getInitialSlotDate([buildSlot('2026-04-24', '08:00')], '2026-04-22')).toBe('2026-04-24')
    expect(getInitialSlotDate([], '2026-04-22')).toBe('2026-04-22')
  })

  it('moves date values by whole days', () => {
    expect(addDaysToDateValue('2026-04-22', 1)).toBe('2026-04-23')
    expect(addDaysToDateValue('2026-04-22', -1)).toBe('2026-04-21')
  })

  it('replaces cached slots only for the queried date', () => {
    const currentSlots = [
      buildSlot('2026-04-22', '08:00'),
      buildSlot('2026-04-23', '09:00')
    ]
    const queriedSlots = [
      buildSlot('2026-04-22', '14:00'),
      buildSlot('2026-04-22', '15:00', 'full')
    ]

    expect(mergeSlotsForDate(currentSlots, '2026-04-22', queriedSlots)).toEqual([
      buildSlot('2026-04-23', '09:00'),
      buildSlot('2026-04-22', '14:00'),
      buildSlot('2026-04-22', '15:00', 'full')
    ])
  })
})

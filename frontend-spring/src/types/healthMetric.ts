import type { PageResponse } from './api'

export interface HealthMetricItem {
  id: string
  student_id: number
  height: number
  weight: number
  bmi: number
  recorded_at: string
}

export type HealthMetricListResponse = PageResponse<HealthMetricItem>

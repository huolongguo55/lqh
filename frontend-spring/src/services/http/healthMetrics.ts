import type { HealthMetricItem, HealthMetricListResponse } from '@/types/healthMetric'
import { request } from './apiClient'

export const healthMetricsService = {
  mine(params?: Record<string, unknown>): Promise<HealthMetricListResponse> {
    return request.get<HealthMetricListResponse>('/health-metrics/mine', { params }).then((response) => {
      if (!response.data) {
        throw new Error('获取健康指标历史失败')
      }
      return response.data
    })
  },
  create(payload: { height: number; weight: number }): Promise<HealthMetricItem> {
    return request.post<HealthMetricItem>('/health-metrics/mine', payload).then((response) => {
      if (!response.data) {
        throw new Error('保存健康指标失败')
      }
      return response.data
    })
  }
}

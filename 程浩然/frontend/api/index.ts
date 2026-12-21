import { request } from '../../../common/api/request'

/** 客房预定模块接口封装（程浩然）。 */
export interface Availability {
  roomTypeId: number; typeName: string; basePrice: number; capacity: number
  totalRooms: number; reservedRooms: number; occupiedRooms: number; availableRooms: number
}
export interface Reservation {
  reservationId: number; customerId: number; customerName: string
  roomTypeId: number; roomTypeName: string; roomCount: number
  plannedCheckIn: string; plannedCheckOut: string; holdDeadline: string
  status: string; createdAt: string
}
export interface Option { id: number; label: string }

export function listAvailability(start: string, end: string): Promise<Availability[]> {
  return request<Availability[]>(
    `/api/reservation/availability?start=${encodeURIComponent(start)}&end=${encodeURIComponent(end)}`)
}
export function listReservations(keyword = '', status = ''): Promise<Reservation[]> {
  const q = new URLSearchParams()
  if (keyword) q.set('keyword', keyword)
  if (status) q.set('status', status)
  return request<Reservation[]>(`/api/reservation/reservations?${q}`)
}
export function createReservation(body: Record<string, unknown>): Promise<Reservation> {
  return request<Reservation>('/api/reservation/reservations',
    { method: 'POST', body: JSON.stringify(body) })
}
export function cancelReservation(id: number): Promise<void> {
  return request<void>(`/api/reservation/reservations/${id}/cancel`, { method: 'POST' })
}
export function expireOverdue(): Promise<number> {
  return request<number>('/api/reservation/expire-overdue', { method: 'POST' })
}
/** 顾客与房型下拉数据来自基础数据模块的公开接口。 */
export async function listCustomerOptions(): Promise<Option[]> {
  const rows = await request<Array<Record<string, unknown>>>('/api/basic-data/customers')
  return rows.map((r) => ({ id: Number(r.customerId), label: `${r.name}（${r.phone}）` }))
}
export async function listRoomTypeOptions(): Promise<Option[]> {
  const rows = await request<Array<Record<string, unknown>>>('/api/basic-data/room-types')
  return rows.filter((r) => r.status === 'ENABLED')
    .map((r) => ({ id: Number(r.roomTypeId), label: `${r.typeName} ¥${r.basePrice}/晚` }))
}

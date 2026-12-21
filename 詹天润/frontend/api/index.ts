import { request } from '../../../common/api/request'

/** 统计与投诉模块接口封装（詹天润）。 */
export interface RoomStatus {
  roomId: number; roomNo: string; floor: number; roomTypeName: string
  cleanStatus: string; status: string; occupied: boolean
  guestName: string | null; available: boolean
}
export interface Revenue {
  period: string; settlementTotal: number; refundTotal: number; revenue: number
}
export interface Complaint {
  complaintId: number; customerId: number; customerName: string
  checkInId: number | null; roomId: number | null; roomNo: string | null
  content: string; status: string; handlerName: string | null
  result: string | null; createdAt: string; handledAt: string | null
}
export interface Option { id: number; label: string }

const base = '/api/statistics-complaint'
export function roomStatuses(availableOnly = false): Promise<RoomStatus[]> {
  return request<RoomStatus[]>(`${base}/room-statuses?availableOnly=${availableOnly}`)
}
export function availableRooms(start: string, end: string): Promise<RoomStatus[]> {
  return request<RoomStatus[]>(
    `${base}/available-rooms?start=${encodeURIComponent(start)}&end=${encodeURIComponent(end)}`)
}
export function monthsOfYear(year: number): Promise<Revenue[]> {
  return request<Revenue[]>(`${base}/revenue/months-of-year?year=${year}`)
}
export function yearlyRevenue(year: number): Promise<Revenue> {
  return request<Revenue>(`${base}/revenue/yearly?year=${year}`)
}
export function listComplaints(status = ''): Promise<Complaint[]> {
  return request<Complaint[]>(`${base}/complaints${status ? `?status=${status}` : ''}`)
}
export function createComplaint(body: Record<string, unknown>): Promise<Complaint> {
  return request<Complaint>(`${base}/complaints`, { method: 'POST', body: JSON.stringify(body) })
}
export function handleComplaint(id: number, body: Record<string, unknown>): Promise<Complaint> {
  return request<Complaint>(`${base}/complaints/${id}/handle`,
    { method: 'POST', body: JSON.stringify(body) })
}
export async function listCustomerOptions(): Promise<Option[]> {
  const rows = await request<Array<Record<string, unknown>>>('/api/basic-data/customers')
  return rows.map((r) => ({ id: Number(r.customerId), label: `${r.name}（${r.phone}）` }))
}
export async function listUserOptions(): Promise<Option[]> {
  const rows = await request<Array<Record<string, unknown>>>('/api/basic-data/users')
  return rows.filter((r) => r.status === 'ENABLED')
    .map((r) => ({ id: Number(r.userId), label: `${r.realName}（${r.username}）` }))
}

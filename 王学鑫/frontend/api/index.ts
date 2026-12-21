import { request } from '../../../common/api/request'

/** 房价与查询模块接口封装（王学鑫）。 */
export interface PriceRule {
  ruleId: number; roomTypeId: number; roomTypeName: string
  startDate: string; endDate: string; memberLevel: string | null
  nightlyPrice: number; priority: number
}
export interface Quote {
  roomTypeId: number; roomTypeName: string; date: string
  memberLevel: string; nightlyPrice: number; source: string
}
export interface StayHistory {
  checkInId: number; customerName: string; checkInTime: string
  expectedCheckOut: string; actualCheckOut: string | null; status: string
  settlementAmount: number | null; roomNos: string | null
}
export interface Occupancy {
  startDate: string; endDate: string; days: number; enabledRooms: number
  occupiedRoomNights: number; totalRoomNights: number; occupancyRate: number
}
export interface Option { id: number; label: string }

const base = '/api/pricing-query'
export function listRules(): Promise<PriceRule[]> {
  return request<PriceRule[]>(`${base}/price-rules`)
}
export function createRule(body: Record<string, unknown>): Promise<PriceRule> {
  return request<PriceRule>(`${base}/price-rules`, { method: 'POST', body: JSON.stringify(body) })
}
export function deleteRule(id: number): Promise<void> {
  return request<void>(`${base}/price-rules/${id}`, { method: 'DELETE' })
}
export function quote(roomTypeId: number, date: string, memberLevel: string): Promise<Quote> {
  return request<Quote>(`${base}/quote?roomTypeId=${roomTypeId}&date=${date}&memberLevel=${memberLevel}`)
}
export function stayHistory(keyword = ''): Promise<StayHistory[]> {
  return request<StayHistory[]>(`${base}/stay-history?keyword=${encodeURIComponent(keyword)}`)
}
export function currentGuests(keyword = ''): Promise<StayHistory[]> {
  return request<StayHistory[]>(`${base}/current-guests?keyword=${encodeURIComponent(keyword)}`)
}
export function occupancy(start: string, end: string): Promise<Occupancy> {
  return request<Occupancy>(`${base}/occupancy?start=${start}&end=${end}`)
}
export async function listRoomTypeOptions(): Promise<Option[]> {
  const rows = await request<Array<Record<string, unknown>>>('/api/basic-data/room-types')
  return rows.map((r) => ({ id: Number(r.roomTypeId), label: `${r.typeName} 基础价¥${r.basePrice}` }))
}

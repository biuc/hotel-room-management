import { request } from '../../../common/api/request'

/** 前台管理模块接口封装（邹文豪）。 */
export interface CheckIn {
  checkInId: number; customerId: number; customerName: string; reservationId: number | null
  checkInTime: string; expectedCheckOut: string; actualCheckOut: string | null
  status: string; settlementAmount: number | null; roomNos: string | null
}
export interface Bill {
  checkInId: number; roomFeeTotal: number; consumptionTotal: number
  receivable: number; paidTotal: number; balance: number
  roomUses: Array<Record<string, unknown>>
  consumptions: Array<Record<string, unknown>>
  payments: Array<Record<string, unknown>>
}
export interface Option { id: number; label: string }

const base = '/api/front-desk'
const post = <T>(url: string, body?: unknown) =>
  request<T>(url, { method: 'POST', body: body ? JSON.stringify(body) : undefined })

export function listCheckIns(status = ''): Promise<CheckIn[]> {
  return request<CheckIn[]>(`${base}/check-ins${status ? `?status=${status}` : ''}`)
}
export function createCheckIn(body: Record<string, unknown>): Promise<CheckIn> {
  return post<CheckIn>(`${base}/check-ins`, body)
}
export function addPayment(id: number, body: Record<string, unknown>): Promise<unknown> {
  return post(`${base}/check-ins/${id}/payments`, body)
}
export function addConsumption(id: number, body: Record<string, unknown>): Promise<unknown> {
  return post(`${base}/check-ins/${id}/consumptions`, body)
}
export function changeRoom(id: number, body: Record<string, unknown>): Promise<void> {
  return post<void>(`${base}/check-ins/${id}/change-room`, body)
}
export function extendStay(id: number, expectedCheckOut: string): Promise<void> {
  return post<void>(`${base}/check-ins/${id}/extend`, { expectedCheckOut })
}
export function getBill(id: number): Promise<Bill> {
  return request<Bill>(`${base}/check-ins/${id}/bill`)
}
export function checkout(id: number, payMethod: string): Promise<Bill> {
  return post<Bill>(`${base}/check-ins/${id}/checkout`, { payMethod })
}
/** 下拉数据来自基础数据与预订模块的公开接口。 */
export async function listCustomerOptions(): Promise<Option[]> {
  const rows = await request<Array<Record<string, unknown>>>('/api/basic-data/customers')
  return rows.map((r) => ({ id: Number(r.customerId), label: `${r.name}（${r.phone}）` }))
}
export async function listRoomOptions(): Promise<Option[]> {
  const rows = await request<Array<Record<string, unknown>>>('/api/basic-data/rooms')
  return rows.map((r) => ({
    id: Number(r.roomId),
    label: `${r.roomNo} ${r.roomTypeName} ${r.cleanStatus === 'CLEAN' ? '净房' : '脏房'}${r.status === 'ENABLED' ? '' : '（停用）'}`,
  }))
}
export async function listGoodsOptions(): Promise<Option[]> {
  const rows = await request<Array<Record<string, unknown>>>('/api/basic-data/goods')
  return rows.filter((r) => r.status === 'ENABLED')
    .map((r) => ({ id: Number(r.goodsId), label: `${r.goodsName} ¥${r.salePrice} 库存${r.stockQty}` }))
}
export async function listBookedReservationOptions(): Promise<Option[]> {
  const rows = await request<Array<Record<string, unknown>>>('/api/reservation/reservations?status=BOOKED')
  return rows.map((r) => ({
    id: Number(r.reservationId),
    label: `#${r.reservationId} ${r.customerName} ${r.roomTypeName}×${r.roomCount}`,
  }))
}

import { request } from '../../../common/api/request'

/** 房间处理模块接口封装（刘泽阳）。 */
export interface HousekeepingTask {
  taskId: number; roomId: number; roomNo: string; cleanStatus: string
  checkInId: number | null; taskType: string; taskDate: string; status: string
  assigneeId: number | null; assigneeName: string | null
  createdAt: string; completedAt: string | null
}
export interface Option { id: number; label: string }

const base = '/api/housekeeping'
const post = <T>(url: string, body?: unknown) =>
  request<T>(url, { method: 'POST', body: body ? JSON.stringify(body) : undefined })

export function listTasks(status = '', taskType = ''): Promise<HousekeepingTask[]> {
  const q = new URLSearchParams()
  if (status) q.set('status', status)
  if (taskType) q.set('taskType', taskType)
  return request<HousekeepingTask[]>(`${base}/tasks?${q}`)
}
export function createTask(body: Record<string, unknown>): Promise<HousekeepingTask> {
  return post<HousekeepingTask>(`${base}/tasks`, body)
}
export function assignTask(id: number, assigneeId: number): Promise<void> {
  return post<void>(`${base}/tasks/${id}/assign`, { assigneeId })
}
export function startTask(id: number): Promise<void> {
  return post<void>(`${base}/tasks/${id}/start`)
}
export function completeTask(id: number): Promise<void> {
  return post<void>(`${base}/tasks/${id}/complete`)
}
export function generateDailyClean(): Promise<number> {
  return post<number>(`${base}/daily-clean/generate`)
}
export async function listRoomOptions(): Promise<Option[]> {
  const rows = await request<Array<Record<string, unknown>>>('/api/basic-data/rooms')
  return rows.map((r) => ({ id: Number(r.roomId), label: `${r.roomNo} ${r.roomTypeName}` }))
}
export async function listUserOptions(): Promise<Option[]> {
  const rows = await request<Array<Record<string, unknown>>>('/api/basic-data/users')
  return rows.filter((r) => r.status === 'ENABLED')
    .map((r) => ({ id: Number(r.userId), label: `${r.realName}（${r.username}）` }))
}

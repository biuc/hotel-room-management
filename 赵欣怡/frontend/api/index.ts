import { request } from '../../../common/api/request'

/** 基础数据模块接口封装（赵欣怡）：用户权限、顾客、房型、客房、商品。 */
export type Resource =
  | 'users' | 'roles' | 'permissions' | 'customers' | 'room-types' | 'rooms' | 'goods'

export type Row = Record<string, unknown>

const base = '/api/basic-data'

export function listResource(resource: Resource, keyword = ''): Promise<Row[]> {
  const query = keyword ? `?keyword=${encodeURIComponent(keyword)}` : ''
  return request<Row[]>(`${base}/${resource}${query}`)
}

export function createResource(resource: Resource, body: Row): Promise<Row> {
  return request<Row>(`${base}/${resource}`, { method: 'POST', body: JSON.stringify(body) })
}

export function updateResource(resource: Resource, id: unknown, body: Row): Promise<void> {
  return request<void>(`${base}/${resource}/${id}`, { method: 'PUT', body: JSON.stringify(body) })
}

export function updateStatus(resource: Resource, id: unknown, status: string): Promise<void> {
  return request<void>(`${base}/${resource}/${id}/status`, {
    method: 'PATCH',
    body: JSON.stringify({ status }),
  })
}

export function updateCleanStatus(roomId: unknown, cleanStatus: string): Promise<void> {
  return request<void>(`${base}/rooms/${roomId}/clean-status`, {
    method: 'PATCH',
    body: JSON.stringify({ status: cleanStatus }),
  })
}

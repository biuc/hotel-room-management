<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import {
  createResource, listResource, updateCleanStatus, updateResource, updateStatus,
  type Resource, type Row,
} from '../api'

interface Field { key: string; label: string; type?: 'number' | 'password' | 'select'; options?: string[] }
interface Tab {
  resource: Resource; label: string; idKey: string; fields: Field[]; hasStatus?: boolean
}

const statusOptions = ['ENABLED', 'DISABLED']
const tabs: Tab[] = [
  { resource: 'users', label: '用户', idKey: 'userId', hasStatus: true, fields: [
    { key: 'username', label: '账号' }, { key: 'password', label: '密码', type: 'password' },
    { key: 'realName', label: '姓名' }, { key: 'phone', label: '电话' }] },
  { resource: 'roles', label: '角色', idKey: 'roleId', fields: [
    { key: 'roleName', label: '角色名称' }, { key: 'description', label: '说明' }] },
  { resource: 'permissions', label: '权限', idKey: 'permissionId', fields: [
    { key: 'permissionName', label: '权限名称' }, { key: 'permissionCode', label: '权限标识' }] },
  { resource: 'customers', label: '顾客', idKey: 'customerId', fields: [
    { key: 'name', label: '姓名' }, { key: 'phone', label: '电话' },
    { key: 'idCardNo', label: '身份证号' },
    { key: 'memberLevel', label: '会员等级', type: 'select', options: ['NORMAL', 'SILVER', 'GOLD'] }] },
  { resource: 'room-types', label: '房型', idKey: 'roomTypeId', hasStatus: true, fields: [
    { key: 'typeName', label: '房型名称' }, { key: 'basePrice', label: '基础房价', type: 'number' },
    { key: 'capacity', label: '可住人数', type: 'number' }] },
  { resource: 'rooms', label: '客房', idKey: 'roomId', hasStatus: true, fields: [
    { key: 'roomNo', label: '房号' }, { key: 'floor', label: '楼层', type: 'number' },
    { key: 'roomTypeId', label: '房型编号', type: 'number' }] },
  { resource: 'goods', label: '商品', idKey: 'goodsId', hasStatus: true, fields: [
    { key: 'goodsName', label: '商品名称' }, { key: 'salePrice', label: '销售单价', type: 'number' },
    { key: 'stockQty', label: '库存', type: 'number' }] },
]

const active = ref<Tab>(tabs[4])
const rows = ref<Row[]>([])
const keyword = ref('')
const message = ref('')
const editingId = ref<unknown>(null)
const form = reactive<Row>({})

async function load() {
  try {
    rows.value = await listResource(active.value.resource, keyword.value)
    message.value = ''
  } catch (e) {
    rows.value = []
    message.value = e instanceof Error ? e.message : '加载失败，后端是否已启动？'
  }
}

function switchTab(tab: Tab) {
  active.value = tab
  editingId.value = null
  Object.keys(form).forEach((k) => delete form[k])
  load()
}

function startEdit(row: Row) {
  editingId.value = row[active.value.idKey]
  active.value.fields.forEach((f) => { form[f.key] = row[f.key] ?? '' })
  if (active.value.resource === 'users') form.password = ''
}

const OPTIONAL: Record<string, string[]> = {
  users: ['phone'], roles: ['description'], customers: ['idCardNo'],
}
function validate(): string {
  for (const f of active.value.fields) {
    const v = form[f.key]
    const empty = v === undefined || v === null || String(v).trim() === ''
    const optional = (OPTIONAL[active.value.resource] ?? []).includes(f.key)
      || (f.key === 'password' && editingId.value != null)
    if (empty && !optional) return `${f.label}不能为空`
    if (empty) continue
    if (f.type === 'number') {
      const n = Number(v)
      if (Number.isNaN(n)) return `${f.label}必须是数字`
      if (f.key === 'capacity' && n <= 0) return `${f.label}必须大于 0`
      if (n < 0) return `${f.label}不能为负数`
    }
    if (f.key === 'password' && String(v).length < 6) return '密码至少 6 位'
    if (f.key === 'phone' && active.value.resource === 'customers'
        && !/^1[3-9]\d{9}$/.test(String(v))) return '电话格式不正确'
  }
  return ''
}

async function submit() {
  const problem = validate()
  if (problem) {
    message.value = problem
    return
  }
  const body: Row = {}
  active.value.fields.forEach((f) => {
    body[f.key] = f.type === 'number' ? Number(form[f.key]) : form[f.key]
  })
  try {
    if (editingId.value == null) {
      await createResource(active.value.resource, body)
    } else {
      await updateResource(active.value.resource, editingId.value, body)
    }
    editingId.value = null
    Object.keys(form).forEach((k) => delete form[k])
    await load()
  } catch (e) {
    message.value = e instanceof Error ? e.message : '保存失败'
  }
}

async function toggleStatus(row: Row) {
  const next = row.status === 'ENABLED' ? 'DISABLED' : 'ENABLED'
  await updateStatus(active.value.resource, row[active.value.idKey], next)
  await load()
}

async function toggleClean(row: Row) {
  await updateCleanStatus(row.roomId, row.cleanStatus === 'CLEAN' ? 'DIRTY' : 'CLEAN')
  await load()
}

onMounted(load)
</script>

<template>
  <section>
    <h2>基础数据维护</h2>
    <p>负责人：赵欣怡。用户与权限、顾客、房型、客房、商品的维护，删除一律用停用代替。</p>
    <nav>
      <button v-for="tab in tabs" :key="tab.resource"
              :class="{ active: tab.resource === active.resource }"
              @click="switchTab(tab)">{{ tab.label }}</button>
    </nav>
    <p>
      <input v-model="keyword" placeholder="关键字查询" @keyup.enter="load" />
      <button @click="load">查询</button>
    </p>
    <p v-if="message" class="error">{{ message }}</p>
    <table>
      <thead>
        <tr>
          <th v-for="f in active.fields" :key="f.key">{{ f.label }}</th>
          <th v-if="active.resource === 'rooms'">房型 / 清洁状态</th>
          <th v-if="active.hasStatus">状态</th>
          <th>操作</th>
        </tr>
      </thead>
      <tbody>
        <tr v-for="row in rows" :key="String(row[active.idKey])">
          <td v-for="f in active.fields" :key="f.key">
            {{ f.type === 'password' ? '••••••' : row[f.key] }}
          </td>
          <td v-if="active.resource === 'rooms'">
            {{ row.roomTypeName }} / {{ row.cleanStatus === 'CLEAN' ? '净房' : '脏房' }}
            <button @click="toggleClean(row)">切换清洁状态</button>
          </td>
          <td v-if="active.hasStatus">{{ row.status === 'ENABLED' ? '启用' : '停用' }}</td>
          <td>
            <button @click="startEdit(row)">编辑</button>
            <button v-if="active.hasStatus" @click="toggleStatus(row)">
              {{ row.status === 'ENABLED' ? '停用' : '启用' }}
            </button>
          </td>
        </tr>
      </tbody>
    </table>
    <h3>{{ editingId == null ? '新增' : '编辑' }}{{ active.label }}</h3>
    <form @submit.prevent="submit">
      <label v-for="f in active.fields" :key="f.key">
        {{ f.label }}
        <select v-if="f.type === 'select'" v-model="form[f.key]">
          <option v-for="o in f.options" :key="o" :value="o">{{ o }}</option>
        </select>
        <input v-else v-model="form[f.key]" :type="f.type ?? 'text'" />
      </label>
      <button type="submit">保存</button>
      <button v-if="editingId != null" type="button"
              @click="editingId = null">取消编辑</button>
    </form>
    <p class="hint">状态值口径：{{ statusOptions.join(' / ') }}，与 docs/database-design.md 一致。</p>
  </section>
</template>


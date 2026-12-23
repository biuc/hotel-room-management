<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import {
  availableRooms, createComplaint, handleComplaint, listComplaints,
  listCustomerOptions, listUserOptions, monthsOfYear, roomStatuses, yearlyRevenue,
  type Complaint, type Option, type Revenue, type RoomStatus,
} from '../api'

const complaintStatus: Record<string, string> = {
  PENDING: '待处理', PROCESSING: '处理中', DONE: '已处理',
}
const rooms = ref<RoomStatus[]>([])
const months = ref<Revenue[]>([])
const yearTotal = ref<Revenue | null>(null)
const complaints = ref<Complaint[]>([])
const customers = ref<Option[]>([])
const users = ref<Option[]>([])
const message = ref('')
const availableOnly = ref(false)
const year = ref(new Date().getFullYear())
const range = reactive({ start: '', end: '' })
const form = reactive({ customerId: 0, content: '' })
const handle = reactive({ handlerId: 0, result: '' })

async function load() {
  try {
    rooms.value = await roomStatuses(availableOnly.value)
    complaints.value = await listComplaints()
    message.value = ''
  } catch (e) {
    message.value = e instanceof Error ? e.message : '加载失败，后端是否已启动？'
  }
}
async function run(fn: () => Promise<unknown>, okText = '') {
  try {
    await fn()
    await load()
    message.value = okText
  } catch (e) {
    message.value = e instanceof Error ? e.message : '操作失败'
  }
}
function resetRoomFilter() {
  availableOnly.value = false
  range.start = ''
  range.end = ''
  return load()
}
function queryAvailable() {
  if (!range.start || !range.end) {
    message.value = '先选开始和结束时间'
    return
  }
  return run(async () => {
    rooms.value = await availableRooms(`${range.start}:00`, `${range.end}:00`)
  })
}
function roomState(r: RoomStatus): string {
  if (r.status !== 'ENABLED') return '停用'
  if (r.occupied) return `在住（${r.guestName ?? ''}）`
  return r.cleanStatus === 'CLEAN' ? '可入住空房（净房）' : '空房待清洁（脏房）'
}
function submitYear() {
  if (!Number.isInteger(Number(year.value)) || Number(year.value) < 2000 || Number(year.value) > 2100) {
    message.value = '年份不合法'
    return
  }
  return run(async () => {
    months.value = await monthsOfYear(year.value)
    yearTotal.value = await yearlyRevenue(year.value)
  })
}
function submitComplaint() {
  if (!form.content.trim()) {
    message.value = '投诉内容不能为空'
    return
  }
  return run(() => createComplaint(
    { customerId: form.customerId, content: form.content }), '投诉已登记')
}
function submitHandle(complaintId: number) {
  if (!handle.result.trim()) {
    message.value = '处理完成时必须填写处理结果'
    return
  }
  return run(() => handleComplaint(complaintId,
    { handlerId: handle.handlerId, status: 'DONE', result: handle.result }), '投诉已处理')
}
onMounted(async () => {
  await load()
  try {
    customers.value = await listCustomerOptions()
    users.value = await listUserOptions()
    if (customers.value.length) form.customerId = customers.value[0].id
    if (users.value.length) handle.handlerId = users.value[0].id
  } catch { /* 下拉加载失败不影响统计查询 */ }
})
</script>

<template>
  <section>
    <h2>统计与投诉</h2>
    <p>负责人：詹天润。房态与可入住空房、月/年营业额（结算收款 − 退款）、投诉处理。</p>
    <p v-if="message">{{ message }}</p>

    <h3>房间状态</h3>
    <p>
      <label><input v-model="availableOnly" type="checkbox" @change="load" /> 只看可入住空房</label>
      <input v-model="range.start" type="datetime-local" />
      <input v-model="range.end" type="datetime-local" />
      <button @click="queryAvailable">按时段查可入住空房</button>
      <button @click="resetRoomFilter">恢复全部房态</button>
    </p>
    <table>
      <thead><tr><th>房号</th><th>楼层</th><th>房型</th><th>清洁</th><th>启用</th><th>综合状态</th></tr></thead>
      <tbody>
        <tr v-for="r in rooms" :key="r.roomId">
          <td>{{ r.roomNo }}</td><td>{{ r.floor }}</td><td>{{ r.roomTypeName }}</td>
          <td>{{ r.cleanStatus === 'CLEAN' ? '净房' : '脏房' }}</td>
          <td>{{ r.status === 'ENABLED' ? '启用' : '停用' }}</td>
          <td>{{ roomState(r) }}</td>
        </tr>
      </tbody>
    </table>

    <h3>营业额</h3>
    <p>
      <input v-model="year" type="number" /> 年
      <button @click="submitYear">统计</button>
      <span v-if="yearTotal">全年营业额 ¥{{ yearTotal.revenue }}
        （结算 ¥{{ yearTotal.settlementTotal }} − 退款 ¥{{ yearTotal.refundTotal }}）</span>
    </p>
    <table v-if="months.length">
      <thead><tr><th>月份</th><th>结算收款</th><th>退款</th><th>营业额</th></tr></thead>
      <tbody>
        <tr v-for="m in months" :key="m.period">
          <td>{{ m.period }}</td><td>¥{{ m.settlementTotal }}</td>
          <td>¥{{ m.refundTotal }}</td><td>¥{{ m.revenue }}</td>
        </tr>
      </tbody>
    </table>

    <h3>顾客投诉</h3>
    <form @submit.prevent="submitComplaint">
      <label>顾客 <select v-model="form.customerId">
        <option v-for="o in customers" :key="o.id" :value="o.id">{{ o.label }}</option></select></label>
      <label>内容 <input v-model="form.content" placeholder="投诉内容" /></label>
      <button type="submit">登记投诉</button>
    </form>
    <p>
      处理人 <select v-model="handle.handlerId">
        <option v-for="o in users" :key="o.id" :value="o.id">{{ o.label }}</option></select>
      处理结果 <input v-model="handle.result" placeholder="完成处理时填写" />
    </p>
    <table>
      <thead><tr><th>编号</th><th>顾客</th><th>内容</th><th>登记时间</th><th>状态</th>
        <th>处理人</th><th>处理结果</th><th>操作</th></tr></thead>
      <tbody>
        <tr v-for="c in complaints" :key="c.complaintId">
          <td>{{ c.complaintId }}</td><td>{{ c.customerName }}</td><td>{{ c.content }}</td>
          <td>{{ c.createdAt }}</td><td>{{ complaintStatus[c.status] ?? c.status }}</td>
          <td>{{ c.handlerName ?? '' }}</td><td>{{ c.result ?? '' }}</td>
          <td>
            <button v-if="c.status === 'PENDING'" @click="run(() => handleComplaint(c.complaintId,
              { handlerId: handle.handlerId, status: 'PROCESSING' }), '已受理')">受理</button>
            <button v-if="c.status !== 'DONE'" @click="submitHandle(c.complaintId)">
              完成处理</button>
          </td>
        </tr>
      </tbody>
    </table>
  </section>
</template>


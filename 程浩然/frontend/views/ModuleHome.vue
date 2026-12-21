<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import {
  cancelReservation, createReservation, expireOverdue, listAvailability,
  listCustomerOptions, listReservations, listRoomTypeOptions,
  type Availability, type Option, type Reservation,
} from '../api'

const statusText: Record<string, string> = {
  BOOKED: '已预订', CHECKED_IN: '已入住', CANCELLED: '已取消', EXPIRED: '超时取消',
}
const availability = ref<Availability[]>([])
const reservations = ref<Reservation[]>([])
const customers = ref<Option[]>([])
const roomTypes = ref<Option[]>([])
const message = ref('')
const keyword = ref('')
const statusFilter = ref('')
const form = reactive({
  customerId: 0, roomTypeId: 0, roomCount: 1,
  plannedCheckIn: '', plannedCheckOut: '',
})

async function loadAll() {
  try {
    reservations.value = await listReservations(keyword.value, statusFilter.value)
    message.value = ''
  } catch (e) {
    message.value = e instanceof Error ? e.message : '加载失败，后端是否已启动？'
  }
}
async function queryAvailability() {
  if (!form.plannedCheckIn || !form.plannedCheckOut) {
    message.value = '先选计划到店和离店时间'
    return
  }
  try {
    availability.value = await listAvailability(
      `${form.plannedCheckIn}:00`, `${form.plannedCheckOut}:00`)
    message.value = ''
  } catch (e) {
    message.value = e instanceof Error ? e.message : '查询失败'
  }
}
async function submit() {
  if (!form.plannedCheckIn || !form.plannedCheckOut) {
    message.value = '先选计划到店和离店时间'
    return
  }
  if (form.plannedCheckOut <= form.plannedCheckIn) {
    message.value = '离店时间必须晚于到店时间'
    return
  }
  if (!Number.isInteger(Number(form.roomCount)) || Number(form.roomCount) < 1) {
    message.value = '预订间数必须大于 0'
    return
  }
  try {
    await createReservation({
      customerId: form.customerId, roomTypeId: form.roomTypeId,
      roomCount: Number(form.roomCount),
      plannedCheckIn: `${form.plannedCheckIn}:00`,
      plannedCheckOut: `${form.plannedCheckOut}:00`,
    })
    await loadAll()
    await queryAvailability()
  } catch (e) {
    message.value = e instanceof Error ? e.message : '预订失败'
  }
}
async function cancel(row: Reservation) {
  await cancelReservation(row.reservationId)
  await loadAll()
}
async function runExpire() {
  const n = await expireOverdue()
  message.value = `超时检查完成，自动取消 ${n} 笔`
  await loadAll()
}
onMounted(async () => {
  await loadAll()
  try {
    customers.value = await listCustomerOptions()
    roomTypes.value = await listRoomTypeOptions()
    if (customers.value.length) form.customerId = customers.value[0].id
    if (roomTypes.value.length) form.roomTypeId = roomTypes.value[0].id
  } catch { /* 下拉数据加载失败时页面仍可查询预订 */ }
})
</script>

<template>
  <section>
    <h2>客房预定</h2>
    <p>负责人：程浩然。预订按房型锁定数量，到店再分配房号；保留截止为计划到店后 2 小时，超时自动取消。</p>
    <p v-if="message" class="error">{{ message }}</p>

    <h3>登记预订</h3>
    <form @submit.prevent="submit">
      <label>顾客
        <select v-model="form.customerId">
          <option v-for="o in customers" :key="o.id" :value="o.id">{{ o.label }}</option>
        </select>
      </label>
      <label>房型
        <select v-model="form.roomTypeId">
          <option v-for="o in roomTypes" :key="o.id" :value="o.id">{{ o.label }}</option>
        </select>
      </label>
      <label>房间数 <input v-model="form.roomCount" type="number" min="1" /></label>
      <label>计划到店 <input v-model="form.plannedCheckIn" type="datetime-local" /></label>
      <label>计划离店 <input v-model="form.plannedCheckOut" type="datetime-local" /></label>
      <button type="button" @click="queryAvailability">查可预订</button>
      <button type="submit">提交预订</button>
    </form>

    <table v-if="availability.length">
      <thead><tr><th>房型</th><th>基础房价</th><th>总房数</th><th>已预订</th><th>在住占用</th><th>可预订</th></tr></thead>
      <tbody>
        <tr v-for="a in availability" :key="a.roomTypeId">
          <td>{{ a.typeName }}</td><td>¥{{ a.basePrice }}</td><td>{{ a.totalRooms }}</td>
          <td>{{ a.reservedRooms }}</td><td>{{ a.occupiedRooms }}</td><td>{{ a.availableRooms }}</td>
        </tr>
      </tbody>
    </table>

    <h3>预订查询</h3>
    <p>
      <input v-model="keyword" placeholder="顾客姓名或预订编号" @keyup.enter="loadAll" />
      <select v-model="statusFilter">
        <option value="">全部状态</option>
        <option v-for="(label, code) in statusText" :key="code" :value="code">{{ label }}</option>
      </select>
      <button @click="loadAll">查询</button>
      <button @click="runExpire">执行超时检查</button>
    </p>
    <table>
      <thead><tr><th>编号</th><th>顾客</th><th>房型</th><th>房间数</th><th>计划到店</th><th>计划离店</th><th>保留截止</th><th>状态</th><th>操作</th></tr></thead>
      <tbody>
        <tr v-for="r in reservations" :key="r.reservationId">
          <td>{{ r.reservationId }}</td><td>{{ r.customerName }}</td><td>{{ r.roomTypeName }}</td>
          <td>{{ r.roomCount }}</td><td>{{ r.plannedCheckIn }}</td><td>{{ r.plannedCheckOut }}</td>
          <td>{{ r.holdDeadline }}</td><td>{{ statusText[r.status] ?? r.status }}</td>
          <td><button v-if="r.status === 'BOOKED'" @click="cancel(r)">取消预订</button></td>
        </tr>
      </tbody>
    </table>
  </section>
</template>


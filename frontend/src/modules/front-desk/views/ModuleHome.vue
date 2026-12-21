<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import {
  addConsumption, addPayment, changeRoom, checkout, createCheckIn, extendStay,
  getBill, listBookedReservationOptions, listCheckIns, listCustomerOptions,
  listGoodsOptions, listRoomOptions,
  type Bill, type CheckIn, type Option,
} from '../api'

const checkIns = ref<CheckIn[]>([])
const customers = ref<Option[]>([])
const rooms = ref<Option[]>([])
const goods = ref<Option[]>([])
const reservations = ref<Option[]>([])
const message = ref('')
const bill = ref<Bill | null>(null)
const selected = ref<CheckIn | null>(null)
const form = reactive({ customerId: 0, reservationId: 0, roomId: 0, expectedCheckOut: '' })
const action = reactive({
  paymentType: 'DEPOSIT', amount: 0, payMethod: 'WECHAT',
  goodsId: 0, quantity: 1, fromRoomId: 0, toRoomId: 0, extendTo: '',
})

async function load() {
  try {
    checkIns.value = await listCheckIns('STAYING')
    message.value = ''
  } catch (e) {
    message.value = e instanceof Error ? e.message : '加载失败，后端是否已启动？'
  }
}
async function run(fn: () => Promise<unknown>, okText: string) {
  try {
    await fn()
    await load()
    message.value = okText
    if (selected.value) bill.value = await getBill(selected.value.checkInId)
  } catch (e) {
    message.value = e instanceof Error ? e.message : '操作失败'
  }
}
function submitCheckIn() {
  if (!form.customerId || !form.roomId) {
    message.value = '先选顾客和客房'
    return
  }
  if (!form.expectedCheckOut) {
    message.value = '先选预计离店时间'
    return
  }
  return run(() => createCheckIn({
    customerId: form.customerId,
    reservationId: form.reservationId || null,
    roomIds: [form.roomId],
    expectedCheckOut: `${form.expectedCheckOut}:00`,
  }), '入住办理成功')
}
function submitPayment() {
  if (!(Number(action.amount) > 0)) {
    message.value = '金额必须大于 0'
    return
  }
  const checkInId = selected.value?.checkInId
  if (!checkInId) return
  return run(() => addPayment(checkInId,
    { paymentType: action.paymentType, amount: Number(action.amount), payMethod: action.payMethod }), '收款登记成功')
}
function submitConsumption() {
  if (!action.goodsId) {
    message.value = '先选商品'
    return
  }
  if (!Number.isInteger(Number(action.quantity)) || Number(action.quantity) < 1) {
    message.value = '数量必须大于 0'
    return
  }
  const checkInId = selected.value?.checkInId
  if (!checkInId) return
  return run(() => addConsumption(checkInId,
    { goodsId: action.goodsId, quantity: Number(action.quantity) }), '消费登记成功')
}
function submitChangeRoom() {
  if (!action.toRoomId) {
    message.value = '先选目标客房'
    return
  }
  if (!(Number(action.fromRoomId) > 0)) {
    message.value = '先填原房间编号'
    return
  }
  const checkInId = selected.value?.checkInId
  if (!checkInId) return
  return run(() => changeRoom(checkInId,
    { fromRoomId: Number(action.fromRoomId), toRoomId: action.toRoomId }), '换房成功')
}
function submitExtend() {
  if (!action.extendTo) {
    message.value = '先选续住到的时间'
    return
  }
  const checkInId = selected.value?.checkInId
  if (!checkInId) return
  return run(() => extendStay(checkInId, `${action.extendTo}:00`), '续住成功')
}
async function select(row: CheckIn) {
  selected.value = row
  bill.value = await getBill(row.checkInId)
}
onMounted(async () => {
  await load()
  try {
    customers.value = await listCustomerOptions()
    rooms.value = await listRoomOptions()
    goods.value = await listGoodsOptions()
    reservations.value = await listBookedReservationOptions()
    if (customers.value.length) form.customerId = customers.value[0].id
    if (rooms.value.length) { form.roomId = rooms.value[0].id; action.toRoomId = rooms.value[0].id }
    if (goods.value.length) action.goodsId = goods.value[0].id
  } catch { /* 下拉加载失败不影响在住列表 */ }
})
</script>

<template>
  <section>
    <h2>前台管理</h2>
    <p>负责人：邹文豪。入住分房、押金/预收款、客房消费、换房、续住、退房结算。</p>
    <p v-if="message">{{ message }}</p>

    <h3>办理入住</h3>
    <form @submit.prevent="submitCheckIn">
      <label>顾客 <select v-model="form.customerId">
        <option v-for="o in customers" :key="o.id" :value="o.id">{{ o.label }}</option></select></label>
      <label>预订单（可选） <select v-model="form.reservationId">
        <option :value="0">非预订入住</option>
        <option v-for="o in reservations" :key="o.id" :value="o.id">{{ o.label }}</option></select></label>
      <label>客房 <select v-model="form.roomId">
        <option v-for="o in rooms" :key="o.id" :value="o.id">{{ o.label }}</option></select></label>
      <label>预计离店 <input v-model="form.expectedCheckOut" type="datetime-local" /></label>
      <button type="submit">办理入住</button>
    </form>

    <h3>在住客人</h3>
    <table>
      <thead><tr><th>入住单号</th><th>顾客</th><th>房间</th><th>入住时间</th><th>预计离店</th><th>操作</th></tr></thead>
      <tbody>
        <tr v-for="r in checkIns" :key="r.checkInId">
          <td>{{ r.checkInId }}</td><td>{{ r.customerName }}</td><td>{{ r.roomNos }}</td>
          <td>{{ r.checkInTime }}</td><td>{{ r.expectedCheckOut }}</td>
          <td><button @click="select(r)">账单与操作</button></td>
        </tr>
      </tbody>
    </table>

    <div v-if="selected && bill">
      <h3>入住单 #{{ selected.checkInId }} 账单</h3>
      <p>房费 ¥{{ bill.roomFeeTotal }} + 消费 ¥{{ bill.consumptionTotal }}
        = 应收 ¥{{ bill.receivable }}，已收 ¥{{ bill.paidTotal }}，待结 ¥{{ bill.balance }}</p>
      <p>
        <select v-model="action.paymentType">
          <option value="DEPOSIT">押金</option><option value="PREPAY">预收款</option>
        </select>
        <input v-model="action.amount" type="number" min="0" placeholder="金额" />
        <select v-model="action.payMethod">
          <option value="WECHAT">微信</option><option value="ALIPAY">支付宝</option>
          <option value="CASH">现金</option><option value="CARD">刷卡</option>
        </select>
        <button @click="submitPayment">登记收款</button>
      </p>
      <p>
        <select v-model="action.goodsId">
          <option v-for="o in goods" :key="o.id" :value="o.id">{{ o.label }}</option>
        </select>
        <input v-model="action.quantity" type="number" min="1" />
        <button @click="submitConsumption">登记消费</button>
      </p>
      <p>
        换房：从房间编号 <input v-model="action.fromRoomId" type="number" />
        到 <select v-model="action.toRoomId">
          <option v-for="o in rooms" :key="o.id" :value="o.id">{{ o.label }}</option></select>
        <button @click="submitChangeRoom">换房</button>
      </p>
      <p>
        续住到 <input v-model="action.extendTo" type="datetime-local" />
        <button @click="submitExtend">续住</button>
        <button @click="run(async () => { bill = await checkout(selected!.checkInId, action.payMethod); selected = null }, '退房结算完成')">
          退房结算</button>
      </p>
    </div>
  </section>
</template>


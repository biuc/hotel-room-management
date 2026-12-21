<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import {
  createRule, currentGuests, deleteRule, listRoomTypeOptions, listRules,
  occupancy, quote, stayHistory,
  type Occupancy, type Option, type PriceRule, type Quote, type StayHistory,
} from '../api'

const rules = ref<PriceRule[]>([])
const history = ref<StayHistory[]>([])
const guests = ref<StayHistory[]>([])
const roomTypes = ref<Option[]>([])
const quoteResult = ref<Quote | null>(null)
const occupancyResult = ref<Occupancy | null>(null)
const message = ref('')
const keyword = ref('')
const form = reactive({
  roomTypeId: 0, startDate: '', endDate: '', memberLevel: '',
  nightlyPrice: 0, priority: 0,
})
const quoteForm = reactive({ roomTypeId: 0, date: '', memberLevel: 'NORMAL' })
const occForm = reactive({ start: '', end: '' })

async function load() {
  try {
    rules.value = await listRules()
    history.value = await stayHistory(keyword.value)
    guests.value = await currentGuests(keyword.value)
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
function submitRule() {
  if (!form.startDate || !form.endDate) {
    message.value = '先选规则的开始和结束日期'
    return
  }
  if (form.endDate < form.startDate) {
    message.value = '结束日期不能早于开始日期'
    return
  }
  if (String(form.nightlyPrice).trim() === '' || Number(form.nightlyPrice) < 0) {
    message.value = '每晚房价不能为负数'
    return
  }
  return run(() => createRule({
    roomTypeId: form.roomTypeId, startDate: form.startDate, endDate: form.endDate,
    memberLevel: form.memberLevel || null,
    nightlyPrice: Number(form.nightlyPrice), priority: Number(form.priority),
  }), '规则已添加')
}
function submitQuote() {
  if (!quoteForm.date) {
    message.value = '先选试算日期'
    return
  }
  return run(async () => {
    quoteResult.value = await quote(quoteForm.roomTypeId, quoteForm.date, quoteForm.memberLevel)
  })
}
function submitOccupancy() {
  if (!occForm.start || !occForm.end) {
    message.value = '先选统计的开始和结束日期'
    return
  }
  if (occForm.end <= occForm.start) {
    message.value = '结束日期必须晚于开始日期'
    return
  }
  return run(async () => {
    occupancyResult.value = await occupancy(occForm.start, occForm.end)
  })
}
onMounted(async () => {
  await load()
  try {
    roomTypes.value = await listRoomTypeOptions()
    if (roomTypes.value.length) {
      form.roomTypeId = roomTypes.value[0].id
      quoteForm.roomTypeId = roomTypes.value[0].id
    }
  } catch { /* 下拉加载失败不影响查询 */ }
})
</script>

<template>
  <section>
    <h2>房价与查询</h2>
    <p>负责人：王学鑫。房价规则与会员价、入住历史、在店客人、入住率。
      报价口径：会员专属规则 &gt; 时段规则 &gt; 基础房价。</p>
    <p v-if="message">{{ message }}</p>

    <h3>房价规则</h3>
    <form @submit.prevent="submitRule">
      <label>房型 <select v-model="form.roomTypeId">
        <option v-for="o in roomTypes" :key="o.id" :value="o.id">{{ o.label }}</option></select></label>
      <label>开始 <input v-model="form.startDate" type="date" /></label>
      <label>结束 <input v-model="form.endDate" type="date" /></label>
      <label>会员等级 <select v-model="form.memberLevel">
        <option value="">不限等级</option><option value="NORMAL">普通</option>
        <option value="SILVER">银卡</option><option value="GOLD">金卡</option></select></label>
      <label>每晚房价 <input v-model="form.nightlyPrice" type="number" min="0" /></label>
      <label>优先级 <input v-model="form.priority" type="number" /></label>
      <button type="submit">添加规则</button>
    </form>
    <table>
      <thead><tr><th>房型</th><th>日期区间</th><th>会员等级</th><th>每晚房价</th><th>优先级</th><th>操作</th></tr></thead>
      <tbody>
        <tr v-for="r in rules" :key="r.ruleId">
          <td>{{ r.roomTypeName }}</td><td>{{ r.startDate }} ~ {{ r.endDate }}</td>
          <td>{{ r.memberLevel ?? '不限' }}</td><td>¥{{ r.nightlyPrice }}</td><td>{{ r.priority }}</td>
          <td><button @click="run(() => deleteRule(r.ruleId), '规则已删除')">删除</button></td>
        </tr>
      </tbody>
    </table>

    <h3>房价试算</h3>
    <form @submit.prevent="submitQuote">
      <label>房型 <select v-model="quoteForm.roomTypeId">
        <option v-for="o in roomTypes" :key="o.id" :value="o.id">{{ o.label }}</option></select></label>
      <label>日期 <input v-model="quoteForm.date" type="date" /></label>
      <label>会员等级 <select v-model="quoteForm.memberLevel">
        <option value="NORMAL">普通</option><option value="SILVER">银卡</option>
        <option value="GOLD">金卡</option></select></label>
      <button type="submit">试算</button>
      <span v-if="quoteResult">
        {{ quoteResult.roomTypeName }} {{ quoteResult.date }}：
        ¥{{ quoteResult.nightlyPrice }}/晚（{{ quoteResult.source }}）</span>
    </form>

    <h3>入住率</h3>
    <form @submit.prevent="submitOccupancy">
      <label>开始 <input v-model="occForm.start" type="date" /></label>
      <label>结束（不含） <input v-model="occForm.end" type="date" /></label>
      <button type="submit">统计</button>
      <span v-if="occupancyResult">
        {{ occupancyResult.days }} 天 × {{ occupancyResult.enabledRooms }} 间启用客房，
        入住 {{ occupancyResult.occupiedRoomNights }} 客房夜 /
        {{ occupancyResult.totalRoomNights }}，入住率
        {{ (occupancyResult.occupancyRate * 100).toFixed(1) }}%</span>
    </form>

    <h3>在店客人 / 入住历史</h3>
    <p><input v-model="keyword" placeholder="顾客姓名或电话" @keyup.enter="load" />
      <button @click="load">查询</button></p>
    <table>
      <thead><tr><th>入住单号</th><th>顾客</th><th>房间</th><th>入住</th><th>预计离店</th>
        <th>实际退房</th><th>状态</th><th>结算金额</th></tr></thead>
      <tbody>
        <tr v-for="r in history" :key="r.checkInId">
          <td>{{ r.checkInId }}</td><td>{{ r.customerName }}</td><td>{{ r.roomNos }}</td>
          <td>{{ r.checkInTime }}</td><td>{{ r.expectedCheckOut }}</td>
          <td>{{ r.actualCheckOut ?? '' }}</td>
          <td>{{ r.status === 'STAYING' ? '在店' : '已退房' }}</td>
          <td>{{ r.settlementAmount ?? '' }}</td>
        </tr>
      </tbody>
    </table>
    <p>当前在店 {{ guests.length }} 单。</p>
  </section>
</template>


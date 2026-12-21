<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import {
  assignTask, completeTask, createTask, generateDailyClean, listRoomOptions,
  listTasks, listUserOptions, startTask,
  type HousekeepingTask, type Option,
} from '../api'

const typeText: Record<string, string> = {
  CHECK: '退房检查', CLEAN: '退房清洁', DAILY_CLEAN: '每日在住清洁',
}
const statusText: Record<string, string> = {
  PENDING: '待处理', PROCESSING: '处理中', DONE: '已完成',
}
const tasks = ref<HousekeepingTask[]>([])
const rooms = ref<Option[]>([])
const users = ref<Option[]>([])
const message = ref('')
const statusFilter = ref('')
const typeFilter = ref('')
const form = reactive({ roomId: 0, taskType: 'CLEAN', assigneeId: 0 })

async function load() {
  try {
    tasks.value = await listTasks(statusFilter.value, typeFilter.value)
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
  } catch (e) {
    message.value = e instanceof Error ? e.message : '操作失败'
  }
}
function submitCreate() {
  if (!form.roomId) {
    message.value = '先选客房'
    return
  }
  return run(() => createTask(
    { roomId: form.roomId, taskType: form.taskType, assigneeId: form.assigneeId || null }), '任务已创建')
}
function submitAssign(taskId: number) {
  if (!form.assigneeId) {
    message.value = '先选分派的人'
    return
  }
  return run(() => assignTask(taskId, form.assigneeId), '已分派')
}
onMounted(async () => {
  await load()
  try {
    rooms.value = await listRoomOptions()
    users.value = await listUserOptions()
    if (rooms.value.length) form.roomId = rooms.value[0].id
    if (users.value.length) form.assigneeId = users.value[0].id
  } catch { /* 下拉加载失败不影响任务列表 */ }
})
</script>

<template>
  <section>
    <h2>房间处理</h2>
    <p>负责人：刘泽阳。退房检查/清洁任务、每日 10 点在住清洁、分派与完成登记；
      清洁完成且无其他未完成清洁任务时房间恢复净房。</p>
    <p v-if="message">{{ message }}</p>

    <h3>新建任务</h3>
    <form @submit.prevent="submitCreate">
      <label>客房 <select v-model="form.roomId">
        <option v-for="o in rooms" :key="o.id" :value="o.id">{{ o.label }}</option></select></label>
      <label>类型 <select v-model="form.taskType">
        <option v-for="(label, code) in typeText" :key="code" :value="code">{{ label }}</option>
      </select></label>
      <label>分派给 <select v-model="form.assigneeId">
        <option v-for="o in users" :key="o.id" :value="o.id">{{ o.label }}</option></select></label>
      <button type="submit">创建</button>
      <button type="button" @click="run(async () => {
        const n = await generateDailyClean(); message = `每日清洁任务生成 ${n} 条` }, '')">
        生成今日在住清洁任务</button>
    </form>

    <h3>房务任务</h3>
    <p>
      <select v-model="statusFilter">
        <option value="">全部状态</option>
        <option v-for="(label, code) in statusText" :key="code" :value="code">{{ label }}</option>
      </select>
      <select v-model="typeFilter">
        <option value="">全部类型</option>
        <option v-for="(label, code) in typeText" :key="code" :value="code">{{ label }}</option>
      </select>
      <button @click="load">查询</button>
    </p>
    <table>
      <thead><tr><th>编号</th><th>房号</th><th>清洁状态</th><th>类型</th><th>日期</th>
        <th>状态</th><th>处理人</th><th>完成时间</th><th>操作</th></tr></thead>
      <tbody>
        <tr v-for="t in tasks" :key="t.taskId">
          <td>{{ t.taskId }}</td><td>{{ t.roomNo }}</td>
          <td>{{ t.cleanStatus === 'CLEAN' ? '净房' : '脏房' }}</td>
          <td>{{ typeText[t.taskType] ?? t.taskType }}</td><td>{{ t.taskDate }}</td>
          <td>{{ statusText[t.status] ?? t.status }}</td>
          <td>{{ t.assigneeName ?? '未分派' }}</td><td>{{ t.completedAt ?? '' }}</td>
          <td>
            <button v-if="t.status !== 'DONE'"
              @click="submitAssign(t.taskId)">分派给我选的人</button>
            <button v-if="t.status === 'PENDING'"
              @click="run(() => startTask(t.taskId), '已开始')">开始</button>
            <button v-if="t.status !== 'DONE'"
              @click="run(() => completeTask(t.taskId), '已完成')">完成</button>
          </td>
        </tr>
      </tbody>
    </table>
  </section>
</template>


import type { RouteRecordRaw } from 'vue-router'
import ModuleHome from './views/ModuleHome.vue'

const routes: RouteRecordRaw[] = [
  { path: '/housekeeping', name: 'housekeeping', component: ModuleHome },
]

export default routes

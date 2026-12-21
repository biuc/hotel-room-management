import type { RouteRecordRaw } from 'vue-router'
import ModuleHome from './views/ModuleHome.vue'

const routes: RouteRecordRaw[] = [
  { path: '/basic-data', name: 'basic-data', component: ModuleHome },
]

export default routes

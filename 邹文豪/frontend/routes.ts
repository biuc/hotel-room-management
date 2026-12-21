import type { RouteRecordRaw } from 'vue-router'
import ModuleHome from './views/ModuleHome.vue'

const routes: RouteRecordRaw[] = [
  { path: '/front-desk', name: 'front-desk', component: ModuleHome },
]

export default routes

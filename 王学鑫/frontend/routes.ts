import type { RouteRecordRaw } from 'vue-router'
import ModuleHome from './views/ModuleHome.vue'

const routes: RouteRecordRaw[] = [
  { path: '/pricing-query', name: 'pricing-query', component: ModuleHome },
]

export default routes

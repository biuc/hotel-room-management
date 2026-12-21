import type { RouteRecordRaw } from 'vue-router'
import ModuleHome from './views/ModuleHome.vue'

const routes: RouteRecordRaw[] = [
  { path: '/statistics-complaint', name: 'statistics-complaint', component: ModuleHome },
]

export default routes

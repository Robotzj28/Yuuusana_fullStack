import Vue from 'vue'
import Router from 'vue-router'

Vue.use(Router)

const originalPush = Router.prototype.push
Router.prototype.push = function push(location, onResolve, onReject) {
  if (onResolve || onReject) return originalPush.call(this, location, onResolve, onReject)
  return originalPush.call(this, location).catch(err => err)
}

const originalReplace = Router.prototype.replace
Router.prototype.replace = function replace(location, onResolve, onReject) {
  if (onResolve || onReject) return originalReplace.call(this, location, onResolve, onReject)
  return originalReplace.call(this, location).catch(err => err)
}

const CategoryManagement = () => import('@/pages/category/CategoryManagement.vue')
const MaterialManagement = () => import('@/pages/material/MaterialManagement.vue')
const SemiFinishedManagement = () => import('@/pages/semi/SemiFinishedManagement.vue')
const FinishedManagement = () => import('@/pages/finished/FinishedManagement.vue')
const HomeDashboard = () => import('@/pages/home/HomeDashboard.vue')
const CostingDetail = () => import('@/pages/home/CostingDetail.vue')

export default new Router({
  mode: 'hash',
  routes: [
    { path: '/', redirect: '/home' },
    { path: '/home', name: 'home', component: HomeDashboard },
    { path: '/home/detail/:id', name: 'costingDetail', component: CostingDetail },
    { path: '/category', name: 'category', component: CategoryManagement },
    { path: '/material', name: 'material', component: MaterialManagement },
    { path: '/semi', name: 'semi', component: SemiFinishedManagement },
    { path: '/finished', name: 'finished', component: FinishedManagement }
  ]
})

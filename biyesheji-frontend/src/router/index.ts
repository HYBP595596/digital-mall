import { createRouter, createWebHistory } from 'vue-router'
import { getRole, isBackOffice, isLoggedIn } from '@/utils/auth'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    // 1. 统一登录门
    {
      path: '/login',
      name: 'Login',
      component: () => import('@/views/Login.vue'),
    },

    // 2. 后台办公区（管理员 / 商家）
    {
      path: '/admin',
      component: () => import('@/views/admin/Layout.vue'),
      redirect: '/admin/dashboard',
      // 守卫：未登录踢去登录页（带 redirect）；非后台角色回前台；meta.roles 校验（如审核页仅 ADMIN）
      beforeEnter: (to, _from, next) => {
        if (!isLoggedIn()) {
          next({ path: '/login', query: { redirect: to.fullPath } })
        } else if (!isBackOffice()) {
          next('/')
        } else {
          const roles = to.meta?.roles as string[] | undefined
          if (roles && !roles.includes(getRole())) next('/admin/dashboard')
          else next()
        }
      },
      children: [
        { path: '', redirect: '/admin/dashboard' },
        { path: 'dashboard', name: 'Dashboard', component: () => import('@/views/admin/Dashboard.vue') },
        { path: 'category', name: 'Category', component: () => import('@/views/admin/Category.vue') },
        { path: 'shop-audit', name: 'ShopAudit', component: () => import('@/views/admin/ShopAudit.vue'), meta: { roles: ['ADMIN'] } },
        { path: 'spu-audit', name: 'SpuAudit', component: () => import('@/views/admin/SpuAudit.vue'), meta: { roles: ['ADMIN'] } },
        { path: 'my-orders', name: 'MyOrders', component: () => import('@/views/admin/MyOrders.vue'), meta: { roles: ['MERCHANT'] } },
        { path: 'spu-publish', name: 'SpuPublish', component: () => import('@/views/admin/SpuPublish.vue'), meta: { roles: ['MERCHANT'] } },
        { path: 'all-orders', name: 'AllOrders', component: () => import('@/views/admin/AllOrders.vue'), meta: { roles: ['ADMIN'] } },
        { path: 'orders/:orderNo', name: 'AdminOrderDetail', component: () => import('@/views/admin/OrderDetail.vue'), meta: { roles: ['ADMIN', 'MERCHANT'] } },
        { path: 'refund-audit', name: 'RefundAudit', component: () => import('@/views/admin/RefundAudit.vue'), meta: { roles: ['MERCHANT', 'ADMIN'] } },
        { path: 'refund-platform', name: 'RefundPlatform', component: () => import('@/views/admin/RefundPlatform.vue'), meta: { roles: ['ADMIN'] } },
        { path: 'oper-log', name: 'OperLog', component: () => import('@/views/admin/OperLog.vue'), meta: { roles: ['ADMIN'] } },
      ],
    },

    // 3. 前台商城（买家）
    {
      path: '/',
      name: 'Portal',
      component: () => import('@/views/portal/Home.vue'),
    },
    {
      path: '/spu/:id',
      name: 'SpuDetail',
      component: () => import('@/views/portal/SpuDetail.vue'),
    },
    {
      path: '/cart',
      name: 'Cart',
      component: () => import('@/views/portal/Cart.vue'),
      beforeEnter: (to, _from, next) => {
        if (!isLoggedIn()) next({ path: '/login', query: { redirect: to.fullPath } })
        else next()
      },
    },
    {
      path: '/checkout',
      name: 'Checkout',
      component: () => import('@/views/portal/Checkout.vue'),
      beforeEnter: (to, _from, next) => {
        if (!isLoggedIn()) next({ path: '/login', query: { redirect: to.fullPath } })
        else next()
      },
    },
    {
      path: '/orders',
      name: 'Orders',
      component: () => import('@/views/portal/Orders.vue'),
      beforeEnter: (to, _from, next) => {
        if (!isLoggedIn()) next({ path: '/login', query: { redirect: to.fullPath } })
        else next()
      },
    },
    {
      path: '/orders/refunds',
      name: 'MyRefunds',
      component: () => import('@/views/portal/MyRefunds.vue'),
      beforeEnter: (to, _from, next) => {
        if (!isLoggedIn()) next({ path: '/login', query: { redirect: to.fullPath } })
        else next()
      },
    },
    {
      path: '/orders/:orderNo',
      name: 'OrderDetail',
      component: () => import('@/views/portal/OrderDetail.vue'),
      beforeEnter: (to, _from, next) => {
        if (!isLoggedIn()) next({ path: '/login', query: { redirect: to.fullPath } })
        else next()
      },
    },
    {
      path: '/shop-apply',
      name: 'ShopApply',
      component: () => import('@/views/portal/ShopApply.vue'),
      beforeEnter: (to, _from, next) => {
        if (!isLoggedIn()) next({ path: '/login', query: { redirect: to.fullPath } })
        else next()
      },
    },

    // 4. 兜底
    {
      path: '/:pathMatch(.*)*',
      redirect: '/login',
    },
  ],
})

export default router

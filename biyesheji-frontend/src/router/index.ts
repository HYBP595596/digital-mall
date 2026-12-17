import { createRouter, createWebHistory } from 'vue-router'
import { isBackOffice, isLoggedIn } from '@/utils/auth'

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
      // 守卫：未登录踢去登录页；已登录但不是后台角色，回商城前台
      beforeEnter: (_to, _from, next) => {
        if (!isLoggedIn()) {
          next('/login')
        } else if (!isBackOffice()) {
          next('/')
        } else {
          next()
        }
      },
      children: [
        { path: '', redirect: '/admin/dashboard' },
        { path: 'dashboard', name: 'Dashboard', component: () => import('@/views/admin/Dashboard.vue') },
        { path: 'category', name: 'Category', component: () => import('@/views/admin/Category.vue') },
        // 以下三个先挂占位页，等业务写完再替换成真实页面
        { path: 'my-orders', name: 'MyOrders', component: () => import('@/views/admin/ComingSoon.vue') },
        { path: 'shop-audit', name: 'ShopAudit', component: () => import('@/views/admin/ComingSoon.vue') },
        { path: 'all-orders', name: 'AllOrders', component: () => import('@/views/admin/ComingSoon.vue') },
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
      path: '/orders/:orderNo',
      name: 'OrderDetail',
      component: () => import('@/views/portal/OrderDetail.vue'),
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

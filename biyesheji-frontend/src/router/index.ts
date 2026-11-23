import { createRouter, createWebHistory } from 'vue-router'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    {
      path: '/',
      redirect: '/login', // 默认跳转到登录页
    },
    {
      path: '/login',
      name: 'Login',
      component: () => import('@/views/Login.vue'),
    },
    {
      path: '/home',
      name: 'Home',
      component: () => import('@/views/Home.vue'),
      // 路由守卫：没有 token 就踢回登录页
      beforeEnter: (_to, _from, next) => {
        const token = localStorage.getItem('token')
        if (token) next()
        else next('/login')
      },
    },
    {
      // 兜底：访问不存在的路径时回登录页，避免白屏
      path: '/:pathMatch(.*)*',
      redirect: '/login',
    },
  ],
})

export default router

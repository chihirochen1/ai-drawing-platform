import { createRouter, createWebHistory } from 'vue-router'
import { getItem } from '@/utils/auth-storage'

const routes = [
  {
    path: '/',
    redirect: '/square'
  },
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/LoginView.vue'),
    meta: { title: '登录', noAuth: true }
  },
  // 使用统一布局的页面
  {
    path: '/',
    component: () => import('@/components/AppLayout.vue'),
    children: [
      {
        path: 'square',
        name: 'Square',
        component: () => import('@/views/SquareView.vue'),
        meta: { title: '作品广场', noAuth: true }
      },
      {
        path: 'create',
        name: 'Create',
        component: () => import('@/views/CreateView.vue'),
        meta: { title: 'AI绘图' }
      },
      {
        path: 'video-create',
        name: 'VideoCreate',
        component: () => import('@/views/VideoCreateView.vue'),
        meta: { title: 'AI视频' }
      },
      {
        path: 'my-work',
        name: 'MyWork',
        component: () => import('@/views/MyWorkView.vue'),
        meta: { title: '我的作品' }
      },
      {
        path: 'profile',
        name: 'Profile',
        component: () => import('@/views/ProfileView.vue'),
        meta: { title: '个人设置' }
      },
      {
        path: 'ai-setting',
        name: 'AiSetting',
        component: () => import('@/views/AiSettingView.vue'),
        meta: { title: 'AI设置' }
      }
    ]
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

// 路由守卫 - 权限拦截
router.beforeEach((to, from, next) => {
  document.title = to.meta.title ? `${to.meta.title} - Arta` : 'Arta'

  const token = getItem('token')
  // noAuth标记的页面(登录页/广场)不需要登录
  if (to.meta.noAuth) {
    // 已登录用户访问登录页，直接跳转广场
    if (to.path === '/login' && token) {
      next('/square')
      return
    }
    next()
    return
  }
  // 需要登录的页面，未登录跳转登录页
  if (!token) {
    next('/login')
    return
  }
  next()
})

export default router

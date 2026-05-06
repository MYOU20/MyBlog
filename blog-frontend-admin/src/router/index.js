import { createRouter, createWebHistory } from 'vue-router'
import { useUserStore } from '../store/user'
import { ElMessage } from 'element-plus'

const routes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('../views/Login.vue'),
    meta: { guestOnly: true }
  },
  {
    path: '/',
    component: () => import('../views/AdminLayout.vue'),
    meta: { requiresAuth: true, requiresAdmin: true },
    redirect: '/dashboard',
    children: [
      {
        path: 'dashboard',
        name: 'Dashboard',
        component: () => import('../views/Dashboard.vue')
      },
      {
        path: 'articles',
        name: 'Articles',
        component: () => import('../views/ArticleList.vue')
      },
      {
        path: 'categories',
        name: 'Categories',
        component: () => import('../views/CategoryList.vue')
      },
      {
        path: 'tags',
        name: 'Tags',
        component: () => import('../views/TagList.vue')
      },
      {
        path: 'comments',
        name: 'Comments',
        component: () => import('../views/CommentList.vue')
      }
    ]
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

// 路由守卫：权限控制
router.beforeEach(async (to, from, next) => {
  const userStore = useUserStore()

  // 如果已登录访问登录页，重定向到首页
  if (to.meta.guestOnly && userStore.isLoggedIn) {
    next('/')
    return
  }

  // 需要认证的页面
  if (to.meta.requiresAuth) {
    if (!userStore.isLoggedIn) {
      ElMessage.warning('请先登录')
      next('/login')
      return
    }
  }

  next()
})

export default router

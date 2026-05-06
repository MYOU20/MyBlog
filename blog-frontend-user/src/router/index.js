
import { createRouter, createWebHistory } from 'vue-router'
import { useUserStore } from '../store/user'

const routes = [
    {
        path: '/',
        name: 'Home',
        component: () => import('../views/Home.vue')
    },
    {
        path: '/article/:id',
        name: 'Article',
        component: () => import('../views/ArticleDetail.vue')
    },
    {
        path: '/login',
        name: 'Login',
        component: () => import('../views/Login.vue'),
        meta: { guestOnly: true }
    },
    {
        path: '/my/articles',
        name: 'MyArticles',
        component: () => import('../views/MyArticles.vue'),
        meta: { requiresAuth: true }
    },
    {
        path: '/my/articles/create',
        name: 'CreateArticle',
        component: () => import('../views/ArticleEditor.vue'),
        meta: { requiresAuth: true }
    },
    {
        path: '/my/articles/edit/:id',
        name: 'EditArticle',
        component: () => import('../views/ArticleEditor.vue'),
        meta: { requiresAuth: true }
    },
    {
        path: '/my/favorites',
        name: 'MyFavorites',
        component: () => import('../views/MyFavorites.vue'),
        meta: { requiresAuth: true }
    },
    {
        path: '/article/new',
        name: 'NewArticle',
        component: () => import('../views/ArticleEditor.vue'),
        meta: { requiresAuth: true }
    },
    {
        path: '/search',
        name: 'Search',
        component: () => import('../views/Search.vue')
    }
]

const router = createRouter({
    history: createWebHistory(),
    routes
})

// 路由守卫：处理登录状态
router.beforeEach((to, from, next) => {
    const userStore = useUserStore()

    // 如果已登录访问登录页，重定向到首页
    if (to.meta.guestOnly && userStore.isLoggedIn) {
        next('/')
        return
    }

    // 需要登录的页面
    if (to.meta.requiresAuth && !userStore.isLoggedIn) {
        next('/login')
        return
    }

    next()
})

export default router


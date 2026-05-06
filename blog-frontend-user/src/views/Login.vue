<template>
  <div class="yq-login">
    <div class="yq-login__shell">
      <!-- 品牌区 -->
      <aside class="yq-login__brand">
        <router-link to="/" class="yq-login__logo">
          <span class="yq-login__logo-mark">墨</span>
          <span class="yq-login__logo-name">个人博客</span>
        </router-link>
        <div class="yq-login__tagline">
          <h1>聚焦阅读，回归内容本身</h1>
          <p>
            一个克制的写作空间。
            优雅的中文排版、极简的编辑体验、纯粹的知识库结构。
          </p>
        </div>
        <div class="yq-login__hint">
          没有账号？请先联系站长创建。
        </div>
      </aside>

      <!-- 表单区 -->
      <main class="yq-login__panel">
        <div class="yq-login__form">
          <h2 class="yq-login__title">登录</h2>
          <p class="yq-login__subtitle">使用你的账号继续</p>

          <el-form
            :model="loginForm"
            :rules="rules"
            ref="loginFormRef"
            label-position="top"
            class="yq-login__el-form"
          >
            <el-form-item prop="username" label="用户名">
              <el-input
                v-model="loginForm.username"
                placeholder="请输入用户名"
                size="large"
              />
            </el-form-item>
            <el-form-item prop="password" label="密码">
              <el-input
                v-model="loginForm.password"
                type="password"
                placeholder="请输入密码"
                size="large"
                show-password
                @keyup.enter="handleLogin"
              />
            </el-form-item>
            <el-form-item>
              <button
                class="yq-login__submit"
                :disabled="loading"
                @click.prevent="handleLogin"
              >
                {{ loading ? '登录中…' : '登录' }}
              </button>
            </el-form-item>
          </el-form>

          <div class="yq-login__foot">
            <router-link to="/" class="yq-login__back">返回首页</router-link>
          </div>
        </div>
      </main>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '../store/user'
import { ElMessage } from 'element-plus'

const router = useRouter()
const userStore = useUserStore()

const loginFormRef = ref(null)
const loading = ref(false)

const loginForm = reactive({
  username: '',
  password: ''
})

const rules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

const handleLogin = async () => {
  if (!loginFormRef.value) return
  await loginFormRef.value.validate(async (valid) => {
    if (valid) {
      loading.value = true
      try {
        await userStore.login(loginForm)
        ElMessage.success('登录成功')
        router.push('/')
      } catch (error) {
        ElMessage.error('登录失败')
      } finally {
        loading.value = false
      }
    }
  })
}
</script>

<style scoped>
.yq-login {
  min-height: 100vh;
  background: var(--yq-bg-canvas);
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 32px 16px;
  font-family: var(--yq-font-sans);
  color: var(--yq-text-primary);
}

.yq-login__shell {
  width: 100%;
  max-width: 880px;
  background: var(--yq-bg-page);
  border-radius: var(--yq-radius-lg);
  border: 1px solid var(--yq-border-soft);
  box-shadow: 0 10px 40px rgba(15, 23, 42, 0.06);
  display: grid;
  grid-template-columns: 1fr 1fr;
  overflow: hidden;
  min-height: 480px;
}

.yq-login__brand {
  padding: 48px 40px;
  background: var(--yq-bg-canvas);
  border-right: 1px solid var(--yq-border-soft);
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  gap: 32px;
}

.yq-login__logo {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  text-decoration: none;
  color: inherit;
}

.yq-login__logo-mark {
  width: 32px;
  height: 32px;
  border-radius: var(--yq-radius-md);
  background: var(--yq-brand);
  color: #fff;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-size: 16px;
  font-weight: 700;
}

.yq-login__logo-name {
  font-size: var(--yq-fs-md);
  font-weight: 600;
  color: var(--yq-text-title);
  letter-spacing: var(--yq-tracking-cn);
}

.yq-login__tagline h1 {
  margin: 0 0 12px;
  font-size: 24px;
  font-weight: 700;
  line-height: 1.4;
  color: var(--yq-text-title);
  letter-spacing: var(--yq-tracking-cn);
}

.yq-login__tagline p {
  margin: 0;
  font-size: var(--yq-fs-md);
  line-height: var(--yq-lh-reading);
  color: var(--yq-text-secondary);
  letter-spacing: var(--yq-tracking-cn);
}

.yq-login__hint {
  font-size: var(--yq-fs-sm);
  color: var(--yq-text-tertiary);
  letter-spacing: var(--yq-tracking-cn);
}

.yq-login__panel {
  padding: 56px 48px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.yq-login__form {
  width: 100%;
  max-width: 320px;
}

.yq-login__title {
  margin: 0 0 6px;
  font-size: 22px;
  font-weight: 700;
  color: var(--yq-text-title);
  letter-spacing: var(--yq-tracking-cn);
}

.yq-login__subtitle {
  margin: 0 0 28px;
  font-size: var(--yq-fs-sm);
  color: var(--yq-text-tertiary);
  letter-spacing: var(--yq-tracking-cn);
}

.yq-login__el-form :deep(.el-form-item__label) {
  font-size: var(--yq-fs-sm);
  color: var(--yq-text-secondary);
  letter-spacing: var(--yq-tracking-cn);
  padding-bottom: 6px;
}

.yq-login__submit {
  width: 100%;
  height: 40px;
  border: none;
  border-radius: var(--yq-radius-md);
  background: var(--yq-brand);
  color: #fff;
  font-size: var(--yq-fs-md);
  font-weight: 500;
  cursor: pointer;
  letter-spacing: var(--yq-tracking-cn);
  transition: background 0.15s ease;
}
.yq-login__submit:hover {
  background: var(--yq-brand-hover);
}
.yq-login__submit:disabled {
  background: var(--yq-fill-active);
  cursor: not-allowed;
}

.yq-login__foot {
  margin-top: 16px;
  text-align: center;
}

.yq-login__back {
  font-size: var(--yq-fs-sm);
  color: var(--yq-text-tertiary);
  text-decoration: none;
  letter-spacing: var(--yq-tracking-cn);
}
.yq-login__back:hover {
  color: var(--yq-brand);
}

@media (max-width: 720px) {
  .yq-login__shell {
    grid-template-columns: 1fr;
  }
  .yq-login__brand {
    border-right: none;
    border-bottom: 1px solid var(--yq-border-soft);
    padding: 32px 28px;
  }
  .yq-login__panel {
    padding: 32px 28px;
  }
}
</style>

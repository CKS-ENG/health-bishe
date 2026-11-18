<template>
  <div class="auth-page">
    <!-- ==================== 全屏背景：跑步人物水印 + 蓝绿极光 ==================== -->
    <div class="bg-watermark" />
    <div class="aurora aurora--blue" />
    <div class="aurora aurora--green" />
    <div class="light-sweep" />

    <!-- ==================== 900 × 550 宽幅毛玻璃大卡片 ==================== -->
    <div class="auth-stage animate-up">
      <!-- ---------- 左：品牌展示 ---------- -->
      <aside class="brand-panel">
        <div class="brand-top">
          <div class="brand-row">
            <div class="brand-logo">
              <svg viewBox="0 0 24 24" fill="none" aria-hidden="true">
                <path
                  d="M2.5 12.5h4l2.2-5.2 3.1 10.4 2.4-6.4 1.6 3.2h5.7"
                  stroke="#fff"
                  stroke-width="2"
                  stroke-linecap="round"
                  stroke-linejoin="round"
                />
              </svg>
            </div>
            <div class="brand-text">
              <strong>个人健康运动管理平台</strong>
              <span>PERSONAL FITNESS STUDIO</span>
            </div>
          </div>

          <h2 class="brand-title">
            让每一次运动<br />
            都<span>看得见</span>
          </h2>

          <p class="brand-desc">
            身体数据、运动打卡、目标追踪与 AI 建议，<br />把每天的坚持变成看得见的改变。
          </p>

          <ul class="brand-features">
            <li v-for="item in features" :key="item.title">
              <el-icon><component :is="item.icon" /></el-icon>
              <strong>{{ item.title }}</strong>
            </li>
          </ul>
        </div>
      </aside>

      <!-- ---------- 右：表单区 ---------- -->
      <section class="form-panel">
        <div class="panel-glow panel-glow--blue" />
        <div class="panel-glow panel-glow--green" />
        <!-- 登录 / 注册 切换 -->
        <div class="segmented">
          <span class="segmented-thumb" :class="{ 'is-register': mode === 'register' }" />
          <button
            type="button"
            :class="{ 'is-active': mode === 'login' }"
            @click="switchMode('login')"
          >
            登录
          </button>
          <button
            type="button"
            :class="{ 'is-active': mode === 'register' }"
            @click="switchMode('register')"
          >
            注册
          </button>
        </div>

        <!-- -------------------- 登录表单 -------------------- -->
        <div class="form-body">
          <header class="card-head">
            <h1>{{ isRegister ? '创建账号' : '欢迎回来' }}</h1>
            <p>{{ isRegister ? '填写基础信息，开启你的运动记录' : '登录后开始记录你的每一次运动' }}</p>
          </header>
        <el-form
          v-if="!isRegister"
          ref="loginFormRef"
          :model="loginForm"
          :rules="loginRules"
          size="default"
          label-position="top"
          @keyup.enter="handleLogin"
        >
          <el-form-item label="用户名" prop="username">
            <el-input v-model.trim="loginForm.username" placeholder="请输入用户名" clearable>
              <template #prefix>
                <el-icon><User /></el-icon>
              </template>
            </el-input>
          </el-form-item>

          <el-form-item label="密码" prop="password">
            <el-input
              v-model="loginForm.password"
              type="password"
              placeholder="请输入密码"
              show-password
            >
              <template #prefix>
                <el-icon><Lock /></el-icon>
              </template>
            </el-input>
          </el-form-item>

          <el-button
            class="submit-btn"
            type="primary"
            size="default"
            :loading="loading"
            @click="handleLogin"
          >
            登 录
          </el-button>

          <div class="form-hint">
            <span>测试账号</span>
            <button type="button" class="hint-fill" @click="fillTestAccount">
              admin_test / admin123456
            </button>
          </div>
        </el-form>

        <!-- -------------------- 注册表单 -------------------- -->
        <el-form
          v-else
          ref="registerFormRef"
          :model="registerForm"
          :rules="registerRules"
          size="default"
          label-position="top"
          @keyup.enter="handleRegister"
        >
          <el-form-item label="用户名" prop="username">
            <el-input v-model.trim="registerForm.username" placeholder="3-50 位字符" clearable>
              <template #prefix>
                <el-icon><User /></el-icon>
              </template>
            </el-input>
          </el-form-item>

          <div class="field-row">
            <el-form-item label="密码" prop="password">
              <el-input
                v-model="registerForm.password"
                type="password"
                placeholder="6-32 位字符"
                show-password
              >
                <template #prefix>
                  <el-icon><Lock /></el-icon>
                </template>
              </el-input>
            </el-form-item>

            <el-form-item label="确认密码" prop="confirmPassword">
              <el-input
                v-model="registerForm.confirmPassword"
                type="password"
                placeholder="再次输入密码"
                show-password
              >
                <template #prefix>
                  <el-icon><Lock /></el-icon>
                </template>
              </el-input>
            </el-form-item>
          </div>

          <div class="field-row">
            <el-form-item label="昵称" prop="nickname">
              <el-input v-model.trim="registerForm.nickname" placeholder="选填，展示名称" clearable>
                <template #prefix>
                  <el-icon><Star /></el-icon>
                </template>
              </el-input>
            </el-form-item>

            <el-form-item label="性别" prop="gender">
              <el-select v-model="registerForm.gender" placeholder="选填" clearable>
                <el-option label="男" value="男" />
                <el-option label="女" value="女" />
              </el-select>
            </el-form-item>
          </div>

          <!-- 分隔：把必填的账号信息与选填的资料信息区分开，表单变长后依然有条理 -->
          <div class="form-section">
            <span>完善资料</span>
            <em>均为选填，注册后也可在个人中心修改</em>
          </div>

          <div class="field-row">
            <el-form-item label="手机号" prop="phone">
              <el-input
                v-model.trim="registerForm.phone"
                maxlength="11"
                placeholder="选填，11 位手机号"
                clearable
              >
                <template #prefix>
                  <el-icon><Iphone /></el-icon>
                </template>
              </el-input>
            </el-form-item>

            <el-form-item label="邮箱" prop="email">
              <el-input v-model.trim="registerForm.email" placeholder="选填，接收运动提醒" clearable>
                <template #prefix>
                  <el-icon><Message /></el-icon>
                </template>
              </el-input>
            </el-form-item>
          </div>

          <el-button
            class="submit-btn"
            type="primary"
            size="default"
            :loading="loading"
            @click="handleRegister"
          >
            注册并登录
          </el-button>

          <p class="agreement">
            注册即表示同意本平台仅将你的数据用于个人运动记录与统计分析。
          </p>
        </el-form>
        </div>
      </section>
    </div>
  </div>
</template>

<script setup>
import { computed, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'

import { register as registerApi } from '@/api/user'
import { useUserStore } from '@/stores/user'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const loading = ref(false)
const mode = ref(route.path === '/register' ? 'register' : 'login')
const isRegister = computed(() => mode.value === 'register')

const loginFormRef = ref()
const registerFormRef = ref()

const loginForm = reactive({ username: '', password: '' })
const registerForm = reactive({
  username: '',
  password: '',
  confirmPassword: '',
  nickname: '',
  gender: '',
  phone: '',
  email: '',
})

const loginRules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, message: '密码长度至少 6 位', trigger: 'blur' },
  ],
}

const validateConfirm = (rule, value, callback) => {
  if (!value) return callback(new Error('请再次输入密码'))
  if (value !== registerForm.password) return callback(new Error('两次输入的密码不一致'))
  return callback()
}

/** 选填项：留空直接放行，填了才校验格式 */
const isBlank = (value) => value === undefined || value === null || String(value).trim() === ''

const validatePhone = (rule, value, callback) => {
  if (isBlank(value)) return callback()
  if (!/^1[3-9]\d{9}$/.test(value)) return callback(new Error('请输入 11 位有效手机号'))
  return callback()
}

const validateEmail = (rule, value, callback) => {
  if (isBlank(value)) return callback()
  if (!/^[\w.%+-]+@[\w-]+(\.[\w-]+)+$/.test(value)) {
    return callback(new Error('邮箱格式不正确，例如 name@example.com'))
  }
  return callback()
}

const registerRules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { min: 3, max: 50, message: '用户名长度需在 3-50 位之间', trigger: 'blur' },
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, max: 32, message: '密码长度需在 6-32 位之间', trigger: 'blur' },
  ],
  confirmPassword: [{ required: true, validator: validateConfirm, trigger: 'blur' }],
  nickname: [{ max: 20, message: '昵称不超过 20 位', trigger: 'blur' }],
  phone: [{ validator: validatePhone, trigger: 'blur' }],
  email: [{ validator: validateEmail, trigger: 'blur' }],
}

const features = [
  { icon: 'Timer', title: '运动打卡', desc: '项目、时长、距离一次记清' },
  { icon: 'TrendCharts', title: '数据洞察', desc: '趋势折线与项目分布图表' },
  { icon: 'MagicStick', title: 'AI 助手', desc: '自动生成运动总结与建议' },
]

const stats = [
  { value: '6', label: '核心模块' },
  { value: 'AI', label: '智能建议' },
  { value: '100%', label: '数据私有' },
]

watch(
  () => route.path,
  (path) => {
    mode.value = path === '/register' ? 'register' : 'login'
    loginFormRef.value?.clearValidate()
    registerFormRef.value?.clearValidate()
  },
)

function switchMode(next) {
  if (mode.value === next) return
  // 用 URL 承载模式，切换后可直接刷新 / 分享
  router.replace(next === 'register' ? '/register' : '/login')
}

function fillTestAccount() {
  loginForm.username = 'admin_test'
  loginForm.password = 'admin123456'
}

async function redirectAfterAuth() {
  const redirect = route.query.redirect
  await router.replace(typeof redirect === 'string' && redirect ? redirect : '/dashboard')
}

async function handleLogin() {
  const valid = await loginFormRef.value?.validate().catch(() => false)
  if (!valid) return

  loading.value = true
  try {
    await userStore.login({ ...loginForm })
    ElMessage.success('登录成功，欢迎回来')
    await redirectAfterAuth()
  } catch {
    // 错误提示已由响应拦截器统一处理
  } finally {
    loading.value = false
  }
}

async function handleRegister() {
  const valid = await registerFormRef.value?.validate().catch(() => false)
  if (!valid) return

  loading.value = true
  try {
    const { confirmPassword, ...payload } = registerForm
    await registerApi(payload)
    // 注册接口不返回 Token，这里直接复用登录流程，免去二次输入
    await userStore.login({ username: payload.username, password: payload.password })
    ElMessage.success('注册成功，已为你自动登录')
    await redirectAfterAuth()
  } catch {
    // 错误提示已由响应拦截器统一处理
  } finally {
    loading.value = false
  }
}
</script>

<style lang="scss" scoped>
.auth-page {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 100vh;
  padding: 36px 20px;
  overflow: hidden;
  /* 科技蓝 → 荧光绿 全屏极光 */
  background: linear-gradient(135deg, #04122e 0%, #0a3f86 46%, #00b894 100%);
}

/* 跑步人物全屏水印：极低透明度，只留轮廓 */
.bg-watermark {
  position: absolute;
  inset: 0;
  background-image: url('/login-hero.jpg');
  background-size: cover;
  background-position: center;
  opacity: 0.05;
  filter: grayscale(0.2) contrast(1.1);
  pointer-events: none;
}

/* 两团极光光斑 */
.aurora {
  position: absolute;
  border-radius: 50%;
  filter: blur(90px);
  pointer-events: none;
  animation: aurora-drift 14s ease-in-out infinite alternate;

  &--blue {
    top: -16%;
    left: -8%;
    width: 620px;
    height: 620px;
    background: radial-gradient(circle, rgba(14, 165, 233, 0.55) 0%, transparent 68%);
  }

  &--green {
    right: -10%;
    bottom: -18%;
    width: 680px;
    height: 680px;
    background: radial-gradient(circle, rgba(0, 229, 160, 0.48) 0%, transparent 68%);
    animation-delay: -6s;
  }
}

/* 缓慢扫过画面的流光 */
.light-sweep {
  position: absolute;
  inset: 0;
  background: linear-gradient(
    115deg,
    transparent 32%,
    rgba(255, 255, 255, 0.09) 46%,
    rgba(255, 255, 255, 0.02) 54%,
    transparent 66%
  );
  background-size: 220% 100%;
  animation: sweep 10s linear infinite;
  pointer-events: none;
}

/* ==========================================================================
   居中舞台
   ========================================================================== */
.auth-stage {
  position: relative;
  z-index: 2;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 18px;
  width: 100%;
  max-width: 420px;
}

.stage-head {
  display: flex;
  flex-direction: column;
  align-items: center;
  text-align: center;
  color: #fff;
}

.stage-brand {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  font-size: 12px;
  font-weight: 500;
  letter-spacing: 0.14em;
  color: rgba(255, 255, 255, 0.62);
}

.stage-logo {
  width: 32px;
  height: 32px;
  display: grid;
  place-items: center;
  border-radius: 10px;
  background: linear-gradient(135deg, #0ea5e9 0%, #00e5a0 100%);
  box-shadow: 0 6px 18px rgba(0, 229, 160, 0.35);

  svg {
    width: 19px;
    height: 19px;
  }
}

.stage-title {
  margin-top: 18px;
  font-size: 30px;
  font-weight: 800;
  line-height: 1.32;
  letter-spacing: -0.02em;
  text-shadow: 0 6px 30px rgba(0, 20, 40, 0.35);
}

.stage-highlight {
  margin-left: 4px;
  background: linear-gradient(120deg, #00e5a0 0%, #7ef7cd 100%);
  -webkit-background-clip: text;
  background-clip: text;
  -webkit-text-fill-color: transparent;
}

.stage-features {
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  gap: 8px;
  margin-top: 14px;

  li {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    padding: 5px 12px;
    font-size: 12px;
    color: rgba(255, 255, 255, 0.72);
    background: rgba(255, 255, 255, 0.08);
    border: 1px solid rgba(255, 255, 255, 0.14);
    border-radius: 999px;
    backdrop-filter: blur(10px);
    -webkit-backdrop-filter: blur(10px);
  }

  .el-icon {
    font-size: 14px;
    color: #00e5a0;
  }
}

/* 卡片下方：三个横向毛玻璃胶囊 */
.stage-stats {
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  gap: 10px;
  width: 100%;

  li {
    display: inline-flex;
    align-items: baseline;
    gap: 6px;
    padding: 8px 16px;
    border-radius: 999px;
    background: rgba(255, 255, 255, 0.08);
    border: 1px solid rgba(255, 255, 255, 0.16);
    box-shadow: 0 0 22px rgba(0, 229, 160, 0.12);
    backdrop-filter: blur(14px);
    -webkit-backdrop-filter: blur(14px);
  }

  strong {
    font-size: 15px;
    font-weight: 700;
    color: #7ef7cd;
    font-variant-numeric: tabular-nums;
  }

  span {
    font-size: 12px;
    color: rgba(255, 255, 255, 0.6);
  }
}

@keyframes aurora-drift {
  from {
    transform: translate3d(0, 0, 0) scale(1);
  }
  to {
    transform: translate3d(4%, 3%, 0) scale(1.08);
  }
}

@keyframes sweep {
  from {
    background-position: 130% 0;
  }
  to {
    background-position: -60% 0;
  }
}

/* ==========================================================================
   表单卡片（深色毛玻璃，悬浮在极光背景上）
   ========================================================================== */

.visual-photo {
  position: absolute;
  inset: 0;
  background-image: url('/login-hero.jpg');
  background-size: cover;
  background-position: center;
  transform: scale(1.02);
}

/* 深蓝遮罩：统一插画色调、压暗右下角，同时保证左侧文字始终可读 */
.visual-veil {
  position: absolute;
  inset: 0;
  background: linear-gradient(
      to top right,
      rgba(8, 20, 42, 0.9) 0%,
      rgba(8, 20, 42, 0) 42%
    ),
    linear-gradient(
      115deg,
      rgba(8, 20, 42, 0.96) 0%,
      rgba(11, 32, 68, 0.82) 42%,
      rgba(22, 119, 255, 0.42) 100%
    );
}

.grid-mask {
  position: absolute;
  inset: 0;
  background-image: linear-gradient(rgba(255, 255, 255, 0.06) 1px, transparent 1px),
    linear-gradient(90deg, rgba(255, 255, 255, 0.06) 1px, transparent 1px);
  background-size: 46px 46px;
  mask-image: radial-gradient(circle at 26% 42%, #000 0%, transparent 76%);
  pointer-events: none;
}

.visual-inner {
  position: relative;
  z-index: 1;
  max-width: 460px;
  color: var(--text-inverse);
}

.visual-brand {
  display: flex;
  align-items: center;
  gap: 12px;
  font-size: 14px;
  letter-spacing: 0.06em;
  color: var(--text-inverse-2);
}

.visual-logo {
  width: 40px;
  height: 40px;
  display: grid;
  place-items: center;
  border-radius: var(--radius-md);
  background: var(--brand-gradient);
  box-shadow: var(--shadow-glow-green);

  svg {
    width: 22px;
    height: 22px;
  }
}

.visual-title {
  margin-top: 36px;
  font-size: 46px;
  font-weight: 800;
  line-height: 1.2;
  letter-spacing: -0.02em;
}

.visual-highlight {
  background: linear-gradient(120deg, #00e5a0 0%, #7ef7cd 100%);
  -webkit-background-clip: text;
  background-clip: text;
  -webkit-text-fill-color: transparent;
}

.visual-desc {
  margin-top: 18px;
  font-size: 15px;
  line-height: 1.8;
  color: var(--text-inverse-2);
}

.visual-features {
  margin-top: 38px;
  display: flex;
  flex-direction: column;
  gap: 12px;

  li {
    display: flex;
    align-items: flex-start;
    gap: 14px;
    padding: 13px 16px;
    border-radius: var(--radius-md);
    background: rgba(255, 255, 255, 0.08);
    border: 1px solid rgba(255, 255, 255, 0.14);
    backdrop-filter: blur(10px);
    transition: transform var(--transition-base), background-color var(--transition-base);

    &:hover {
      transform: translateX(6px);
      background: rgba(255, 255, 255, 0.14);
    }
  }

  .el-icon {
    margin-top: 2px;
    font-size: 20px;
    color: var(--accent-green);
  }

  div {
    display: flex;
    flex-direction: column;
    line-height: 1.5;
  }

  strong {
    font-size: 14px;
    font-weight: 600;
  }

  span {
    font-size: 12px;
    color: var(--text-inverse-3);
  }
}

.visual-stats {
  margin-top: 34px;
  display: flex;
  gap: 28px;

  div {
    display: flex;
    flex-direction: column;
    line-height: 1.3;
  }

  strong {
    font-size: 22px;
    font-weight: 700;
    color: var(--accent-green);
  }

  span {
    font-size: 12px;
    color: var(--text-inverse-3);
  }
}

/* 卡片内部的极光光斑：强化毛玻璃的层次 */
.panel-glow {
  position: absolute;
  border-radius: 50%;
  filter: blur(30px);
  pointer-events: none;

  &--blue {
    top: -90px;
    right: -80px;
    width: 240px;
    height: 240px;
    background: radial-gradient(circle, rgba(14, 165, 233, 0.42) 0%, transparent 68%);
  }

  &--green {
    bottom: -100px;
    left: -90px;
    width: 250px;
    height: 250px;
    background: radial-gradient(circle, rgba(0, 229, 160, 0.34) 0%, transparent 68%);
  }
}

/* 深色毛玻璃卡片 */
.auth-card {
  position: relative;
  z-index: 1;
  width: 100%;
  padding: 28px 30px 26px;
  border-radius: 24px;
  background: rgba(6, 20, 42, 0.52);
  border: 1px solid rgba(255, 255, 255, 0.2);
  box-shadow: 0 28px 70px rgba(2, 12, 32, 0.45), inset 0 1px 0 rgba(255, 255, 255, 0.16);
  backdrop-filter: blur(24px);
  -webkit-backdrop-filter: blur(24px);
  /* 注册表单字段更多，矮屏下让卡片内部滚动，避免内容被裁切 */
  max-height: calc(100vh - 250px);
  overflow-y: auto;
  overscroll-behavior: contain;
  scrollbar-width: thin;
  scrollbar-color: rgba(126, 247, 205, 0.35) transparent;

  &::-webkit-scrollbar {
    width: 6px;
  }

  &::-webkit-scrollbar-thumb {
    border-radius: var(--radius-full);
    background: rgba(126, 247, 205, 0.35);
  }

  &::-webkit-scrollbar-track {
    background: transparent;
  }
}

/* 分段切换器 */
.segmented {
  position: relative;
  display: grid;
  grid-template-columns: 1fr 1fr;
  padding: 4px;
  border-radius: var(--radius-full);
  background: rgba(255, 255, 255, 0.08);
  border: 1px solid rgba(255, 255, 255, 0.16);

  button {
    position: relative;
    z-index: 1;
    height: 38px;
    border: none;
    background: transparent;
    font-size: 14px;
    font-weight: 600;
    color: rgba(255, 255, 255, 0.6);
    border-radius: var(--radius-full);
    cursor: pointer;
    transition: color var(--transition-fast);
  }

  button.is-active {
    color: #04122e;
  }
}

.segmented-thumb {
  position: absolute;
  top: 4px;
  left: 4px;
  width: calc(50% - 4px);
  height: calc(100% - 8px);
  border-radius: var(--radius-full);
  background: linear-gradient(135deg, #38bdf8 0%, #00e5a0 100%);
  box-shadow: 0 6px 20px rgba(0, 229, 160, 0.35);
  transition: transform var(--transition-base);

  &.is-register {
    transform: translateX(100%);
  }
}

.card-head {
  margin: 24px 0 20px;

  h1 {
    font-size: 23px;
    font-weight: 700;
    letter-spacing: -0.02em;
    color: #fff;
  }

  p {
    margin-top: 6px;
    font-size: 13px;
    color: rgba(255, 255, 255, 0.55);
  }
}

/* 卡片内的控件：半透明浅底 + 荧光绿聚焦呼吸 */
.auth-card :deep(.el-input__wrapper),
.auth-card :deep(.el-select__wrapper) {
  background: rgba(255, 255, 255, 0.1);
  border: 1px solid rgba(255, 255, 255, 0.22);
  border-radius: 12px;
  box-shadow: none;
  transition: border-color 0.25s ease, box-shadow 0.25s ease, background-color 0.25s ease;
}

.auth-card :deep(.el-input__wrapper:hover),
.auth-card :deep(.el-select__wrapper:hover) {
  background: rgba(255, 255, 255, 0.16);
  border-color: rgba(126, 247, 205, 0.4);
}

.auth-card :deep(.el-input__wrapper.is-focus),
.auth-card :deep(.el-select__wrapper.is-focused) {
  background: rgba(255, 255, 255, 0.18);
  border-color: #00e5a0;
  box-shadow: 0 0 0 3px rgba(0, 229, 160, 0.22), 0 0 18px rgba(0, 229, 160, 0.18);
}

.auth-card :deep(.el-input__inner) {
  color: #fff;
  background: transparent;
}

.auth-card :deep(.el-input__inner::placeholder),
.auth-card :deep(.el-select__placeholder) {
  color: rgba(255, 255, 255, 0.4);
}

.auth-card :deep(.el-input__prefix),
.auth-card :deep(.el-input__suffix),
.auth-card :deep(.el-select__suffix) {
  color: rgba(255, 255, 255, 0.55);
}

.auth-card :deep(.el-form-item__label) {
  font-size: 13px;
  font-weight: 500;
  color: rgba(255, 255, 255, 0.78);
  padding-bottom: 4px;
}

.auth-card :deep(.el-form-item) {
  margin-bottom: 16px;
}

.auth-card :deep(.el-form-item__error) {
  color: #fca5a5;
}

.field-row {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px;

  :deep(.el-select) {
    width: 100%;
  }
}

/* 必填 / 选填 的分隔标题：左侧文字，右侧一条渐隐的分割线 */
.form-section {
  display: flex;
  align-items: center;
  gap: 8px;
  margin: -2px 0 14px;

  span {
    font-size: 12px;
    font-weight: 600;
    letter-spacing: 0.06em;
    color: rgba(255, 255, 255, 0.72);
  }

  em {
    font-size: 12px;
    font-style: normal;
    color: rgba(255, 255, 255, 0.42);
  }

  &::after {
    content: '';
    flex: 1;
    height: 1px;
    background: linear-gradient(90deg, rgba(255, 255, 255, 0.22) 0%, transparent 100%);
  }
}

/* 登录 / 注册主按钮：蓝绿渐变胶囊 + 发光 */
.submit-btn {
  width: 100%;
  height: 48px;
  margin-top: 6px;
  font-size: 15px;
  font-weight: 600;
  letter-spacing: 0.16em;
  border: none;
  border-radius: 999px;
  background-image: linear-gradient(135deg, #38bdf8 0%, #00e5a0 100%);
  box-shadow: 0 10px 28px rgba(0, 229, 160, 0.35);
  transition: transform 0.28s cubic-bezier(0.175, 0.885, 0.32, 1.275),
    box-shadow var(--transition-fast), filter var(--transition-fast);

  &:hover,
  &:focus {
    background-image: linear-gradient(135deg, #38bdf8 0%, #00e5a0 100%);
    transform: translateY(-2px) scale(1.02);
    filter: brightness(1.06);
    box-shadow: 0 14px 34px rgba(0, 229, 160, 0.48);
  }
}

.form-hint {
  margin-top: 18px;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  font-size: 12px;
  color: rgba(255, 255, 255, 0.5);
}

.hint-fill {
  padding: 4px 10px;
  font-size: 12px;
  font-family: ui-monospace, 'SFMono-Regular', Menlo, monospace;
  color: #7ef7cd;
  background: rgba(255, 255, 255, 0.08);
  border: 1px dashed rgba(126, 247, 205, 0.4);
  border-radius: var(--radius-full);
  cursor: pointer;
  transition: all var(--transition-fast);

  &:hover {
    background: rgba(255, 255, 255, 0.16);
    border-style: solid;
  }
}

.agreement {
  margin-top: 16px;
  font-size: 12px;
  line-height: 1.6;
  text-align: center;
  color: rgba(255, 255, 255, 0.45);
}

/* ==========================================================================
   响应式
   ========================================================================== */
@media (max-width: 480px) {
  .auth-page {
    padding: 24px 16px;
  }

  .auth-card {
    padding: 24px 20px;
    max-height: calc(100vh - 200px);
  }

  .stage-title {
    font-size: 25px;
  }

  .stage-features {
    display: none;
  }

  .stage-stats li {
    padding: 7px 12px;
  }

  .field-row {
    grid-template-columns: 1fr;
    gap: 0;
  }
}

/* ==========================================================================
   宽幅分栏重构：900 × 550 毛玻璃大卡片
   ========================================================================== */
.auth-stage {
  width: 900px;
  max-width: calc(100vw - 40px);
  height: 550px;
  max-height: calc(100vh - 40px);
  display: flex;
  flex-direction: row;
  align-items: stretch;
  gap: 0;
  border-radius: 28px;
  background: rgba(6, 20, 42, 0.62);
  border: 1px solid rgba(255, 255, 255, 0.18);
  box-shadow: 0 40px 90px rgba(2, 12, 32, 0.5), inset 0 1px 0 rgba(255, 255, 255, 0.14);
  backdrop-filter: blur(30px);
  -webkit-backdrop-filter: blur(30px);
  overflow: hidden;

  /* 跑步水印铺满整张卡片，左右两边共用同一层底图 */
  &::before {
    content: '';
    position: absolute;
    inset: 0;
    z-index: 0;
    background: url('/login-hero.jpg') center / cover no-repeat;
    opacity: 0.05;
    pointer-events: none;
  }
}

/* 左右两栏浮在水印之上 */
.brand-panel,
.form-panel {
  position: relative;
  z-index: 1;
}

/* ---------- 左侧品牌区 ---------- */
.brand-panel {
  width: 50%;
  height: 100%;
  padding: 36px 36px 28px;
  display: flex;
  flex-direction: column;
  justify-content: center;
  overflow: hidden;

  /* 右上角荧光绿光斑 */
  &::after {
    content: '';
    position: absolute;
    top: -110px;
    right: -120px;
    width: 320px;
    height: 320px;
    border-radius: 50%;
    background: radial-gradient(circle, rgba(0, 229, 160, 0.35) 0%, transparent 68%);
    filter: blur(18px);
    pointer-events: none;
  }
}

.brand-top {
  position: relative;
  z-index: 1;
}

.brand-row {
  display: flex;
  align-items: center;
  gap: 14px;
}

.brand-logo {
  width: 58px;
  height: 58px;
  display: grid;
  place-items: center;
  border-radius: 18px;
  background: linear-gradient(135deg, #38bdf8 0%, #00e5a0 100%);
  box-shadow: 0 10px 30px rgba(0, 229, 160, 0.4);

  svg {
    width: 30px;
    height: 30px;
  }
}

.brand-text {
  display: flex;
  flex-direction: column;
  gap: 2px;

  strong {
    font-size: 19px;
    font-weight: 800;
    letter-spacing: 0.01em;
    color: #fff;
  }

  span {
    font-size: 9px;
    letter-spacing: 0.22em;
    color: rgba(255, 255, 255, 0.42);
  }
}

.brand-title {
  margin-top: 28px;
  font-size: 38px;
  font-weight: 800;
  line-height: 1.34;
  letter-spacing: -0.02em;
  color: #fff;

  span {
    background: linear-gradient(120deg, #5eead4 0%, #00e5a0 100%);
    -webkit-background-clip: text;
    background-clip: text;
    -webkit-text-fill-color: transparent;
  }
}

.brand-desc {
  margin-top: 12px;
  font-size: 12.5px;
  line-height: 1.85;
  color: rgba(255, 255, 255, 0.5);
}

.brand-features {
  margin-top: 16px;
  display: flex;
  flex-direction: column;
  gap: 8px;

  li {
    display: flex;
    align-items: center;
    gap: 9px;
    font-size: 12.5px;
    color: rgba(255, 255, 255, 0.7);
  }

  .el-icon {
    width: 22px;
    height: 22px;
    display: inline-flex;
    align-items: center;
    justify-content: center;
    font-size: 13px;
    color: #5eead4;
    background: rgba(255, 255, 255, 0.1);
    border-radius: 7px;
  }
}

/* 左下方：三个竖排数据胶囊 */
.brand-stats {
  display: flex;
  flex-direction: column;
  gap: 8px;

  li {
    display: inline-flex;
    align-items: baseline;
    gap: 8px;
    width: fit-content;
    padding: 7px 14px;
    border-radius: 999px;
    background: rgba(255, 255, 255, 0.07);
    border: 1px solid rgba(255, 255, 255, 0.14);
    backdrop-filter: blur(10px);
    -webkit-backdrop-filter: blur(10px);
  }

  strong {
    font-size: 14px;
    font-weight: 700;
    color: #7ef7cd;
    font-variant-numeric: tabular-nums;
  }

  span {
    font-size: 11.5px;
    color: rgba(255, 255, 255, 0.55);
  }
}

/* ---------- 右侧表单区 ---------- */
.form-panel {
  position: relative;
  width: 50%;
  height: 100%;
  padding: 24px 34px 18px;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.form-panel .segmented {
  flex: 0 0 auto;
  height: 40px;
  padding: 3px;
}

.form-panel .segmented-thumb {
  top: 3px;
  left: 3px;
  width: calc(50% - 3px);
  height: calc(100% - 6px);
}

.form-panel .card-head {
  flex: 0 0 auto;
  margin: 0 0 24px;

  h1 {
    font-size: 21px;
  }

  p {
    margin-top: 4px;
    font-size: 12.5px;
  }
}

/* 表单滚动容器：隐藏滚动条，注册内容再长也不出现丑陋滚动条 */
.form-body {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
  justify-content: center;
  overflow-y: auto;
  scrollbar-width: none;
  -ms-overflow-style: none;

  &::-webkit-scrollbar {
    width: 0;
    height: 0;
    display: none;
  }
}

/* 标题与表单作为一个整体垂直居中，避免中间空一大块 */
.form-body :deep(.el-form) {
  width: 100%;
  margin: 0;
}

/* 紧凑化表单：确保注册全部内容塞进 550px */
.form-panel :deep(.el-form-item) {
  margin-bottom: 6px;
}

.form-panel :deep(.el-form-item__label) {
  font-size: 12px;
  line-height: 18px;
  padding-bottom: 2px;
}

.form-panel :deep(.el-form-item__error) {
  padding-top: 1px;
  font-size: 12px;
}

.form-panel :deep(.el-form-item.is-error) {
  margin-bottom: 14px;
}

.form-panel .form-section {
  margin: 0 0 8px;
}

.form-panel :deep(.el-input__wrapper),
.form-panel :deep(.el-select__wrapper) {
  background: rgba(255, 255, 255, 0.08);
  border: 1px solid rgba(255, 255, 255, 0.18);
  border-radius: 12px;
  box-shadow: inset 0 1px 2px rgba(0, 0, 0, 0.18);
  transition: border-color 0.25s ease, box-shadow 0.25s ease, background-color 0.25s ease;
}

.form-panel :deep(.el-input__wrapper:hover),
.form-panel :deep(.el-select__wrapper:hover) {
  background: rgba(255, 255, 255, 0.12);
  border-color: rgba(126, 247, 205, 0.35);
}

/* 聚焦：柔和光圈，不刺眼 */
.form-panel :deep(.el-input__wrapper.is-focus),
.form-panel :deep(.el-select__wrapper.is-focused) {
  background: rgba(255, 255, 255, 0.12);
  border-color: rgba(0, 229, 160, 0.6);
  box-shadow: inset 0 1px 2px rgba(0, 0, 0, 0.1), 0 0 0 2px rgba(0, 229, 160, 0.08),
    0 0 12px rgba(0, 229, 160, 0.1);
}

.form-panel :deep(.el-input__inner) {
  height: 32px;
  color: #fff;
  background: transparent;
}

.form-panel :deep(.el-input__inner::placeholder),
.form-panel :deep(.el-select__placeholder) {
  color: rgba(255, 255, 255, 0.36);
}

.form-panel :deep(.el-input__prefix),
.form-panel :deep(.el-input__suffix),
.form-panel :deep(.el-select__suffix) {
  color: rgba(255, 255, 255, 0.5);
}

.form-panel .submit-btn {
  height: 46px;
  margin-top: 8px;
  border-radius: 999px;
  background-image: linear-gradient(135deg, #38bdf8 0%, #00e5a0 100%);
  box-shadow: 0 14px 34px rgba(0, 229, 160, 0.42);
}

.form-panel .form-hint {
  margin-top: 12px;
}

.form-panel .agreement {
  margin-top: 10px;
}

/* ---------- 窄屏：退回单列，隐藏品牌区 ---------- */
@media (max-width: 980px) {
  .auth-stage {
    width: 100%;
    max-width: 460px;
    height: auto;
    max-height: calc(100vh - 40px);
    flex-direction: column;
  }

  .brand-panel {
    display: none;
  }

  .form-panel {
    width: 100%;
    height: auto;
    max-height: calc(100vh - 40px);
  }
}

/* 矮屏笔记本：卡片高度自适应，不裁切 */
@media (max-height: 620px) and (min-width: 981px) {
  .auth-stage {
    height: calc(100vh - 40px);
  }
}
</style>
<template>
  <div class="placeholder animate-up">
    <div class="app-card placeholder-card">
      <div class="placeholder-icon">
        <el-icon><component :is="icon" /></el-icon>
      </div>
      <h2>{{ title }}</h2>
      <p>{{ desc }}</p>
      <el-tag effect="light" round size="large">页面开发中</el-tag>
    </div>
  </div>
</template>

<script setup>
/**
 * 模块占位页：路由与布局已就绪，等待各业务页面填充真实内容。
 */
defineProps({
  title: { type: String, required: true },
  desc: { type: String, default: '' },
  icon: { type: String, default: 'Grid' },
})
</script>

<style lang="scss" scoped>
.placeholder {
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 62vh;
}

.placeholder-card {
  width: 100%;
  max-width: 460px;
  padding: 48px 36px;
  text-align: center;
}

.placeholder-icon {
  width: 72px;
  height: 72px;
  margin: 0 auto 20px;
  display: grid;
  place-items: center;
  border-radius: var(--radius-lg);
  font-size: 34px;
  color: var(--brand-primary);
  background: var(--brand-gradient-soft);
  border: 1px solid var(--brand-primary-border);
}

h2 {
  font-size: 20px;
  font-weight: 700;
  color: var(--text-primary);
}

p {
  margin: 10px 0 20px;
  font-size: 13px;
  line-height: 1.7;
  color: var(--text-secondary);
}
</style>
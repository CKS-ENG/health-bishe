<template>
  <router-view />
</template>

<script setup>
// 应用根组件：仅承载路由出口与全局过渡，
// 具体布局（侧边栏 + 顶栏 + 内容区）由 @/layout/Layout.vue 负责。
</script>

<style lang="scss">
/* ==========================================================================
   极光微玻璃风（Aurora Glassmorphism）—— 全局设计令牌
   ========================================================================== */
:root {
  /* ---------- L0 画布：灰蓝渐变 ---------- */
  --aurora-gradient: linear-gradient(160deg, #b8cadd 0%, #a5bbd2 100%);

  /* ---------- 表面四级：L0 画布 / L1 卡片 / L2 子面板 / L3 控件 ---------- */
  --bg-base: #b0c4d8;
  --bg-card: linear-gradient(180deg, #e9f2fb 0%, #d3e3f1 100%);
  --bg-card-sub: #c3d5e7;
  --bg-panel: #cadbee;
  --bg-control: #c2d3e6;
  --bg-hover: #d0e0ef;

  /* ---------- 描边与高光：卡片受光面 ---------- */
  --stroke-card: #a9bfd5;
  --stroke-panel: rgba(16, 32, 56, 0.07);
  --highlight-card: inset 0 1px 0 rgba(255, 255, 255, 0.85), inset 0 -1px 0 rgba(16, 32, 56, 0.04);

  /* ---------- 三级投影：阴影统一用灰蓝，不用纯黑 ---------- */
  --shadow-e1: 0 1px 2px rgba(16, 32, 56, 0.1);
  --shadow-e2: 0 1px 2px rgba(16, 32, 56, 0.08), 0 8px 16px -6px rgba(16, 32, 56, 0.24);
  --shadow-e3: 0 1px 2px rgba(16, 32, 56, 0.08), 0 14px 26px -10px rgba(16, 32, 56, 0.34),
    0 30px 50px -24px rgba(16, 32, 56, 0.2);

  --brand-gradient: linear-gradient(135deg, #0ea5e9 0%, #10b981 100%);
  --shadow-soft: var(--shadow-e2);
  --shadow-primary: 0 6px 14px -4px rgba(14, 165, 233, 0.45);
  --radius-lg: 16px;
  --radius-md: 12px;
  --radius-sm: 10px;
  --text-main: #0f1b2d;
  --text-sub: #47546a;
  /* 原 #7a889c 压在卡片底上只有 2.75:1，投影仪下会糊成一片，
     改为 #52617a（≈4.8:1），层级靠字号/字重区分而不是靠"洗淡" */
  --text-muted: #52617a;

  /* ---------- 兼容既有变量：其余页面自动继承新主题 ---------- */
  --bg-page: #b0c4d8;

  --text-primary: var(--text-main);
  --text-regular: #334155;
  --text-secondary: var(--text-sub);
  --text-placeholder: #6b7c95;

  --brand-primary: #0ea5e9;
  --brand-primary-hover: #38bdf8;
  --brand-primary-active: #0284c7;
  --brand-primary-soft: rgba(14, 165, 233, 0.1);
  --brand-primary-border: rgba(14, 165, 233, 0.28);
  --brand-gradient-hover: linear-gradient(135deg, #38bdf8 0%, #34d399 100%);

  --border-color: #a9bfd5;
  --border-color-light: rgba(16, 32, 56, 0.06);

  --shadow-xs: 0 1px 2px rgba(16, 32, 56, 0.06);
  --shadow-sm: var(--shadow-e2);
  --shadow-md: var(--shadow-e2);
  --shadow-lg: var(--shadow-e3);
}

/* 大背景：固定的极光渐变，任何页面滚动都保持同一画面 */
html {
  min-height: 100%;
  background: var(--aurora-gradient) !important;
  background-attachment: fixed !important;
}

body {
  min-height: 100vh;
  background: var(--aurora-gradient) !important;
  background-attachment: fixed !important;
}

/* 极淡噪点纹理：消除大面积平涂的数码感，接近纸质 */
body::before {
  content: '';
  position: fixed;
  inset: 0;
  z-index: 0;
  pointer-events: none;
  opacity: 0.045;
  background-image: url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' width='140' height='140'%3E%3Cfilter id='n'%3E%3CfeTurbulence type='fractalNoise' baseFrequency='0.85' numOctaves='3' stitchTiles='stitch'/%3E%3C/filter%3E%3Crect width='140' height='140' filter='url(%23n)'/%3E%3C/svg%3E");
}

#app {
  position: relative;
  z-index: 1;
  min-height: 100vh;
  background: transparent;
}

/* ==========================================================================
   通用玻璃态卡片类（可复用）
   ========================================================================== */
.glass-card {
  position: relative;
  border-radius: 16px !important;
  background: var(--bg-card) !important;
  backdrop-filter: none !important;
  -webkit-backdrop-filter: none !important;
  border: 1px solid var(--stroke-card) !important;
  box-shadow: var(--highlight-card), var(--shadow-e2) !important;
}

/* ==========================================================================
   Element Plus：浮层玻璃化（下拉菜单 / 气泡卡片）
   这些节点默认 teleport 到 body，scoped 样式够不到，故在此全局覆盖
   ========================================================================== */
.el-popper.is-light,
.el-dropdown__popper.el-popper {
  border: 1px solid var(--stroke-card);
  border-radius: 18px;
  background: rgba(240, 246, 252, 0.72);
  box-shadow: var(--highlight-card), var(--shadow-e3);
  backdrop-filter: blur(20px) saturate(160%);
  -webkit-backdrop-filter: blur(20px) saturate(160%);
}

.el-dropdown-menu {
  padding: 8px !important;
}

.el-dropdown-menu__item {
  border-radius: 10px;
}
</style>
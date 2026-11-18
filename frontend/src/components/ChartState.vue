<template>
  <div class="chart-state" :style="{ minHeight: height }">
    <!-- 空数据 -->
    <svg v-if="type === 'empty'" class="state-art" viewBox="0 0 140 90" aria-hidden="true">
      <defs>
        <linearGradient id="state-bar" x1="0" y1="0" x2="0" y2="1">
          <stop offset="0%" stop-color="#3d8eff" stop-opacity="0.85" />
          <stop offset="100%" stop-color="#22d3ee" stop-opacity="0.12" />
        </linearGradient>
      </defs>
      <line
        x1="14"
        y1="76"
        x2="126"
        y2="76"
        stroke="rgba(120,170,255,.28)"
        stroke-width="1.5"
        stroke-linecap="round"
      />
      <rect x="24" y="52" width="14" height="24" rx="4" fill="url(#state-bar)" opacity="0.5" />
      <rect x="48" y="38" width="14" height="38" rx="4" fill="url(#state-bar)" opacity="0.72" />
      <rect x="72" y="58" width="14" height="18" rx="4" fill="url(#state-bar)" opacity="0.42" />
      <rect x="96" y="22" width="14" height="54" rx="4" fill="url(#state-bar)" />
      <circle cx="120" cy="20" r="13" fill="rgba(34,211,238,.12)" stroke="rgba(34,211,238,.5)" />
      <path
        d="M120 14v8M120 25.4v.6"
        stroke="#22d3ee"
        stroke-width="2"
        stroke-linecap="round"
      />
    </svg>

    <!-- 加载失败 -->
    <svg v-else class="state-art" viewBox="0 0 140 90" aria-hidden="true">
      <line
        x1="14"
        y1="76"
        x2="126"
        y2="76"
        stroke="rgba(255,140,120,.28)"
        stroke-width="1.5"
        stroke-linecap="round"
      />
      <rect x="30" y="50" width="14" height="26" rx="4" fill="rgba(255,122,69,.22)" />
      <rect x="54" y="60" width="14" height="16" rx="4" fill="rgba(255,122,69,.16)" />
      <rect x="78" y="44" width="14" height="32" rx="4" fill="rgba(255,122,69,.22)" />
      <circle cx="114" cy="30" r="16" fill="rgba(255,122,69,.14)" stroke="rgba(255,122,69,.62)" />
      <path
        d="M114 22v10M114 38.4v.6"
        stroke="#ff8a5c"
        stroke-width="2.4"
        stroke-linecap="round"
      />
    </svg>

    <p class="state-title">{{ title }}</p>
    <p v-if="desc" class="state-desc">{{ desc }}</p>
    <el-button v-if="retry" class="state-btn" size="small" round @click="$emit('retry')">
      <el-icon><RefreshRight /></el-icon>
      重新加载
    </el-button>
  </div>
</template>

<script setup>
defineProps({
  /** empty：暂无数据；error：加载失败 */
  type: { type: String, default: 'empty' },
  title: { type: String, default: '暂无数据' },
  desc: { type: String, default: '' },
  /** 占位高度，建议与替换掉的图表高度一致，避免布局跳动 */
  height: { type: String, default: '260px' },
  /** 是否展示"重新加载"按钮 */
  retry: { type: Boolean, default: false },
})

defineEmits(['retry'])
</script>

<style lang="scss" scoped>
.chart-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 6px;
  text-align: center;
}

.state-art {
  width: 124px;
  margin-bottom: 4px;
  opacity: 0.9;
}

.state-title {
  font-size: 13px;
  font-weight: 600;
  color: var(--dash-text-2, #93aacd);
}

.state-desc {
  font-size: 12px;
  line-height: 1.6;
  color: var(--dash-text-3, #6b83a8);
}

.state-btn {
  margin-top: 10px;
  color: #dbe9ff;
  background: rgba(61, 142, 255, 0.16);
  border-color: rgba(90, 150, 255, 0.36);

  &:hover {
    color: #fff;
    background: rgba(61, 142, 255, 0.3);
    border-color: rgba(90, 160, 255, 0.62);
  }
}
</style>
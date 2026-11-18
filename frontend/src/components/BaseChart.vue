<template>
  <div ref="containerRef" class="base-chart" :style="{ height }" />
</template>

<script setup>
import { onBeforeUnmount, onMounted, ref, shallowRef, watch } from 'vue'

import echarts from '@/utils/echarts'

const props = defineProps({
  /** ECharts option，变化时自动重绘 */
  option: { type: Object, required: true },
  /** 图表高度 */
  height: { type: String, default: '320px' },
})

const containerRef = ref()
const chart = shallowRef(null)
let resizeObserver = null
let resizeTimer = 0

function render() {
  if (!chart.value) return
  // notMerge = true：系列数量或维度变化时不会残留旧数据
  chart.value.setOption(props.option, true)
}

/**
 * 容器宽度变化时合并重绘。
 * 侧边栏展开/收起是 300ms 的连续动画，容器宽度每帧都在变，
 * 如果每帧都同步 resize()，ECharts 会每帧重排重绘整张画布，直接掉帧；
 * 这里用尾触发把整段动画合并成结束后的单次 resize。
 */
function scheduleResize() {
  clearTimeout(resizeTimer)
  resizeTimer = setTimeout(() => {
    chart.value?.resize()
  }, 120)
}

onMounted(() => {
  chart.value = echarts.init(containerRef.value)
  render()

  // 侧边栏折叠、窗口缩放都会改变容器宽度，统一用 ResizeObserver 跟随
  resizeObserver = new ResizeObserver(scheduleResize)
  resizeObserver.observe(containerRef.value)
})

watch(() => props.option, render, { deep: true })

onBeforeUnmount(() => {
  clearTimeout(resizeTimer)
  resizeObserver?.disconnect()
  resizeObserver = null
  chart.value?.dispose()
  chart.value = null
})
</script>

<style scoped>
.base-chart {
  width: 100%;
}
</style>
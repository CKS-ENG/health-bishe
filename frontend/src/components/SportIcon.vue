<template>
  <svg
    class="sport-icon"
    viewBox="0 0 24 24"
    fill="none"
    stroke="currentColor"
    stroke-width="1.8"
    stroke-linecap="round"
    stroke-linejoin="round"
    aria-hidden="true"
  >
    <circle v-for="(c, i) in icon.circles" :key="`c${i}`" :cx="c[0]" :cy="c[1]" :r="c[2]" />
    <path v-for="(d, i) in icon.paths" :key="`p${i}`" :d="d" />
  </svg>
</template>

<script setup>
import { computed } from 'vue'

/**
 * 自绘运动图标
 *
 * key 与 sport_category.icon 字段一一对应；全部采用 24x24 描边风格，
 * 与 Element Plus 图标保持一致的视觉语言（Element Plus 无跑步/骑行/游泳类图标）。
 */
const ICONS = {
  /* 跑步：前倾躯干 + 前后分腿 + 摆臂 */
  run: {
    circles: [[15.4, 5, 2]],
    paths: [
      'M14.2 8.2 11.6 12.4',
      'M11.6 12.4 14.6 14.6 13.6 18.6',
      'M11.6 12.4 8.8 14.8 10.2 18.8',
      'M14.2 8.2 16.6 10.4 15.4 12.6',
      'M14.2 8.2 11.4 9.4 9.2 8.6',
    ],
  },

  /* 快走：躯干直立、步幅与摆臂更收敛 */
  walk: {
    circles: [[15.6, 4.8, 1.9]],
    paths: [
      'M15 7.6 13.6 12.6',
      'M13.6 12.6 15.6 16 15 19.4',
      'M13.6 12.6 11.4 16 11.8 19.6',
      'M15 7.6 16.4 11.6',
      'M15 7.6 13.6 11.6',
    ],
  },

  /* 骑行：双轮 + 车架三角 + 车把座垫 */
  ride: {
    circles: [
      [6, 16.2, 3.4],
      [18, 16.2, 3.4],
    ],
    paths: [
      'M6 16.2 9.8 10.4',
      'M9.8 10.4 11.4 16.2 16.2 10.6 9.8 10.4',
      'M6 16.2 11.4 16.2',
      'M16.2 10.6 17.2 8.6',
      'M9.8 10.4 8.8 8.8',
    ],
  },

  /* 游泳：头部 + 划水臂 + 水面波纹 */
  swim: {
    circles: [[13.8, 8.6, 1.9]],
    paths: [
      'M2.6 17.4c1.5.9 2.9.9 4.4 0s2.9-.9 4.4 0 2.9.9 4.4 0 2.9-.9 4.4 0',
      'M12.2 10.6 8.6 12.6',
      'M15.4 10.4 18.4 11.8',
    ],
  },

  /* 力量训练：哑铃 */
  gym: {
    circles: [],
    paths: [
      'M7.8 12h8.4',
      'M7.8 8.6v6.8',
      'M5.6 9.8v4.4',
      'M16.2 8.6v6.8',
      'M18.4 9.8v4.4',
    ],
  },

  /* 篮球：球体 + 经纬纹路 */
  basketball: {
    circles: [[12, 12, 8.8]],
    paths: [
      'M12 3.2v17.6',
      'M3.2 12h17.6',
      'M6 5.4c2.8 3.4 2.8 9.8 0 13.2',
      'M18 5.4c-2.8 3.4-2.8 9.8 0 13.2',
    ],
  },

  /* 羽毛球：球拍 + 拍面网线 */
  badminton: {
    circles: [[14.4, 8.4, 5.2]],
    paths: ['M10.6 12.2 4.6 18.2', 'M14.4 3.2v10.4', 'M9.2 8.4h10.4'],
  },

  /* 跳绳：绳弧 + 跳跃人形 */
  jump: {
    circles: [[12, 6.4, 1.6]],
    paths: [
      'M4.6 18.6c0-5.6 3.3-9.4 7.4-9.4s7.4 3.8 7.4 9.4',
      'M12 8.2v3.6',
      'M12 11.8 10.6 15',
      'M12 11.8 13.4 15',
      'M12 9.6 10.2 11.4',
      'M12 9.6 13.8 11.4',
    ],
  },

  /* 瑜伽：莲花坐姿 */
  yoga: {
    circles: [[12, 4.6, 2.1]],
    paths: [
      'M12 6.8v5',
      'M12 9.6 8.6 12.4',
      'M12 9.6 15.4 12.4',
      'M8.6 12.4c-1 1.8 0 3.4 3.4 3.4s4.4-1.6 3.4-3.4',
    ],
  },

  /* 其他：加号圆 */
  other: {
    circles: [[12, 12, 8.4]],
    paths: ['M12 8.2v7.6', 'M8.2 12h7.6'],
  },
}

const props = defineProps({
  /** 对应 sport_category.icon，未知时回退到 other */
  name: { type: String, default: 'other' },
})

const icon = computed(() => ICONS[props.name] || ICONS.other)
</script>

<style scoped>
.sport-icon {
  width: 1em;
  height: 1em;
  display: block;
}
</style>
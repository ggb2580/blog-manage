<template>
  <span class="nf-root" :aria-label="fullText" role="text" :style="{ '--nf-duration': duration + 'ms' }">
    <span class="nf-visual" aria-hidden="true">
      <TransitionGroup name="nf-char" tag="span" class="nf-chars">
        <span
          v-for="item in chars"
          :key="item.key"
          class="nf-char"
          :class="{ 'nf-char--digit': item.isDigit, 'nf-char--dot': item.char === '.' || item.char === ',' }"
        >
          <template v-if="item.isDigit">
            <span class="nf-col" :style="{ transform: `translateY(-${item.digit}em)` }">
              <span v-for="n in 10" :key="n" class="nf-num">{{ n - 1 }}</span>
            </span>
          </template>
          <template v-else>{{ item.char }}</template>
        </span>
      </TransitionGroup>
      <span v-if="prefix" class="nf-affix nf-prefix">{{ prefix }}</span>
      <span v-if="suffix" class="nf-affix nf-suffix">{{ suffix }}</span>
    </span>
  </span>
</template>

<script setup>
import { computed } from 'vue'
import { formatNumber, toFlowChars } from '../../utils/numberFlow'

const props = defineProps({
  value: { type: [Number, String], default: 0 },
  prefix: { type: String, default: '' },
  suffix: { type: String, default: '' },
  decimals: { type: Number, default: 0 },
  separator: { type: String, default: ',' },
  duration: { type: Number, default: 600 }
})

const fullText = computed(() => `${props.prefix}${formatNumber(props.value, { decimals: props.decimals, separator: props.separator })}${props.suffix}`)

const chars = computed(() => {
  const list = toFlowChars(formatNumber(props.value, { decimals: props.decimals, separator: props.separator }))
  const total = list.length
  return list.map((char, index) => {
    const isDigit = char >= '0' && char <= '9'
    return {
      char,
      isDigit,
      digit: isDigit ? Number(char) : 0,
      // 从右往左固定列位置，数字位数变化时已有列保持复用，新列由 TransitionGroup 滑入
      key: `p${total - 1 - index}`
    }
  })
})
</script>

<style scoped>
.nf-root {
  display: inline-flex;
  align-items: baseline;
  font-variant-numeric: tabular-nums;
  line-height: 1;
}
.nf-visual {
  display: inline-flex;
  align-items: baseline;
  line-height: 1;
}
.nf-chars {
  display: inline-flex;
  align-items: baseline;
  line-height: 1;
}
.nf-char {
  display: inline-flex;
  align-items: baseline;
  line-height: 1;
}
.nf-affix {
  display: inline-block;
  line-height: 1;
}
.nf-prefix {
  margin-right: 0.12em;
}
.nf-suffix {
  margin-left: 0.12em;
}
/* 仅最外层字符槽裁剪滚动区；数字列本身必须允许溢出，否则平移后整列会被自身 overflow 裁掉 */
.nf-char--digit {
  height: 1em;
  overflow: hidden;
  line-height: 1;
}
.nf-col {
  display: inline-flex;
  flex-direction: column;
  align-self: flex-start;
  line-height: 1;
  transition: transform var(--nf-duration, 600ms) cubic-bezier(0.22, 0.85, 0.25, 1);
  will-change: transform;
}
.nf-num {
  display: block;
  flex: none;
  height: 1em;
  line-height: 1;
  text-align: center;
}
.nf-char--dot {
  transform: translateY(-0.06em);
}
.nf-char-enter-active {
  transition: opacity 0.28s ease, transform 0.28s cubic-bezier(0.22, 0.85, 0.25, 1);
}
.nf-char-enter-from {
  opacity: 0;
  transform: translateY(0.5em) scale(0.85);
}
.nf-char-leave-active {
  transition: opacity 0.18s ease;
  position: absolute;
  opacity: 0;
}
@media (prefers-reduced-motion: reduce) {
  .nf-col,
  .nf-char-enter-active,
  .nf-char-leave-active {
    transition: none;
  }
}
</style>

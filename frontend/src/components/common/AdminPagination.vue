<template>
  <div v-if="total > 0" class="ap-root">
    <span class="ap-summary" aria-live="polite">
      显示 <strong>{{ rangeStart }}–{{ rangeEnd }}</strong> 条 · 共 <strong>{{ total }}</strong> 条<template v-if="totalPages > 1"> · 第 {{ page }} / {{ totalPages }} 页</template>
    </span>
    <el-pagination
      :current-page="page"
      :page-size="size"
      :page-sizes="pageSizes"
      :total="total"
      :pager-count="pagerCount"
      :size="compact ? 'small' : 'default'"
      layout="sizes, prev, pager, next, jumper"
      @current-change="onPage"
      @size-change="onSize"
    />
  </div>
</template>

<script setup>
import { computed } from 'vue'

/**
 * 后台统一分页条：总数 / 每页条数 / 页码 / 跳页。
 * 受控组件：page、size 通过 v-model:page / v-model:size 传入，变更后触发 change({ page, size })。
 */
const props = defineProps({
  page: { type: Number, default: 1 },
  size: { type: Number, default: 10 },
  total: { type: Number, default: 0 },
  pageSizes: { type: Array, default: () => [10, 20, 50] },
  pagerCount: { type: Number, default: 5 },
  compact: { type: Boolean, default: true }
})
const emit = defineEmits(['update:page', 'update:size', 'change'])

const totalPages = computed(() => Math.max(1, Math.ceil((props.total || 0) / (props.size || 1))))
const safePage = computed(() => Math.min(Math.max(1, props.page), totalPages.value))
const rangeStart = computed(() => (safePage.value - 1) * Math.max(1, props.size) + 1)
const rangeEnd = computed(() => Math.min(props.total || 0, safePage.value * Math.max(1, props.size)))

function onPage(next) {
  if (next === props.page) return
  emit('update:page', next)
  emit('change', { page: next, size: props.size })
}

function onSize(next) {
  if (next === props.size) return
  emit('update:size', next)
  if (props.page !== 1) emit('update:page', 1)
  emit('change', { page: 1, size: next })
}
</script>

<style scoped>
.ap-root {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
  margin-top: 14px;
  padding: 0 2px;
}
.ap-summary {
  font-size: 12.5px;
  color: var(--color-text-tertiary, #a1a1aa);
  font-variant-numeric: tabular-nums;
}
.ap-summary strong {
  font-weight: 600;
  color: var(--color-text-secondary, #52525b);
}
.ap-root :deep(.el-pagination) {
  padding: 0;
  font-weight: 500;
}
.ap-root :deep(.el-pagination__total),
.ap-root :deep(.el-pagination__jump) {
  font-size: 12.5px;
  color: var(--color-text-tertiary, #a1a1aa);
  margin-left: 6px;
}
.ap-root :deep(.el-pagination__jump .el-input) {
  width: 46px;
  margin-left: 4px;
}
.ap-root :deep(.el-pagination__sizes .el-select) {
  width: 100px;
}
.ap-root :deep(.el-pagination__sizes .el-select__wrapper) {
  min-height: 28px;
  padding: 2px 8px;
  font-size: 12.5px;
}
@media (max-width: 640px) {
  .ap-root { justify-content: center; }
  .ap-root :deep(.el-pagination__jump),
  .ap-root :deep(.el-pagination__sizes) { display: none; }
}
</style>

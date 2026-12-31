<template>
  <div v-if="total > 0" class="devos-pagination">
    <span v-if="showTotal" class="pagination-total">共 {{ total }} 条</span>
    <el-pagination
      :current-page="page"
      :page-size="size"
      :page-sizes="sizes"
      :total="total"
      :layout="layout"
      :disabled="disabled"
      :pager-count="5"
      background
      @current-change="handlePageChange"
      @size-change="handleSizeChange"
    />
  </div>
</template>

<script setup lang="ts">
/**
 * 分页封装：沿用后端 page（从 1 开始）/ size（默认 10、上限 100）约定。
 * 父组件用 v-model:page 与 v-model:size 双向绑定，翻页后由父组件重新请求接口。
 */
const props = withDefaults(
  defineProps<{
    page: number
    size: number
    total: number
    sizes?: number[]
    layout?: string
    disabled?: boolean
    showTotal?: boolean
  }>(),
  {
    sizes: () => [10, 20, 50],
    layout: 'prev, pager, next, sizes',
    disabled: false,
    showTotal: true
  }
)

const emit = defineEmits<{
  (event: 'update:page', value: number): void
  (event: 'update:size', value: number): void
  (event: 'change', payload: { page: number; size: number }): void
}>()

function handlePageChange(nextPage: number): void {
  emit('update:page', nextPage)
  emit('change', { page: nextPage, size: props.size })
}

function handleSizeChange(nextSize: number): void {
  // 切换每页条数时回到第一页，避免落在越界页
  emit('update:size', nextSize)
  emit('update:page', 1)
  emit('change', { page: 1, size: nextSize })
}
</script>

<style scoped>
.devos-pagination {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: flex-end;
  gap: 12px;
  padding-top: 12px;
}

.pagination-total {
  font-size: 12px;
  color: var(--devos-color-text-muted);
}
</style>

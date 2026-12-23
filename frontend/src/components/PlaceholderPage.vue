<template>
  <div class="placeholder-page">
    <div class="page-head">
      <h2 class="page-title">{{ title }}</h2>
      <p v-if="subtitle" class="page-desc">{{ subtitle }}</p>
    </div>
    <div class="page-card placeholder-card">
      <el-empty :description="description" :image-size="120" />
    </div>
  </div>
</template>

<script setup lang="ts">
// 占位页统一组件：标题 + 空状态，后续阶段接入真实业务内容
withDefaults(
  defineProps<{
    title: string
    subtitle?: string
    description?: string
  }>(),
  {
    subtitle: '',
    description: '该模块将在后续阶段接入'
  }
)
</script>

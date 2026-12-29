<template>
  <div ref="origin" class="flip-origin" @click="open">
    <slot />
  </div>

  <Teleport to="body">
    <template v-if="expanded">
      <div class="flip-overlay" @click="close" />
      <div ref="floating" class="flip-card" :style="floatingStyle" @click.stop>
        <div class="flip-card-head">
          <span class="flip-card-title">{{ title }}</span>
          <button type="button" class="flip-close" @click="close" aria-label="收起">×</button>
        </div>
        <div class="flip-card-body">
          <slot name="expanded" />
        </div>
      </div>
    </template>
  </Teleport>
</template>

<script setup lang="ts">
import { nextTick, ref, type CSSProperties } from 'vue'

defineProps<{ title?: string }>()
const emit = defineEmits<{ (e: 'close'): void }>()

const origin = ref<HTMLElement | null>(null)
const floating = ref<HTMLElement | null>(null)
const expanded = ref(false)
const floatingStyle = ref<CSSProperties>({})
let fromRect: DOMRect | null = null

async function open() {
  if (!origin.value) return
  fromRect = origin.value.getBoundingClientRect()
  const target = {
    left: 36, top: 36,
    width: window.innerWidth - 72,
    height: window.innerHeight - 72
  }
  // 起始位置 = 原位 rect
  floatingStyle.value = {
    left: `${fromRect.left}px`, top: `${fromRect.top}px`,
    width: `${fromRect.width}px`, height: `${fromRect.height}px`,
    borderRadius: '12px'
  }
  expanded.value = true
  await nextTick()
  // 下一帧过渡到全屏
  requestAnimationFrame(() => {
    requestAnimationFrame(() => {
      floatingStyle.value = {
        left: `${target.left}px`, top: `${target.top}px`,
        width: `${target.width}px`, height: `${target.height}px`,
        borderRadius: '16px'
      }
    })
  })
}

async function close() {
  if (!fromRect) return
  floatingStyle.value = {
    left: `${fromRect.left}px`, top: `${fromRect.top}px`,
    width: `${fromRect.width}px`, height: `${fromRect.height}px`,
    borderRadius: '12px'
  }
  await new Promise((r) => setTimeout(r, 460))
  expanded.value = false
  fromRect = null
  emit('close')
}
</script>

<style scoped>
.flip-origin { cursor: pointer; }
.flip-card-head {
  position: sticky; top: 0; z-index: 2;
  display: flex; align-items: center; justify-content: space-between;
  padding: 16px 22px;
  background: var(--devos-color-surface);
  border-bottom: 1px solid var(--devos-color-border);
}
.flip-card-title { font-size: 16px; font-weight: 600; color: var(--devos-color-text); }
.flip-close {
  width: 30px; height: 30px; border-radius: 8px; border: 1px solid var(--devos-color-border);
  background: var(--devos-color-surface-raised); color: var(--devos-color-text-secondary);
  font-size: 20px; line-height: 1; cursor: pointer;
  transition: color 160ms ease, border-color 160ms ease;
}
.flip-close:hover { color: var(--devos-color-primary); border-color: var(--devos-color-primary); }
.flip-card-body { padding: 22px; }
</style>

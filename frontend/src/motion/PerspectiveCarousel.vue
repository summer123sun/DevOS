<template>
  <div class="pcarousel" :style="{ '--glow-x': glowX + '%', '--glow-y': glowY + '%', '--glow-color': glowColor }">
    <div class="pcarousel-glow" />
    <div class="pcarousel-stage">
      <button
        v-for="(slide, i) in slides"
        :key="slide.id"
        type="button"
        class="pcard"
        :class="{ 'is-active': i === active }"
        :style="cardStyle(i)"
        @click="active = i"
      >
        <span class="pcard-badge">{{ slide.tag }}</span>
        <h3 class="pcard-title">{{ slide.title }}</h3>
        <p class="pcard-desc">{{ slide.desc }}</p>
        <span class="pcard-foot">{{ slide.foot }}</span>
      </button>
    </div>
    <div class="pcarousel-controls">
      <button type="button" class="pc-arrow" @click="prev" aria-label="上一个">‹</button>
      <div class="pc-dots">
        <button
          v-for="(s, i) in slides"
          :key="s.id"
          type="button"
          class="pc-dot"
          :class="{ 'is-active': i === active }"
          @click="active = i"
          aria-label="切换"
        />
      </div>
      <button type="button" class="pc-arrow" @click="next" aria-label="下一个">›</button>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref, type CSSProperties } from 'vue'

export interface CarouselSlide {
  id: string
  tag: string
  title: string
  desc: string
  foot: string
  glow?: string
}

const props = defineProps<{
  slides: CarouselSlide[]
  autoplay?: number
}>()

const active = ref(0)
const glowX = ref(50)
const glowY = ref(50)
const glowColor = computed(() => props.slides[active.value]?.glow || 'rgba(102, 88, 217, 0.22)')
let timer: ReturnType<typeof setInterval> | null = null

const offset = (i: number) => {
  let d = i - active.value
  const n = props.slides.length
  if (d > n / 2) d -= n
  if (d < -n / 2) d += n
  return d
}
function cardStyle(i: number): CSSProperties {
  const d = offset(i)
  const abs = Math.abs(d)
  return {
    transform: `translateX(${d * 46}%) translateZ(${-abs * 130}px) rotateY(${d * -38}deg) scale(${1 - abs * 0.08})`,
    opacity: abs > 2 ? 0 : 1 - abs * 0.18,
    zIndex: 10 - abs,
    filter: abs > 0 ? `brightness(${1 - abs * 0.06})` : 'none',
    pointerEvents: abs > 2 ? 'none' : 'auto'
  }
}
function syncGlow() {
  glowX.value = 30 + active.value * 16
  glowY.value = 40 + (active.value % 2) * 22
}
function next() { active.value = (active.value + 1) % props.slides.length; syncGlow() }
function prev() { active.value = (active.value - 1 + props.slides.length) % props.slides.length; syncGlow() }

onMounted(() => {
  syncGlow()
  if (props.autoplay !== 0) timer = setInterval(next, props.autoplay ?? 4200)
})
onBeforeUnmount(() => { if (timer) clearInterval(timer) })
</script>

<style scoped>
.pcarousel {
  position: relative;
  overflow: hidden;
  border-radius: var(--devos-radius-card);
  background: linear-gradient(150deg, #f5f3ff 0%, #f7f8fc 60%, #eef0fb 100%);
  border: 1px solid var(--devos-color-border);
  padding: 26px 0 18px;
}
.pcarousel-glow {
  position: absolute;
  inset: -30%;
  pointer-events: none;
  background: radial-gradient(420px circle at var(--glow-x) var(--glow-y), var(--glow-color), transparent 68%);
  transition: background 600ms ease;
}
.pcarousel-stage {
  position: relative;
  height: 224px;
  display: flex;
  align-items: center;
  justify-content: center;
  perspective: 1100px;
  transform-style: preserve-3d;
}
.pcard {
  position: absolute;
  width: 300px;
  height: 190px;
  padding: 20px 22px;
  border-radius: 14px;
  border: 1px solid rgba(102, 88, 217, 0.16);
  background: rgba(255, 255, 255, 0.94);
  box-shadow: 0 14px 36px rgba(37, 40, 58, 0.12);
  text-align: left;
  font-family: inherit;
  cursor: pointer;
  display: flex;
  flex-direction: column;
  gap: 8px;
  transition: transform 620ms cubic-bezier(0.22, 1, 0.36, 1), opacity 500ms ease, filter 500ms ease, box-shadow 300ms ease;
  backface-visibility: hidden;
}
.pcard.is-active { box-shadow: 0 22px 52px rgba(102, 88, 217, 0.24); border-color: rgba(102, 88, 217, 0.42); }
.pcard-badge {
  align-self: flex-start;
  padding: 2px 9px;
  border-radius: 999px;
  background: var(--devos-color-primary-light);
  color: var(--devos-color-primary);
  font-size: 11px;
  font-weight: 600;
}
.pcard-title { margin: 2px 0 0; font-size: 17px; font-weight: 600; color: var(--devos-color-text); }
.pcard-desc { margin: 0; font-size: 12.5px; line-height: 1.65; color: var(--devos-color-text-secondary); flex: 1; }
.pcard-foot { font-size: 11px; color: var(--devos-color-text-muted); }
.pcarousel-controls {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 16px;
  margin-top: 6px;
}
.pc-arrow {
  width: 30px; height: 30px; border-radius: 50%;
  border: 1px solid var(--devos-color-border);
  background: #fff;
  color: var(--devos-color-text-secondary);
  font-size: 20px; line-height: 1;
  cursor: pointer;
  transition: transform 180ms ease, color 180ms ease, border-color 180ms ease;
}
.pc-arrow:hover { color: var(--devos-color-primary); border-color: var(--devos-color-primary); transform: scale(1.1); }
.pc-dots { display: flex; gap: 7px; }
.pc-dot {
  width: 7px; height: 7px; border-radius: 999px; border: 0;
  background: #d5d3ec; cursor: pointer; padding: 0;
  transition: width 260ms ease, background 260ms ease;
}
.pc-dot.is-active { width: 22px; background: var(--devos-color-primary); }
@media (prefers-reduced-motion: reduce) {
  .pcard, .pc-arrow, .pc-dot { transition-duration: 0.01ms !important; }
}
</style>

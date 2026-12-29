<template>
  <div class="aurora-backdrop" aria-hidden="true">
    <div class="aurora-base" />
    <div class="aurora-blob aurora-blob-1" />
    <div class="aurora-blob aurora-blob-2" />
    <div class="aurora-blob aurora-blob-3" />
    <div class="aurora-blob aurora-blob-4" />
    <div class="aurora-grid" />
    <div class="aurora-vignette" />
  </div>
</template>

<script setup lang="ts">
// 纯装饰性极光空间背景：固定定位、不拦截事件、仅 transform/opacity 动画
</script>

<style scoped>
.aurora-backdrop {
  position: fixed;
  inset: 0;
  z-index: -1;
  overflow: hidden;
  pointer-events: none;
  background: #080b1c;
}
.aurora-base {
  position: absolute;
  inset: 0;
  background:
    radial-gradient(120% 90% at 15% 0%, #141338 0%, transparent 55%),
    radial-gradient(100% 80% at 100% 100%, #0e1636 0%, transparent 60%),
    linear-gradient(160deg, #080b1c 0%, #0c0f2a 48%, #0a0d24 100%);
}
.aurora-blob {
  position: absolute;
  border-radius: 50%;
  filter: blur(90px);
  opacity: 0.5;
  will-change: transform;
}
.aurora-blob-1 {
  width: 620px; height: 620px;
  top: -180px; left: 8%;
  background: radial-gradient(circle, rgba(107, 92, 255, 0.55), rgba(107, 92, 255, 0) 70%);
  animation: drift-1 26s ease-in-out infinite alternate;
}
.aurora-blob-2 {
  width: 560px; height: 560px;
  top: 6%; right: -120px;
  background: radial-gradient(circle, rgba(56, 189, 248, 0.38), rgba(56, 189, 248, 0) 70%);
  animation: drift-2 32s ease-in-out infinite alternate;
}
.aurora-blob-3 {
  width: 680px; height: 680px;
  bottom: -260px; left: 28%;
  background: radial-gradient(circle, rgba(192, 107, 255, 0.34), rgba(192, 107, 255, 0) 70%);
  animation: drift-3 30s ease-in-out infinite alternate;
}
.aurora-blob-4 {
  width: 420px; height: 420px;
  bottom: 10%; right: 12%;
  background: radial-gradient(circle, rgba(244, 114, 182, 0.22), rgba(244, 114, 182, 0) 70%);
  animation: drift-1 36s ease-in-out infinite alternate-reverse;
}
/* 极细网格，营造空间纵深 */
.aurora-grid {
  position: absolute;
  inset: 0;
  background-image:
    linear-gradient(rgba(255, 255, 255, 0.022) 1px, transparent 1px),
    linear-gradient(90deg, rgba(255, 255, 255, 0.022) 1px, transparent 1px);
  background-size: 48px 48px;
  mask-image: radial-gradient(ellipse 80% 70% at 50% 30%, #000 20%, transparent 100%);
  -webkit-mask-image: radial-gradient(ellipse 80% 70% at 50% 30%, #000 20%, transparent 100%);
}
.aurora-vignette {
  position: absolute;
  inset: 0;
  background: radial-gradient(ellipse 100% 100% at 50% 40%, transparent 55%, rgba(4, 6, 18, 0.55) 100%);
}

@keyframes drift-1 {
  from { transform: translate3d(0, 0, 0) scale(1); }
  to   { transform: translate3d(80px, 60px, 0) scale(1.14); }
}
@keyframes drift-2 {
  from { transform: translate3d(0, 0, 0) scale(1); }
  to   { transform: translate3d(-90px, 80px, 0) scale(1.1); }
}
@keyframes drift-3 {
  from { transform: translate3d(0, 0, 0) scale(1); }
  to   { transform: translate3d(60px, -70px, 0) scale(1.16); }
}
@media (prefers-reduced-motion: reduce) {
  .aurora-blob { animation: none; }
}
</style>

<template>
  <div class="aurora-backdrop" aria-hidden="true">
    <div class="aurora-base" />
    <div class="aurora-blob aurora-blob-1" />
    <div class="aurora-blob aurora-blob-2" />
    <div class="aurora-blob aurora-blob-3" />
    <div class="aurora-blob aurora-blob-4" />

    <!-- 高清明亮 3D 玻璃丝带：纯矢量多层叠加，零 feGaussianBlur，整层 GPU 合成飘动 -->
    <svg class="aurora-ribbon" viewBox="0 0 1600 1000" preserveAspectRatio="xMidYMid slice">
      <defs>
        <linearGradient id="ribbonBody" x1="0%" y1="0%" x2="100%" y2="100%">
          <stop offset="0%" stop-color="#b3a4ff" stop-opacity="0.82" />
          <stop offset="28%" stop-color="#6f9dff" stop-opacity="0.62" />
          <stop offset="55%" stop-color="#4fd8f8" stop-opacity="0.78" />
          <stop offset="80%" stop-color="#8b7cf8" stop-opacity="0.6" />
          <stop offset="100%" stop-color="#c084fc" stop-opacity="0.75" />
        </linearGradient>
        <linearGradient id="ribbonSheen" x1="0%" y1="0%" x2="100%" y2="40%">
          <stop offset="0%" stop-color="#ffffff" stop-opacity="0.05" />
          <stop offset="30%" stop-color="#dff0ff" stop-opacity="0.95" />
          <stop offset="55%" stop-color="#ffffff" stop-opacity="0.7" />
          <stop offset="80%" stop-color="#bfe9ff" stop-opacity="0.9" />
          <stop offset="100%" stop-color="#ffffff" stop-opacity="0.05" />
        </linearGradient>
        <linearGradient id="ribbonCore" x1="0%" y1="0%" x2="100%" y2="100%">
          <stop offset="0%" stop-color="#e6e0ff" stop-opacity="0.5" />
          <stop offset="50%" stop-color="#8fd8ff" stop-opacity="0.35" />
          <stop offset="100%" stop-color="#e6c9ff" stop-opacity="0.45" />
        </linearGradient>
      </defs>

      <g class="ribbon-a">
        <!-- 用多层宽而淡的描边叠加模拟光晕，替代 feGaussianBlur -->
        <path d="M-200 720 C 200 260, 520 820, 820 440 S 1360 120, 1800 480"
          fill="none" stroke="url(#ribbonBody)" stroke-width="220" stroke-linecap="round" opacity="0.06" />
        <path d="M-200 720 C 200 260, 520 820, 820 440 S 1360 120, 1800 480"
          fill="none" stroke="url(#ribbonBody)" stroke-width="160" stroke-linecap="round" opacity="0.10" />
        <path d="M-200 720 C 200 260, 520 820, 820 440 S 1360 120, 1800 480"
          fill="none" stroke="url(#ribbonBody)" stroke-width="96" stroke-linecap="round" opacity="0.62" />
        <path d="M-200 720 C 200 260, 520 820, 820 440 S 1360 120, 1800 480"
          fill="none" stroke="url(#ribbonCore)" stroke-width="54" stroke-linecap="round" opacity="0.55" />
        <path d="M-200 706 C 200 246, 520 806, 820 426 S 1360 106, 1800 466"
          fill="none" stroke="url(#ribbonSheen)" stroke-width="2" stroke-linecap="round" opacity="0.42" />
      </g>

      <g class="ribbon-b">
        <path d="M-160 260 C 260 660, 620 140, 980 560 S 1440 720, 1800 300"
          fill="none" stroke="url(#ribbonBody)" stroke-width="110" stroke-linecap="round" opacity="0.08" />
        <path d="M-160 260 C 260 660, 620 140, 980 560 S 1440 720, 1800 300"
          fill="none" stroke="url(#ribbonBody)" stroke-width="58" stroke-linecap="round" opacity="0.46" />
        <path d="M-160 260 C 260 660, 620 140, 980 560 S 1440 720, 1800 300"
          fill="none" stroke="url(#ribbonBody)" stroke-width="44" stroke-linecap="round" opacity="0.5" />
        <path d="M-160 246 C 260 646, 620 126, 980 546 S 1440 706, 1800 286"
          fill="none" stroke="url(#ribbonSheen)" stroke-width="1.8" stroke-linecap="round" opacity="0.38" />
      </g>
    </svg>

    <div class="aurora-vignette" />
  </div>
</template>

<script setup lang="ts">
// 全站统一极光空间背景 + 高清玻璃丝带：零滤镜、仅 transform 合成动画
</script>

<style scoped>
.aurora-backdrop {
  position: fixed;
  inset: 0;
  z-index: -1;
  overflow: hidden;
  pointer-events: none;
  contain: strict;
  background: #080b1c;
}
.aurora-base {
  position: absolute;
  inset: 0;
  background:
    radial-gradient(120% 90% at 15% 0%, #171540 0%, transparent 55%),
    radial-gradient(100% 80% at 100% 100%, #0e1a3e 0%, transparent 60%),
    linear-gradient(160deg, #080b1c 0%, #0c1030 48%, #090d26 100%);
}
/* radial-gradient 自带柔和渐隐，去掉 cost 高的 filter: blur(110px) */
.aurora-blob {
  position: absolute;
  border-radius: 50%;
  opacity: 0.55;
  will-change: transform;
}
.aurora-blob-1 {
  width: 920px; height: 920px;
  top: -320px; left: 4%;
  background: radial-gradient(circle, rgba(116, 100, 255, 0.5) 0%, rgba(116, 100, 255, 0.18) 38%, transparent 70%);
  animation: drift-1 26s ease-in-out infinite alternate;
}
.aurora-blob-2 {
  width: 840px; height: 840px;
  top: 2%; right: -200px;
  background: radial-gradient(circle, rgba(56, 189, 248, 0.36) 0%, rgba(56, 189, 248, 0.12) 38%, transparent 70%);
  animation: drift-2 32s ease-in-out infinite alternate;
}
.aurora-blob-3 {
  width: 960px; height: 960px;
  bottom: -380px; left: 24%;
  background: radial-gradient(circle, rgba(192, 107, 255, 0.32) 0%, rgba(192, 107, 255, 0.1) 38%, transparent 70%);
  animation: drift-3 30s ease-in-out infinite alternate;
}
.aurora-blob-4 {
  width: 640px; height: 640px;
  bottom: 6%; right: 8%;
  background: radial-gradient(circle, rgba(244, 114, 182, 0.2) 0%, rgba(244, 114, 182, 0.06) 38%, transparent 70%);
  animation: drift-1 36s ease-in-out infinite alternate-reverse;
}

/* 整层 GPU 合成，飘动时不重绘矢量内容 */
.aurora-ribbon {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  display: block;
  opacity: 0.72;
  will-change: transform;
  transform: translateZ(0);
  animation: ribbon-drift 28s ease-in-out infinite alternate;
}
/* 柔和暗角，无硬边 */
.aurora-vignette {
  position: absolute;
  inset: 0;
  background: radial-gradient(ellipse 120% 120% at 50% 45%, transparent 58%, rgba(4, 6, 18, 0.42) 100%);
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
/* 整层缓慢飘动，零滤镜重算 */
@keyframes ribbon-drift {
  0%   { transform: translate3d(-14px, 10px, 0) scale(1.01) rotate(-0.4deg); }
  50%  { transform: translate3d(18px, -16px, 0) scale(1.03) rotate(0.35deg); }
  100% { transform: translate3d(-8px, 20px, 0) scale(1.01) rotate(-0.25deg); }
}
@media (prefers-reduced-motion: reduce) {
  .aurora-blob, .aurora-ribbon { animation: none; }
}
</style>

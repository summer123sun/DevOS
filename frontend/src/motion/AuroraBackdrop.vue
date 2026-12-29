<template>
  <div class="aurora-backdrop" aria-hidden="true">
    <div class="aurora-base" />
    <div class="aurora-blob aurora-blob-1" />
    <div class="aurora-blob aurora-blob-2" />
    <div class="aurora-blob aurora-blob-3" />
    <div class="aurora-blob aurora-blob-4" />

    <!-- 高清明亮 3D 玻璃丝带：铺满全屏、路径贯穿视口外、滤镜区域放大，杜绝任何裁切边 -->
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
        <filter id="ribbonGlow" x="-60%" y="-60%" width="220%" height="220%">
          <feGaussianBlur stdDeviation="34" />
        </filter>
        <filter id="ribbonSoft" x="-60%" y="-60%" width="220%" height="220%">
          <feGaussianBlur stdDeviation="10" />
        </filter>
        <!-- 柔化外缘但不糊掉中心亮带：保留高清玻璃丝带质感 -->
        <filter id="ribbonEdge" x="-60%" y="-60%" width="220%" height="220%">
          <feGaussianBlur stdDeviation="13" />
        </filter>
      </defs>

      <g class="ribbon-float ribbon-a">
        <!-- 外层柔光晕（无边界） -->
        <path d="M-200 720 C 200 260, 520 820, 820 440 S 1360 120, 1800 480"
          fill="none" stroke="url(#ribbonBody)" stroke-width="180" stroke-linecap="round"
          opacity="0.42" filter="url(#ribbonGlow)" />
        <!-- 主玻璃带：外缘柔化 + 清晰明亮内核 -->
        <path d="M-200 720 C 200 260, 520 820, 820 440 S 1360 120, 1800 480"
          fill="none" stroke="url(#ribbonBody)" stroke-width="110" stroke-linecap="round" opacity="0.56" filter="url(#ribbonEdge)" />
        <path d="M-200 720 C 200 260, 520 820, 820 440 S 1360 120, 1800 480"
          fill="none" stroke="url(#ribbonCore)" stroke-width="46" stroke-linecap="round" opacity="0.62" filter="url(#ribbonSoft)" />
        <path d="M-200 706 C 200 246, 520 806, 820 426 S 1360 106, 1800 466"
          fill="none" stroke="url(#ribbonSheen)" stroke-width="2" stroke-linecap="round" opacity="0.38" filter="url(#ribbonSoft)" />
      </g>

      <g class="ribbon-float ribbon-b">
        <!-- 交错第二条玻璃带 -->
        <path d="M-160 260 C 260 660, 620 140, 980 560 S 1440 720, 1800 300"
          fill="none" stroke="url(#ribbonBody)" stroke-width="62" stroke-linecap="round"
          opacity="0.44" filter="url(#ribbonEdge)" />
        <path d="M-160 260 C 260 660, 620 140, 980 560 S 1440 720, 1800 300"
          fill="none" stroke="url(#ribbonBody)" stroke-width="38" stroke-linecap="round" opacity="0.5" filter="url(#ribbonSoft)" />
        <path d="M-160 246 C 260 646, 620 126, 980 546 S 1440 706, 1800 286"
          fill="none" stroke="url(#ribbonSheen)" stroke-width="1.8" stroke-linecap="round" opacity="0.34" filter="url(#ribbonSoft)" />
      </g>
    </svg>

    <div class="aurora-vignette" />
  </div>
</template>

<script setup lang="ts">
// 全站统一极光空间背景 + 高清玻璃丝带：固定定位、不拦截事件、仅 transform 动画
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
    radial-gradient(120% 90% at 15% 0%, #171540 0%, transparent 55%),
    radial-gradient(100% 80% at 100% 100%, #0e1a3e 0%, transparent 60%),
    linear-gradient(160deg, #080b1c 0%, #0c1030 48%, #090d26 100%);
}
.aurora-blob {
  position: absolute;
  border-radius: 50%;
  filter: blur(110px);
  opacity: 0.55;
  will-change: transform;
}
.aurora-blob-1 {
  width: 720px; height: 720px;
  top: -240px; left: 6%;
  background: radial-gradient(circle, rgba(116, 100, 255, 0.6), rgba(116, 100, 255, 0) 70%);
  animation: drift-1 26s ease-in-out infinite alternate;
}
.aurora-blob-2 {
  width: 640px; height: 640px;
  top: 4%; right: -160px;
  background: radial-gradient(circle, rgba(56, 189, 248, 0.42), rgba(56, 189, 248, 0) 70%);
  animation: drift-2 32s ease-in-out infinite alternate;
}
.aurora-blob-3 {
  width: 760px; height: 760px;
  bottom: -300px; left: 26%;
  background: radial-gradient(circle, rgba(192, 107, 255, 0.38), rgba(192, 107, 255, 0) 70%);
  animation: drift-3 30s ease-in-out infinite alternate;
}
.aurora-blob-4 {
  width: 480px; height: 480px;
  bottom: 8%; right: 10%;
  background: radial-gradient(circle, rgba(244, 114, 182, 0.24), rgba(244, 114, 182, 0) 70%);
  animation: drift-1 36s ease-in-out infinite alternate-reverse;
}

/* 铺满全屏的丝带，无任何矩形容器边界 */
.aurora-ribbon {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  display: block;
  opacity: 0.72;
}
.ribbon-float { transform-origin: 50% 50%; will-change: transform; }
.ribbon-a { animation: ribbon-drift-a 26s ease-in-out infinite alternate; }
.ribbon-b { animation: ribbon-drift-b 32s ease-in-out infinite alternate; }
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
/* 缓慢飘动：两条丝带不同周期与方向，形成柔和交错流动 */
@keyframes ribbon-drift-a {
  0%   { transform: translate3d(-18px, 12px, 0) scale(1) rotate(-0.6deg); }
  50%  { transform: translate3d(26px, -22px, 0) scale(1.035) rotate(0.5deg); }
  100% { transform: translate3d(-10px, 28px, 0) scale(1.015) rotate(-0.3deg); }
}
@keyframes ribbon-drift-b {
  0%   { transform: translate3d(20px, -16px, 0) scale(1.02) rotate(0.5deg); }
  50%  { transform: translate3d(-28px, 20px, 0) scale(1) rotate(-0.7deg); }
  100% { transform: translate3d(14px, -26px, 0) scale(1.04) rotate(0.4deg); }
}
@media (prefers-reduced-motion: reduce) {
  .aurora-blob, .ribbon-float { animation: none; }
}
</style>

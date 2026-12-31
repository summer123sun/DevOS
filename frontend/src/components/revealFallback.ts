import { onBeforeUnmount, onMounted } from 'vue'

/**
 * v-reveal 兜底点亮（只作用于 C 负责的四个页面，不改动公共 motion 指令）。
 *
 * 公共指令 v-reveal 依赖 IntersectionObserver 在元素进入视口时加 `is-revealed`，
 * 再由 CSS transition 完成淡入。实测在空闲被节流、不产生渲染帧的环境里：
 *   1）异步数据渲染后才挂载的元素收不到 IO 回调；
 *   2）即使加上了 `is-revealed`，transition 也会停在起始帧（opacity 仍为 0）。
 * 两种情况都会让卡片永久透明，页面看起来是空白。
 *
 * 兜底策略：给指令留出 GRACE_MS 的正常工作时间，超时仍未显示的元素才由这里
 * 直接置为终态（跳过过渡）。正常浏览器里 IO 在一帧内就完成点亮，兜底不会介入，
 * 错落入场节奏与 `--reveal-delay` 完全保持原样。
 */
const REVEAL_SELECTOR = '.motion-reveal'
/** 与公共指令 rootMargin: '0px 0px -24px 0px' 保持一致 */
const BOTTOM_INSET = 24
/** 与公共指令 threshold: 0.08 保持一致 */
const MIN_VISIBLE_RATIO = 0.08
/** 留给公共指令 + CSS 过渡的正常工作时间 */
const GRACE_MS = 700
/** 兜底扫描间隔 */
const POLL_MS = 400

export function useRevealFallback(): void {
  let poll = 0
  let observer: MutationObserver | null = null
  const pendingSince = new WeakMap<HTMLElement, number>()

  const sweep = (): void => {
    const now = Date.now()
    const viewportHeight = window.innerHeight || document.documentElement.clientHeight
    const limit = viewportHeight - BOTTOM_INSET

    document.querySelectorAll<HTMLElement>(REVEAL_SELECTOR).forEach((el) => {
      const rect = el.getBoundingClientRect()
      if (rect.height <= 0) return
      const visible = Math.min(rect.bottom, limit) - Math.max(rect.top, 0)
      const inView = visible > 0 && visible / rect.height >= MIN_VISIBLE_RATIO
      const shown = Number(getComputedStyle(el).opacity) > 0.99

      if (!inView || shown) {
        pendingSince.delete(el)
        return
      }
      const since = pendingSince.get(el)
      if (since === undefined) {
        pendingSince.set(el, now)
        return
      }
      if (now - since < GRACE_MS) return
      // 指令/过渡没能把元素显示出来：直接置终态，保证内容可见
      el.style.transition = 'none'
      el.classList.add('is-revealed')
      pendingSince.delete(el)
    })
  }

  onMounted(() => {
    // capture 让内部滚动容器（main / 面板）的滚动也能触发扫描
    window.addEventListener('scroll', sweep, { capture: true, passive: true })
    window.addEventListener('resize', sweep)
    observer = new MutationObserver(sweep)
    observer.observe(document.body, { childList: true, subtree: true })
    poll = window.setInterval(sweep, POLL_MS)
    sweep()
  })

  onBeforeUnmount(() => {
    window.removeEventListener('scroll', sweep, { capture: true })
    window.removeEventListener('resize', sweep)
    observer?.disconnect()
    observer = null
    if (poll) window.clearInterval(poll)
    poll = 0
  })
}
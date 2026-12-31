import type { Directive, DirectiveBinding } from 'vue'

/* -------------------------------------------------------------------------- */
/* ② 卡片追光：鼠标移动时，径向光晕跟随指针（--mx / --my）                       */
/* -------------------------------------------------------------------------- */
export const vSpotlight: Directive<HTMLElement> = {
  mounted(el) {
    el.classList.add('motion-spotlight')
    const onMove = (e: MouseEvent) => {
      const rect = el.getBoundingClientRect()
      el.style.setProperty('--mx', `${e.clientX - rect.left}px`)
      el.style.setProperty('--my', `${e.clientY - rect.top}px`)
    }
    const onEnter = () => el.classList.add('is-spotting')
    const onLeave = () => el.classList.remove('is-spotting')
    el.addEventListener('mousemove', onMove)
    el.addEventListener('mouseenter', onEnter)
    el.addEventListener('mouseleave', onLeave)
    ;(el as HTMLElement & { __spot?: () => void }).__spot = () => {
      el.removeEventListener('mousemove', onMove)
      el.removeEventListener('mouseenter', onEnter)
      el.removeEventListener('mouseleave', onLeave)
    }
  },
  unmounted(el) {
    ;(el as HTMLElement & { __spot?: () => void }).__spot?.()
  }
}

/* -------------------------------------------------------------------------- */
/* ③ 错落浮现：进入视口时按序依次入场（IntersectionObserver + stagger）          */
/* -------------------------------------------------------------------------- */
let revealSeq = 0
export const vReveal: Directive<HTMLElement, number | string | undefined> = {
  mounted(el: HTMLElement, binding: DirectiveBinding<number | string | undefined>) {
    const raw = typeof binding.value === 'number'
      ? binding.value
      : (revealSeq++ % 5) * 30
    // 限制最大延迟，避免数据返回后卡片仍长时间处于半透明状态
    el.style.setProperty('--reveal-delay', `${Math.min(Math.max(raw, 0), 180)}ms`)

    el.classList.add('motion-reveal')
    // 首屏可见元素下一帧即浮现，省去 IntersectionObserver 回调等待，仍保留轻错落入场
    const rect = el.getBoundingClientRect()
    if (!('IntersectionObserver' in window) || (rect.top < window.innerHeight && rect.bottom > 0)) {
      requestAnimationFrame(() => el.classList.add('is-revealed'))
      return
    }
    const io = new IntersectionObserver((entries) => {
      for (const entry of entries) {
        if (entry.isIntersecting) {
          el.classList.add('is-revealed')
          io.unobserve(el)
        }
      }
    }, { threshold: 0.08, rootMargin: '0px 0px -24px 0px' })
    io.observe(el)
    ;(el as HTMLElement & { __reveal?: () => void }).__reveal = () => io.disconnect()
  },
  unmounted(el) {
    ;(el as HTMLElement & { __reveal?: () => void }).__reveal?.()
  }
}

/* -------------------------------------------------------------------------- */
/* ⑤ 磁吸按钮：指针靠近时按钮带弹性追随，移出回弹                                */
/* -------------------------------------------------------------------------- */
export const vMagnetic: Directive<HTMLElement, number | undefined> = {
  mounted(el: HTMLElement, binding: DirectiveBinding<number | undefined>) {
    const strength = binding.value ?? 0.28
    el.classList.add('motion-magnetic')
    const onMove = (e: MouseEvent) => {
      const rect = el.getBoundingClientRect()
      const dx = (e.clientX - (rect.left + rect.width / 2)) * strength
      const dy = (e.clientY - (rect.top + rect.height / 2)) * strength
      el.style.setProperty('--mag-x', `${dx.toFixed(1)}px`)
      el.style.setProperty('--mag-y', `${dy.toFixed(1)}px`)
      el.classList.add('is-magnetized')
    }
    const onLeave = () => {
      el.style.setProperty('--mag-x', '0px')
      el.style.setProperty('--mag-y', '0px')
      el.classList.remove('is-magnetized')
    }
    el.addEventListener('mousemove', onMove)
    el.addEventListener('mouseleave', onLeave)
    ;(el as HTMLElement & { __mag?: () => void }).__mag = () => {
      el.removeEventListener('mousemove', onMove)
      el.removeEventListener('mouseleave', onLeave)
    }
  },
  unmounted(el) {
    ;(el as HTMLElement & { __mag?: () => void }).__mag?.()
  }
}

export function installMotionDirectives(app: { directive: (name: string, def: Directive) => void }): void {
  app.directive('spotlight', vSpotlight)
  app.directive('reveal', vReveal)
  app.directive('magnetic', vMagnetic)
}

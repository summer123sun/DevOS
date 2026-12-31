import { ref } from 'vue'
import { defineStore } from 'pinia'
import { GUIDE_SECTIONS } from '@/guide/guideContent'

/** 已看引导的本地标记（不入库，仅浏览器 localStorage） */
const GUIDE_DONE_KEY = 'devos.guide.done'

interface GuideDoneState {
  /** 是否已经打开过引导抽屉 */
  opened: boolean
  /** 已读章节 id */
  sections: string[]
}

function readDoneState(): GuideDoneState {
  try {
    const raw = localStorage.getItem(GUIDE_DONE_KEY)
    if (!raw) return { opened: false, sections: [] }
    const parsed = JSON.parse(raw) as Partial<GuideDoneState>
    return {
      opened: parsed.opened === true,
      sections: Array.isArray(parsed.sections) ? parsed.sections.filter((id) => typeof id === 'string') : []
    }
  } catch {
    // 隐私模式或被篡改的存储内容一律按「未看过」处理
    return { opened: false, sections: [] }
  }
}

export const useGuideStore = defineStore('guide', () => {
  const initial = readDoneState()

  /** 抽屉是否可见 */
  const visible = ref(false)
  /** 当前章节 id */
  const activeId = ref<string>(GUIDE_SECTIONS[0].id)
  /** 是否已打开过引导 */
  const opened = ref(initial.opened)
  /** 已读章节 */
  const readSections = ref<string[]>(initial.sections)

  function persist(): void {
    try {
      localStorage.setItem(
        GUIDE_DONE_KEY,
        JSON.stringify({ opened: opened.value, sections: readSections.value })
      )
    } catch {
      // 写入失败（隐私模式）不影响本次会话内的引导体验
    }
  }

  /** 打开抽屉；传入章节 id 时直接定位到该章节 */
  function open(sectionId?: string): void {
    if (sectionId) activeId.value = sectionId
    visible.value = true
    if (!opened.value) {
      opened.value = true
      persist()
    }
    markRead(activeId.value)
  }

  function close(): void {
    visible.value = false
  }

  /** 标记章节已读 */
  function markRead(sectionId: string): void {
    if (!readSections.value.includes(sectionId)) {
      readSections.value = [...readSections.value, sectionId]
      persist()
    }
  }

  /** 章节是否已读 */
  function isRead(sectionId: string): boolean {
    return readSections.value.includes(sectionId)
  }

  /** 重置引导状态：用于设置页「重新显示引导」 */
  function reset(): void {
    opened.value = false
    readSections.value = []
    persist()
  }

  return { visible, activeId, opened, readSections, open, close, markRead, isRead, reset }
})
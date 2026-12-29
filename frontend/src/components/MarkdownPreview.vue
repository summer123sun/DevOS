<template>
  <div class="markdown-preview">
    <div v-if="sourceText.trim()" class="md-body" v-html="html" />
    <div v-else class="md-empty">{{ emptyText }}</div>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'

/**
 * 轻量 Markdown 预览组件（props: source: string）。
 *
 * 安全策略：先对原文整体做 HTML 转义，再按白名单语法生成标签，
 * 因此原文中的 <script>、onclick=、javascript: 等都会被转义成纯文本，
 * 不会执行；任何情况下都不对原始文本直接 v-html。
 * 不支持原始 HTML 透传，也不引入第三方 Markdown 依赖。
 * 支持的语法：标题、代码块（含语言）、行内代码、加粗、斜体、链接（仅 http/https）、
 * 无序/有序列表、引用、分割线、空行分段。
 */
const props = withDefaults(
  defineProps<{
    /** 原始 Markdown 文本 */
    source: string
    /** 空文本时的占位文案 */
    emptyText?: string
  }>(),
  {
    source: '',
    emptyText: '暂无内容'
  }
)

const sourceText = computed(() => props.source ?? '')

/** HTML 实体转义，阻断任何原始标签注入 */
function escapeHtml(text: string): string {
  return text
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;')
}

/** 行内语法：行内代码 → 链接 → 加粗 → 斜体（输入已转义） */
function renderInline(raw: string): string {
  let text = raw
  const codes: string[] = []
  text = text.replace(/`([^`]+)`/g, (_match, code: string) => {
    codes.push(`<code class="md-inline-code">${code}</code>`)
    return `\u0000CODE${codes.length - 1}\u0000`
  })

  text = text.replace(/\[([^\]]+)\]\(([^)\s]+)\)/g, (match, label: string, url: string) => {
    if (!/^https?:\/\//i.test(url)) return match
    return `<a class="md-link" href="${url}" target="_blank" rel="noopener noreferrer">${label}</a>`
  })

  text = text.replace(/\*\*([^*]+)\*\*/g, '<strong>$1</strong>')
  text = text.replace(/(^|[^*])\*([^*\n]+)\*/g, '$1<em>$2</em>')
  text = text.replace(/\u0000CODE(\d+)\u0000/g, (_match, index: string) => codes[Number(index)] ?? '')
  return text
}

const html = computed(() => {
  const lines = sourceText.value.replace(/\r\n/g, '\n').split('\n')
  const out: string[] = []
  let listType: 'ul' | 'ol' | null = null
  let paragraph: string[] = []

  const closeList = (): void => {
    if (listType) {
      out.push(`</${listType}>`)
      listType = null
    }
  }

  const flushParagraph = (): void => {
    if (paragraph.length > 0) {
      out.push(`<p>${renderInline(escapeHtml(paragraph.join(' ')))}</p>`)
      paragraph = []
    }
  }

  for (let index = 0; index < lines.length; index += 1) {
    const rawLine = lines[index]
    const line = rawLine.trimEnd()

    // 代码块：```lang ... ```
    const fence = line.match(/^\s*```\s*([\w+-]*)\s*$/)
    if (fence) {
      flushParagraph()
      closeList()
      const language = fence[1] || 'text'
      const codeLines: string[] = []
      index += 1
      while (index < lines.length && !/^\s*```\s*$/.test(lines[index])) {
        codeLines.push(lines[index])
        index += 1
      }
      out.push(
        `<pre class="md-code"><code data-lang="${language}">${escapeHtml(codeLines.join('\n'))}</code></pre>`
      )
      continue
    }

    if (!line.trim()) {
      flushParagraph()
      closeList()
      continue
    }

    const heading = line.match(/^(#{1,6})\s+(.*)$/)
    if (heading) {
      flushParagraph()
      closeList()
      const level = heading[1].length
      out.push(`<h${level} class="md-heading">${renderInline(escapeHtml(heading[2]))}</h${level}>`)
      continue
    }

    if (/^\s*(-{3,}|\*{3,}|_{3,})\s*$/.test(line)) {
      flushParagraph()
      closeList()
      out.push('<hr class="md-hr" />')
      continue
    }

    if (/^\s*>\s?/.test(line)) {
      flushParagraph()
      closeList()
      out.push(`<blockquote class="md-quote">${renderInline(escapeHtml(line.replace(/^\s*>\s?/, '')))}</blockquote>`)
      continue
    }

    const unordered = line.match(/^\s*[-*+]\s+(.*)$/)
    const ordered = line.match(/^\s*\d+[.)]\s+(.*)$/)
    if (unordered || ordered) {
      flushParagraph()
      const target: 'ul' | 'ol' = unordered ? 'ul' : 'ol'
      if (listType !== target) {
        closeList()
        out.push(`<${target}>`)
        listType = target
      }
      out.push(`<li>${renderInline(escapeHtml((unordered ?? ordered)?.[1] ?? ''))}</li>`)
      continue
    }

    closeList()
    paragraph.push(line.trim())
  }

  flushParagraph()
  closeList()
  return out.join('\n')
})
</script>

<style scoped>
.markdown-preview {
  font-size: 14px;
  line-height: 1.75;
  color: var(--devos-color-text);
  word-break: break-word;
}

.md-body :deep(p) {
  margin: 0 0 10px;
}

.md-body :deep(.md-heading) {
  margin: 16px 0 8px;
  font-weight: 600;
  line-height: 1.4;
  color: var(--devos-color-text);
}

.md-body :deep(h1.md-heading) {
  font-size: 20px;
}

.md-body :deep(h2.md-heading) {
  font-size: 17px;
}

.md-body :deep(h3.md-heading) {
  font-size: 15px;
}

.md-body :deep(h4.md-heading),
.md-body :deep(h5.md-heading),
.md-body :deep(h6.md-heading) {
  font-size: 14px;
}

.md-body :deep(ul),
.md-body :deep(ol) {
  margin: 0 0 10px;
  padding-left: 22px;
}

.md-body :deep(li) {
  margin: 2px 0;
  list-style: inherit;
}

.md-body :deep(ul li) {
  list-style: disc;
}

.md-body :deep(ol li) {
  list-style: decimal;
}

/* 代码块走实体高对比面：深色玻璃背景下长代码仍可读 */
.md-body :deep(.md-code) {
  margin: 0 0 12px;
  padding: 12px 14px;
  overflow-x: auto;
  font-family: var(--devos-font-mono);
  font-size: 12.5px;
  line-height: 1.6;
  color: var(--devos-color-text);
  background: var(--devos-color-surface-solid);
  border: 1px solid var(--devos-glass-border);
  border-radius: var(--devos-radius-btn);
  box-shadow: inset 0 1px 0 rgba(255, 255, 255, 0.04);
}

.md-body :deep(.md-inline-code) {
  padding: 1px 5px;
  font-family: var(--devos-font-mono);
  font-size: 12.5px;
  color: var(--devos-color-primary-hover);
  background: rgba(var(--mod-accent-rgb), 0.16);
  border-radius: var(--devos-radius-sm);
}

.md-body :deep(.md-quote) {
  margin: 0 0 10px;
  padding: 6px 12px;
  color: var(--devos-color-text-secondary);
  border-left: 3px solid rgba(var(--mod-accent-rgb), 0.55);
  background: rgba(var(--mod-accent-rgb), 0.08);
}

.md-body :deep(.md-hr) {
  margin: 16px 0;
  border: none;
  border-top: 1px solid var(--devos-color-border);
}

.md-body :deep(.md-link) {
  color: var(--devos-color-primary);
  text-decoration: underline;
}

.md-body :deep(strong) {
  font-weight: 600;
}

.md-empty {
  padding: 8px 0;
  font-size: 13px;
  color: var(--devos-color-text-muted);
}
</style>

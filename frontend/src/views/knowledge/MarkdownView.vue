<template>
  <!-- html 由「先整体转义、再受限渲染」生成，禁止对原始文本直接 v-html -->
  <div class="markdown-view" v-html="html"></div>
</template>

<!--
  D2：队友 B 在 views/knowledge/ 内自研的轻量 Markdown 渲染组件。
  安全口径：先对整段原文做 HTML 转义，再在转义后的文本上做受限渲染
  （标题/粗体/斜体/行内代码/代码块/列表/引用/仅 http(s) 链接/段落换行），
  不引入任何依赖，不修改 package.json 与公共文件。
-->
<script setup lang="ts">
import { computed } from 'vue'

const props = defineProps<{ source: string }>()

/** 内部占位符：转义后的用户文本中不可能出现 \u0000 */
const MARK = '\u0000'

function escapeHtml(text: string): string {
  return text
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;')
}

/** 行内规则，输入必须是已转义文本；只允许生成固定标签 */
function inline(text: string): string {
  const codes: string[] = []
  let out = text.replace(/`([^`]+)`/g, (_match, code: string) => {
    codes.push(`<code class="md-inline-code">${code}</code>`)
    return `${MARK}C${codes.length - 1}${MARK}`
  })
  // 仅 http/https 链接；转义后的引号/尖括号实体一律拒绝
  out = out.replace(/\[([^\]]+)\]\((https?:\/\/[^)\s]+)\)/g, (match, label: string, url: string) => {
    if (/&(amp|lt|gt|quot|#39);/.test(url) || url.includes(MARK)) return match
    return `<a href="${url}" target="_blank" rel="noopener noreferrer">${label}</a>`
  })
  out = out.replace(/\*\*([^*\n]+)\*\*/g, '<strong>$1</strong>')
  out = out.replace(/\*([^*\n]+)\*/g, '<em>$1</em>')
  return out.replace(new RegExp(`${MARK}C(\\d+)${MARK}`, 'g'), (_m, i: string) => codes[Number(i)] ?? '')
}

function renderMarkdown(source: string): string {
  const lines = escapeHtml(source ?? '').replace(/\r\n?/g, '\n').split('\n')
  const blocks: string[] = []
  const codeBlocks: string[] = []
  let paragraph: string[] = []
  let listItems: string[] = []
  let listType: 'ul' | 'ol' | null = null
  let quoteLines: string[] = []

  const flushParagraph = () => {
    if (paragraph.length) {
      blocks.push(`<p>${paragraph.map(inline).join('<br />')}</p>`)
      paragraph = []
    }
  }
  const flushList = () => {
    if (listItems.length && listType) {
      blocks.push(`<${listType}>${listItems.map((item) => `<li>${inline(item)}</li>`).join('')}</${listType}>`)
    }
    listItems = []
    listType = null
  }
  const flushQuote = () => {
    if (quoteLines.length) {
      blocks.push(`<blockquote>${quoteLines.map(inline).join('<br />')}</blockquote>`)
      quoteLines = []
    }
  }
  const flushAll = () => {
    flushParagraph()
    flushList()
    flushQuote()
  }

  for (let i = 0; i < lines.length; i++) {
    const line = lines[i]

    // 代码块（反引号不受 HTML 转义影响）
    if (/^```/.test(line)) {
      flushAll()
      const body: string[] = []
      i++
      while (i < lines.length && !/^```/.test(lines[i])) {
        body.push(lines[i])
        i++
      }
      codeBlocks.push(`<pre class="md-code-block"><code>${body.join('\n')}</code></pre>`)
      blocks.push(`${MARK}B${codeBlocks.length - 1}${MARK}`)
      continue
    }

    if (line.trim() === '') {
      flushAll()
      continue
    }

    // 标题 # ~ ######
    const heading = /^(#{1,6})\s+(.*)$/.exec(line)
    if (heading) {
      flushAll()
      const level = heading[1].length
      blocks.push(`<h${level}>${inline(heading[2])}</h${level}>`)
      continue
    }

    // 引用（'>' 已被转义为 &gt;）
    const quote = /^&gt;\s?(.*)$/.exec(line)
    if (quote) {
      flushParagraph()
      flushList()
      quoteLines.push(quote[1])
      continue
    }
    flushQuote()

    // 有序 / 无序列表
    const ul = /^\s*[-*]\s+(.*)$/.exec(line)
    const ol = /^\s*\d+[.)]\s+(.*)$/.exec(line)
    if (ul || ol) {
      flushParagraph()
      const type = ul ? 'ul' : 'ol'
      if (listType && listType !== type) flushList()
      listType = type
      listItems.push((ul ?? ol)![1])
      continue
    }
    flushList()

    paragraph.push(line)
  }
  flushAll()

  return blocks
    .join('')
    .replace(new RegExp(`${MARK}B(\\d+)${MARK}`, 'g'), (_m, i: string) => codeBlocks[Number(i)] ?? '')
}

const html = computed(() => renderMarkdown(props.source))
</script>

<style scoped>
.markdown-view {
  color: var(--devos-color-text);
  font-size: 13.5px;
  line-height: 1.85;
  word-break: break-word;
}
.markdown-view :deep(h1),
.markdown-view :deep(h2),
.markdown-view :deep(h3),
.markdown-view :deep(h4),
.markdown-view :deep(h5),
.markdown-view :deep(h6) {
  margin: 18px 0 10px;
  font-weight: 600;
  line-height: 1.4;
  color: var(--devos-color-text);
}
.markdown-view :deep(h1) { font-size: 20px; }
.markdown-view :deep(h2) { font-size: 17px; }
.markdown-view :deep(h3) { font-size: 15px; }
.markdown-view :deep(p) { margin: 0 0 12px; }
.markdown-view :deep(ul),
.markdown-view :deep(ol) { margin: 0 0 12px; padding-left: 22px; }
.markdown-view :deep(li) { margin: 4px 0; }
.markdown-view :deep(blockquote) {
  margin: 0 0 12px;
  padding: 8px 12px;
  border-left: 3px solid var(--devos-color-primary);
  background: var(--devos-color-primary-soft);
  color: var(--devos-color-text-secondary);
}
.markdown-view :deep(.md-code-block) {
  margin: 0 0 12px;
  padding: 12px 14px;
  border-radius: var(--devos-radius-card);
  background: #1f2937;
  color: #e6edf7;
  font-family: 'Consolas', 'Menlo', 'Courier New', monospace;
  font-size: 12.5px;
  line-height: 1.7;
  overflow-x: auto;
}
.markdown-view :deep(.md-inline-code) {
  padding: 1px 5px;
  border-radius: var(--devos-radius-sm);
  background: var(--devos-color-primary-light);
  color: var(--devos-color-primary-active);
  font-family: 'Consolas', 'Menlo', 'Courier New', monospace;
  font-size: 12.5px;
}
.markdown-view :deep(a) {
  color: var(--devos-color-primary);
  text-decoration: underline;
}
.markdown-view :deep(strong) { font-weight: 600; }
</style>

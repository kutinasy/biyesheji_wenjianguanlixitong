<template>
  <div class="pdf-wrap">
    <div class="pdf-toolbar">
      <a :href="viewerSrc" target="_blank" rel="noopener">新窗口打开</a>
      <span class="pdf-tip">支持滚轮翻页；可使用 Ctrl + 滚轮缩放</span>
    </div>
    <iframe :src="viewerSrc" class="pdf-frame" title="PDF 预览"></iframe>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'

const props = defineProps<{ src: string }>()

const viewerSrc = computed(() => {
  if (!props.src) return ''
  if (props.src.includes('#')) return props.src
  return `${props.src}#view=FitH&toolbar=1`
})
</script>

<style scoped>
.pdf-wrap {
  width: 100%;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.pdf-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 12px;
  color: #64748b;
}

.pdf-frame {
  width: 100%;
  height: 75vh;
  min-height: 420px;
  border: 1px solid #d9e1ec;
  border-radius: 8px;
  background: #fff;
}

.pdf-tip {
  margin-left: 12px;
}
</style>

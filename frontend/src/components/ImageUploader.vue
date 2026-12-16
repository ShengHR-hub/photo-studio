<script setup>
import { ref } from 'vue'
import { ElMessage } from 'element-plus'
import { adminApi } from '@/api'

const props = defineProps({
  modelValue: { type: String, default: '' },
  folder: { type: String, default: 'packages' },
  ratio: { type: String, default: '4x3' },
  tip: { type: String, default: '支持 jpg / png / webp，单张不超过 5 MB' }
})

const emit = defineEmits(['update:modelValue'])

const inputRef = ref(null)
const loading = ref(false)

function pick() {
  inputRef.value && inputRef.value.click()
}

async function onChange(e) {
  const file = e.target.files && e.target.files[0]
  e.target.value = ''
  if (!file) return
  loading.value = true
  try {
    const res = await adminApi.upload(file, props.folder)
    emit('update:modelValue', res.data.url)
    ElMessage.success('上传成功')
  } catch {
    /* 错误提示由拦截器统一处理 */
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="uploader">
    <div v-if="modelValue" class="photo-box uploader-preview" :class="'ratio-' + ratio">
      <img :src="modelValue" alt="预览" />
    </div>
    <div class="uploader-actions">
      <el-button size="small" :loading="loading" @click="pick">
        <el-icon><Upload /></el-icon>
        <span>{{ modelValue ? '更换图片' : '上传图片' }}</span>
      </el-button>
      <el-button v-if="modelValue" size="small" text @click="emit('update:modelValue', '')">清除</el-button>
      <span class="uploader-tip">{{ tip }}</span>
    </div>
    <input ref="inputRef" type="file" accept="image/jpeg,image/png,image/webp" hidden @change="onChange" />
  </div>
</template>

<style scoped>
.uploader {
  display: flex;
  align-items: flex-start;
  gap: var(--gap-md);
  width: 100%;
}

.uploader-preview {
  width: 132px;
  flex-shrink: 0;
  border: 1px solid var(--card-border);
}

.uploader-actions {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
}

.uploader-tip {
  font-size: 12px;
  color: var(--ink-400);
}
</style>

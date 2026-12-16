<script setup>
import { statusTagType } from '@/utils/format'

defineProps({
  status: { type: [Number, String], default: null },
  label: { type: String, default: '' }
})
</script>

<template>
  <el-tag :type="statusTagType(status)" effect="light" size="small" disable-transitions>
    {{ label || '-' }}
  </el-tag>
</template>

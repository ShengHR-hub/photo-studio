<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { clientApi } from '@/api'
import StatusTag from '@/components/StatusTag.vue'
import { dateText, periodLabel } from '@/utils/format'

const route = useRoute()
const router = useRouter()

const loading = ref(true)
const submitting = ref(false)
const order = ref(null)
const formRef = ref(null)

const form = reactive({ shootScore: 5, serviceScore: 5, content: '' })

const rules = {
  shootScore: [{ required: true, message: '请为拍摄效果评分', trigger: 'change' }],
  serviceScore: [{ required: true, message: '请为服务态度评分', trigger: 'change' }],
  content: [
    { required: true, message: '请填写评价内容', trigger: 'blur' },
    { min: 10, max: 500, message: '评价内容需为 10-500 字', trigger: 'blur' }
  ]
}

const contentLen = computed(() => form.content.trim().length)

async function load() {
  loading.value = true
  try {
    const res = await clientApi.orderDetail(route.params.id)
    order.value = res.data && res.data.order
    if (order.value && order.value.hasReview) {
      ElMessage.info('该订单已评价')
      router.replace(`/app/orders/${order.value.id}`)
    }
  } catch {
    order.value = null
  } finally {
    loading.value = false
  }
}

async function submit() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  submitting.value = true
  try {
    await clientApi.submitReview(order.value.id, {
      shootScore: form.shootScore,
      serviceScore: form.serviceScore,
      content: form.content.trim()
    })
    ElMessage.success('评价已提交，感谢你的反馈')
    router.replace(`/app/orders/${order.value.id}`)
  } catch {
    /* 提示由拦截器处理 */
  } finally {
    submitting.value = false
  }
}

onMounted(load)
watch(
  () => route.params.id,
  () => {
    form.shootScore = 5
    form.serviceScore = 5
    form.content = ''
    load()
  }
)
</script>

<template>
  <div class="page" v-loading="loading">
    <div class="crumb">
      <router-link to="/app/orders">我的订单</router-link>
      <span>/</span>
      <router-link v-if="order" :to="`/app/orders/${order.id}`">{{ order.orderNo }}</router-link>
      <span>/</span>
      <span class="text-strong">评价</span>
    </div>

    <div v-if="order" class="review-wrap">
      <section class="panel order-brief">
        <div class="brief-top">
          <StatusTag :status="order.status" :label="order.statusLabel" />
          <span class="no-value">{{ order.orderNo }}</span>
        </div>
        <div class="brief-pkg">{{ order.pkgName }}</div>
        <div class="text-muted">
          {{ dateText(order.shootDate) }} {{ periodLabel(order.period) }} · 摄影师
          {{ order.photographerName || '待安排' }}
        </div>
      </section>

      <section class="panel form-card">
        <h1 class="form-title">评价本次拍摄</h1>
        <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
          <el-form-item label="拍摄效果" prop="shootScore">
            <el-rate v-model="form.shootScore" show-text :texts="['很差', '较差', '一般', '满意', '非常满意']" />
          </el-form-item>
          <el-form-item label="服务态度" prop="serviceScore">
            <el-rate v-model="form.serviceScore" show-text :texts="['很差', '较差', '一般', '满意', '非常满意']" />
          </el-form-item>
          <el-form-item label="评价内容" prop="content">
            <el-input
              v-model="form.content"
              type="textarea"
              :rows="6"
              maxlength="500"
              show-word-limit
              placeholder="说说你的拍摄体验，10-500 字"
            />
          </el-form-item>
          <div class="form-foot">
            <span class="text-muted">已输入 {{ contentLen }} 字，至少 10 字</span>
            <div class="row">
              <el-button @click="router.back()">返回</el-button>
              <el-button type="primary" class="accent-btn" :loading="submitting" @click="submit">
                提交评价
              </el-button>
            </div>
          </div>
        </el-form>
      </section>
    </div>

    <div v-else-if="!loading" class="panel empty-box">订单不存在或无权评价</div>
  </div>
</template>

<style scoped>
.crumb {
  display: flex;
  gap: 8px;
  font-size: 13px;
  color: var(--ink-500);
  margin-bottom: var(--gap-md);
}

.review-wrap {
  max-width: 720px;
  display: flex;
  flex-direction: column;
  gap: var(--gap-lg);
}

.order-brief {
  padding: 18px 22px;
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.brief-top {
  display: flex;
  align-items: center;
  gap: 10px;
}

.no-value {
  font-family: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace;
  font-size: 13px;
  color: var(--ink-600);
}

.brief-pkg {
  font-size: 16px;
  font-weight: 600;
  color: var(--ink-900);
}

.form-card {
  padding: 28px 26px;
}

.form-title {
  margin: 0 0 18px;
  font-size: 18px;
  font-weight: 600;
  color: var(--ink-900);
}

.form-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
  font-size: 12.5px;
}

.accent-btn {
  background: var(--accent);
  border-color: var(--accent);
}

.accent-btn:hover,
.accent-btn:focus {
  background: var(--accent-hover);
  border-color: var(--accent-hover);
}
</style>

<script setup>
import { computed } from 'vue'
import { useRoute } from 'vue-router'

const route = useRoute()
const orderNo = computed(() => route.params.orderNo)
</script>

<template>
  <div class="page result-page">
    <div class="panel result-card">
      <div class="result-icon">
        <el-icon><CircleCheckFilled /></el-icon>
      </div>
      <h1 class="result-title">预约已提交</h1>
      <p class="result-desc">门店审核后会通过站内消息通知你，请留意「我的消息」。</p>

      <div class="result-no">
        <span class="text-muted">订单号</span>
        <span class="no-value">{{ orderNo }}</span>
      </div>

      <div class="result-steps">
        <div class="rs-item active">
          <span class="rs-dot" />
          <span>提交预约</span>
        </div>
        <div class="rs-line" />
        <div class="rs-item">
          <span class="rs-dot" />
          <span>门店审核</span>
        </div>
        <div class="rs-line" />
        <div class="rs-item">
          <span class="rs-dot" />
          <span>到店拍摄</span>
        </div>
        <div class="rs-line" />
        <div class="rs-item">
          <span class="rs-dot" />
          <span>选片交付</span>
        </div>
      </div>

      <div class="result-actions">
        <router-link to="/app/orders">
          <el-button type="primary" class="accent-btn" size="large">查看我的订单</el-button>
        </router-link>
        <router-link to="/app/home">
          <el-button size="large">返回首页</el-button>
        </router-link>
      </div>
    </div>
  </div>
</template>

<style scoped>
.result-page {
  display: flex;
  justify-content: center;
  padding-top: 60px;
}

.result-card {
  width: 100%;
  max-width: 560px;
  padding: 44px 36px;
  text-align: center;
}

.result-icon {
  font-size: 52px;
  color: var(--ok);
  line-height: 1;
}

.result-title {
  margin: 14px 0 6px;
  font-size: 22px;
  font-weight: 600;
  color: var(--ink-900);
}

.result-desc {
  margin: 0 0 22px;
  font-size: 13.5px;
  color: var(--ink-500);
}

.result-no {
  display: inline-flex;
  align-items: baseline;
  gap: 10px;
  padding: 10px 18px;
  border-radius: var(--radius-md);
  background: var(--ink-050);
  font-size: 13px;
}

.no-value {
  font-family: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace;
  font-size: 15px;
  color: var(--ink-900);
  letter-spacing: 0.02em;
}

.result-steps {
  margin: 28px 0 30px;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
}

.rs-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;
  font-size: 12px;
  color: var(--ink-400);
}

.rs-dot {
  width: 10px;
  height: 10px;
  border-radius: 50%;
  background: var(--ink-200);
}

.rs-item.active {
  color: var(--ink-900);
}

.rs-item.active .rs-dot {
  background: var(--accent);
}

.rs-line {
  width: 34px;
  height: 1px;
  background: var(--ink-200);
  margin-bottom: 18px;
}

.result-actions {
  display: flex;
  justify-content: center;
  gap: 12px;
  flex-wrap: wrap;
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

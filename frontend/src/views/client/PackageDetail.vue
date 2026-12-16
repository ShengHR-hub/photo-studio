<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { publicApi } from '@/api'
import { timeText, yuan } from '@/utils/format'

const route = useRoute()

const loading = ref(true)
const detail = ref(null)
const activeImage = ref('')
const activeTab = ref('content')

const pkg = computed(() => (detail.value && detail.value.pkg) || {})
const samples = computed(() => (detail.value && detail.value.samples) || [])
const reviews = computed(() => (detail.value && detail.value.reviews) || [])

async function load() {
  loading.value = true
  try {
    const res = await publicApi.packageDetail(route.params.id)
    detail.value = res.data
    const first = res.data && res.data.pkg && res.data.pkg.cover
    activeImage.value = first || (res.data && res.data.samples && res.data.samples[0] && res.data.samples[0].url) || ''
  } catch {
    detail.value = null
  } finally {
    loading.value = false
  }
}

watch(() => route.params.id, load)
onMounted(load)
</script>

<template>
  <div class="page" v-loading="loading">
    <template v-if="detail">
      <div class="crumb">
        <router-link to="/app/packages">套餐</router-link>
        <span>/</span>
        <span>{{ pkg.categoryName }}</span>
        <span>/</span>
        <span class="text-strong">{{ pkg.name }}</span>
      </div>

      <div class="detail-top">
        <div class="panel gallery">
          <div class="photo-box ratio-4x3 main-img">
            <img v-if="activeImage" :src="activeImage" :alt="pkg.name" />
            <div v-else class="img-empty">暂无图片</div>
          </div>
          <div v-if="samples.length" class="thumbs">
            <button
              v-for="s in samples"
              :key="s.id"
              class="thumb"
              :class="{ active: activeImage === s.url }"
              @click="activeImage = s.url"
            >
              <img :src="s.url" :alt="s.title || ''" loading="lazy" />
            </button>
          </div>
        </div>

        <div class="panel info">
          <div class="info-cat">{{ pkg.categoryName }}</div>
          <h1 class="info-name">{{ pkg.name }}</h1>
          <div class="info-price">
            <span class="price big">{{ yuan(pkg.price) }}</span>
            <span class="text-muted">定金 {{ yuan(pkg.deposit) }}</span>
          </div>

          <ul class="spec-list">
            <li><span>拍摄时长</span><b>{{ pkg.durationDesc || '-' }}</b></li>
            <li><span>服装造型</span><b>{{ pkg.outfitCount || 0 }} 套</b></li>
            <li><span>精修张数</span><b>{{ pkg.retouchCount || 0 }} 张</b></li>
            <li><span>底片</span><b>{{ pkg.negativeCount || 0 }} 张</b></li>
            <li><span>最多人数</span><b>{{ pkg.maxPeople || 1 }} 人</b></li>
            <li>
              <span>客户评价</span>
              <b>
                {{ detail.reviewCount ? `${Number(detail.avgScore || 0).toFixed(1)} 分 / ${detail.reviewCount} 条` : '暂无' }}
              </b>
            </li>
          </ul>

          <router-link :to="`/app/booking?packageId=${pkg.id}`">
            <el-button type="primary" class="accent-btn book-btn" size="large">立即预约</el-button>
          </router-link>
          <p class="book-tip text-muted">提交后需门店审核确认，审核结果会通过站内消息通知。</p>
        </div>
      </div>

      <div class="panel tabs-panel">
        <el-tabs v-model="activeTab">
          <el-tab-pane label="套餐内容" name="content">
            <div class="rich-text">{{ detail.content || '暂无介绍' }}</div>
          </el-tab-pane>
          <el-tab-pane label="预约须知" name="notice">
            <div class="rich-text">{{ detail.notice || '暂无须知' }}</div>
          </el-tab-pane>
          <el-tab-pane :label="`客户评价（${detail.reviewCount || 0}）`" name="reviews">
            <div v-if="!reviews.length" class="empty-box">还没有客户评价</div>
            <div v-else class="review-list">
              <div v-for="r in reviews" :key="r.id" class="review-item">
                <div class="review-head">
                  <span class="review-user">{{ r.customerName || '匿名客户' }}</span>
                  <el-rate :model-value="r.avgScore" disabled size="small" allow-half />
                  <span class="text-muted">{{ timeText(r.createTime) }}</span>
                </div>
                <div class="review-content">{{ r.content }}</div>
                <div v-if="r.reply" class="review-reply">
                  <span class="text-strong">门店回复：</span>{{ r.reply }}
                </div>
              </div>
            </div>
          </el-tab-pane>
        </el-tabs>
      </div>
    </template>

    <div v-else-if="!loading" class="panel empty-box">套餐不存在或已下架</div>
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

.detail-top {
  display: grid;
  grid-template-columns: 1.25fr 1fr;
  gap: var(--gap-lg);
  align-items: start;
}

.gallery {
  padding: var(--gap-md);
}

.main-img {
  border-radius: var(--radius-md);
}

.img-empty {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  color: var(--ink-400);
  font-size: 13px;
}

.thumbs {
  margin-top: 12px;
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(84px, 1fr));
  gap: 10px;
}

.thumb {
  padding: 0;
  border: 2px solid transparent;
  border-radius: var(--radius-sm);
  overflow: hidden;
  cursor: pointer;
  background: none;
  aspect-ratio: 4 / 3;
}

.thumb img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}

.thumb.active {
  border-color: var(--accent);
}

.info {
  padding: 28px 26px;
}

.info-cat {
  font-size: 12px;
  letter-spacing: 0.12em;
  color: var(--ink-400);
}

.info-name {
  margin: 6px 0 14px;
  font-size: 24px;
  font-weight: 600;
  color: var(--ink-900);
}

.info-price {
  display: flex;
  align-items: baseline;
  gap: 14px;
  padding-bottom: 16px;
  border-bottom: 1px solid var(--ink-100);
}

.price.big {
  font-size: 28px;
}

.spec-list {
  list-style: none;
  margin: 16px 0 22px;
  padding: 0;
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px 18px;
}

.spec-list li {
  display: flex;
  flex-direction: column;
  gap: 2px;
  font-size: 13px;
}

.spec-list li span {
  color: var(--ink-400);
  font-size: 12px;
}

.spec-list li b {
  font-weight: 600;
  color: var(--ink-800);
}

.book-btn {
  width: 100%;
  height: 44px;
  font-size: 15px;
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

.book-tip {
  margin: 10px 0 0;
  font-size: 12px;
}

.tabs-panel {
  margin-top: var(--gap-lg);
  padding: 8px 24px 24px;
}

.rich-text {
  white-space: pre-wrap;
  line-height: 1.9;
  font-size: 14px;
  color: var(--ink-700);
  padding: 8px 0;
}

.review-list {
  display: flex;
  flex-direction: column;
  gap: 18px;
  padding-top: 8px;
}

.review-item {
  padding-bottom: 16px;
  border-bottom: 1px solid var(--ink-100);
}

.review-head {
  display: flex;
  align-items: center;
  gap: 12px;
  font-size: 13px;
}

.review-user {
  font-weight: 600;
  color: var(--ink-800);
}

.review-content {
  margin-top: 8px;
  font-size: 14px;
  color: var(--ink-700);
  white-space: pre-wrap;
}

.review-reply {
  margin-top: 8px;
  padding: 10px 12px;
  border-radius: var(--radius-sm);
  background: var(--ink-050);
  font-size: 13px;
  color: var(--ink-600);
}

@media (max-width: 980px) {
  .detail-top {
    grid-template-columns: 1fr;
  }
}
</style>

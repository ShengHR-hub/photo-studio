<script setup>
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { clientApi, publicApi } from '@/api'
import { authStore } from '@/stores/auth'
import StatusTag from '@/components/StatusTag.vue'
import { dateText, periodLabel, periodTime, weekdayLabel, yuan, slotStateLabel, splitNames } from '@/utils/format'

const loading = ref(true)
const home = ref({
  ongoingOrder: null,
  categories: [],
  recommended: [],
  featuredSamples: [],
  photographers: [],
  upcomingSlots: [],
  shop: {}
})

const banners = ref([])
const bannerIndex = ref(0)
let bannerTimer = null

const currentBanner = computed(() => banners.value[bannerIndex.value] || null)

const bannerLink = computed(() => {
  const b = currentBanner.value
  if (!b) return null
  if (b.linkType === 'PACKAGE' && b.linkValue) return { to: `/app/packages/${b.linkValue}` }
  if (b.linkType === 'URL' && /^https?:\/\//.test(b.linkValue || '')) return { href: b.linkValue }
  return null
})

async function loadBanners() {
  try {
    const res = await publicApi.banners()
    banners.value = res.data || []
  } catch {
    banners.value = []
  }
}

async function load() {
  loading.value = true
  try {
    const res = await clientApi.home()
    home.value = Object.assign(home.value, res.data || {})
    if (typeof (res.data && res.data.unreadCount) === 'number') {
      authStore.setUnread(res.data.unreadCount)
    }
  } catch {
    /* 错误提示由拦截器统一处理 */
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  load()
  loadBanners()
  bannerTimer = setInterval(() => {
    if (banners.value.length > 1) {
      bannerIndex.value = (bannerIndex.value + 1) % banners.value.length
    }
  }, 5000)
})

onUnmounted(() => {
  if (bannerTimer) clearInterval(bannerTimer)
})
</script>

<template>
  <div class="page home-page" v-loading="loading">
    <section v-if="currentBanner" class="banner-wrap">
      <div class="photo-box ratio-16x9 banner-box">
        <img :src="currentBanner.image" :alt="currentBanner.title || ''" />
        <div class="banner-foot">
          <div v-if="currentBanner.title" class="banner-cap">{{ currentBanner.title }}</div>
          <div class="banner-actions">
            <div v-if="banners.length > 1" class="banner-dots">
              <button
                v-for="(b, i) in banners"
                :key="b.id"
                type="button"
                class="banner-dot"
                :class="{ on: i === bannerIndex }"
                :aria-label="`切换到第 ${i + 1} 张`"
                @click="bannerIndex = i"
              />
            </div>
            <router-link v-if="bannerLink && bannerLink.to" :to="bannerLink.to" class="banner-btn">查看详情</router-link>
            <a
              v-else-if="bannerLink && bannerLink.href"
              :href="bannerLink.href"
              target="_blank"
              rel="noopener noreferrer"
              class="banner-btn"
            >
              查看详情
            </a>
          </div>
        </div>
      </div>
    </section>
    <section class="panel hero">
      <div class="hero-text">
        <div class="hero-shop">{{ home.shop.name || '光屿影像 · 摄影工作室预约管理系统' }}</div>
        <h1 class="hero-title serif-title">把每一次快门，都留成可以翻看的旧时光</h1>
        <p class="hero-desc">
          在线选择套餐与拍摄档期，提交后由门店审核确认；拍摄、选片、交付每一步都会在「我的订单」里留痕。
        </p>
        <div class="hero-actions">
          <router-link to="/app/booking">
            <el-button type="primary" class="accent-btn" size="large">立即预约</el-button>
          </router-link>
          <router-link to="/app/packages">
            <el-button size="large">浏览套餐</el-button>
          </router-link>
        </div>
      </div>
      <div class="hero-meta">
        <div class="meta-item">
          <span class="meta-label">门店电话</span>
          <span class="meta-value">{{ home.shop.phone || '-' }}</span>
        </div>
        <div class="meta-item">
          <span class="meta-label">门店地址</span>
          <span class="meta-value">{{ home.shop.address || '-' }}</span>
        </div>
        <div class="meta-item">
          <span class="meta-label">可预约范围</span>
          <span class="meta-value">明天起 {{ home.shop.bookableDays || 30 }} 天内</span>
        </div>
        <div class="meta-item">
          <span class="meta-label">取消规则</span>
          <span class="meta-value">拍摄前 {{ home.shop.cancelLimitHours || 48 }} 小时可取消</span>
        </div>
      </div>
    </section>

    <section v-if="home.ongoingOrder" class="panel ongoing">
      <div class="panel-head">
        <div>
          <div class="panel-title">进行中的预约</div>
          <div class="panel-sub">订单号 {{ home.ongoingOrder.orderNo }}</div>
        </div>
        <StatusTag :status="home.ongoingOrder.status" :label="home.ongoingOrder.statusLabel" />
      </div>
      <div class="ongoing-body">
        <div class="ongoing-info">
          <div class="ongoing-name">{{ home.ongoingOrder.pkgName }}</div>
          <div class="ongoing-line">
            {{ dateText(home.ongoingOrder.shootDate) }}
            <span class="text-muted">{{ periodLabel(home.ongoingOrder.period) }} {{ periodTime(home.ongoingOrder.period) }}</span>
          </div>
          <div class="ongoing-line text-muted">摄影师：{{ home.ongoingOrder.photographerName || '待安排' }}</div>
          <div class="ongoing-line">
            套餐价 <span class="price">{{ yuan(home.ongoingOrder.pkgPrice) }}</span>
            <span class="text-muted">定金 {{ yuan(home.ongoingOrder.pkgDeposit) }}</span>
          </div>
          <div class="ongoing-actions">
            <router-link :to="`/app/orders/${home.ongoingOrder.id}`">
              <el-button size="small">查看订单</el-button>
            </router-link>
            <router-link v-if="(home.ongoingOrder.actions || []).includes('review')" :to="`/app/orders/${home.ongoingOrder.id}/review`">
              <el-button size="small" type="primary" class="accent-btn">去评价</el-button>
            </router-link>
          </div>
        </div>
      </div>
    </section>

    <section class="section">
      <div class="panel-head">
        <div class="panel-title">套餐类型</div>
        <router-link to="/app/packages" class="more">全部套餐 →</router-link>
      </div>
      <div class="cat-row">
        <router-link
          v-for="cat in home.categories"
          :key="cat.id"
          :to="`/app/packages?categoryId=${cat.id}`"
          class="cat-chip"
        >
          <span class="cat-name">{{ cat.name }}</span>
          <span class="cat-count">{{ cat.packageCount || 0 }} 套</span>
        </router-link>
      </div>
    </section>

    <section class="section">
      <div class="panel-head">
        <div class="panel-title">推荐套餐</div>
        <router-link to="/app/packages" class="more">查看更多 →</router-link>
      </div>
      <div class="grid pkg-grid">
        <router-link
          v-for="pkg in home.recommended"
          :key="pkg.id"
          :to="`/app/packages/${pkg.id}`"
          class="panel pkg-card"
        >
          <div class="photo-box ratio-4x3">
            <img v-if="pkg.cover" :src="pkg.cover" :alt="pkg.name" loading="lazy" />
            <div v-else class="img-empty">暂无图片</div>
            <span class="badge pkg-cat">{{ pkg.categoryName }}</span>
          </div>
          <div class="pkg-body">
            <div class="pkg-name">{{ pkg.name }}</div>
            <div class="pkg-meta text-muted">
              {{ pkg.durationDesc || '时长待定' }} · 最多 {{ pkg.maxPeople || 1 }} 人
            </div>
            <div class="row-between">
              <span class="price">{{ yuan(pkg.price) }}</span>
              <span class="text-muted pkg-deposit">定金 {{ yuan(pkg.deposit) }}</span>
            </div>
          </div>
        </router-link>
      </div>
    </section>

    <section v-if="home.featuredSamples.length" class="section">
      <div class="panel-head">
        <div class="panel-title">精选样片</div>
        <router-link to="/app/gallery" class="more">作品集 →</router-link>
      </div>
      <div class="grid sample-grid">
        <router-link
          v-for="s in home.featuredSamples"
          :key="s.id"
          :to="`/app/packages/${s.packageId}`"
          class="photo-box ratio-3x4 sample-item"
        >
          <img :src="s.url" :alt="s.title || ''" loading="lazy" />
          <div class="sample-cap">{{ s.packageName }}</div>
        </router-link>
      </div>
    </section>

    <section class="section">
      <div class="panel-head">
        <div class="panel-title">拍摄团队</div>
        <router-link to="/app/photographers" class="more">全部摄影师 →</router-link>
      </div>
      <div class="grid photographer-grid">
        <div v-for="p in home.photographers" :key="p.id" class="panel ph-card">
          <el-avatar :size="56" :src="p.avatar || undefined" class="ph-avatar">{{ p.name.slice(0, 1) }}</el-avatar>
          <div class="ph-name">{{ p.name }}</div>
          <div class="ph-title text-muted">{{ p.title }}</div>
          <div class="ph-tags">
            <span v-for="tag in splitNames(p.specialtyNames)" :key="tag" class="badge">{{ tag }}</span>
          </div>
        </div>
      </div>
    </section>

    <section class="section">
      <div class="panel-head">
        <div class="panel-title">近期可约档期</div>
        <router-link to="/app/booking" class="more">去预约 →</router-link>
      </div>
      <div class="day-row">
        <router-link
          v-for="d in home.upcomingSlots"
          :key="d.date"
          :to="`/app/booking?date=${d.date}`"
          class="panel day-card"
        >
          <div class="day-date">{{ dateText(d.date).slice(5) }}</div>
          <div class="day-week text-muted">{{ weekdayLabel(d.weekday) }}</div>
          <div class="slot-chip" :class="`state-${d.amState}`">{{ slotStateLabel(d.amState) }}</div>
          <div class="slot-chip" :class="`state-${d.pmState}`">{{ slotStateLabel(d.pmState) }}</div>
        </router-link>
      </div>
    </section>
  </div>
</template>

<style scoped>
.section {
  margin-top: var(--gap-xl);
}

.banner-wrap {
  margin-bottom: var(--gap-lg);
}

.banner-box {
  border: 1px solid var(--card-border);
  border-radius: var(--radius-lg);
}

.banner-foot {
  position: absolute;
  left: 0;
  right: 0;
  bottom: 0;
  padding: 40px 20px 18px;
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 16px;
  background: linear-gradient(180deg, rgba(0, 0, 0, 0) 0%, rgba(0, 0, 0, 0.55) 100%);
}

.banner-cap {
  font-size: 18px;
  font-weight: 600;
  color: #fff;
}

.banner-actions {
  display: flex;
  align-items: center;
  gap: 14px;
  flex-shrink: 0;
}

.banner-btn {
  padding: 6px 16px;
  border-radius: 999px;
  font-size: 13px;
  color: var(--ink-900);
  background: rgba(255, 255, 255, 0.9);
  border: 1px solid var(--card-border);
}

.banner-btn:hover {
  background: #fff;
}

.banner-dots {
  display: flex;
  gap: 8px;
}

.banner-dot {
  width: 8px;
  height: 8px;
  padding: 0;
  border: none;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.55);
  cursor: pointer;
}

.banner-dot.on {
  background: #fff;
}

.hero {
  display: grid;
  grid-template-columns: 1.5fr 1fr;
  gap: var(--gap-xl);
  padding: 36px 32px;
}

.hero-shop {
  font-size: 12px;
  letter-spacing: 0.2em;
  color: var(--ink-500);
}

.hero-title {
  margin: 10px 0 12px;
  font-size: 30px;
  line-height: 1.4;
  color: var(--ink-900);
  font-weight: 600;
}

.hero-desc {
  margin: 0 0 22px;
  font-size: 14px;
  color: var(--ink-600);
  max-width: 560px;
}

.hero-actions {
  display: flex;
  gap: 12px;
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

.hero-meta {
  display: flex;
  flex-direction: column;
  justify-content: center;
  gap: 14px;
  padding-left: var(--gap-lg);
  border-left: 1px solid var(--ink-100);
}

.meta-item {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.meta-label {
  font-size: 12px;
  color: var(--ink-400);
}

.meta-value {
  font-size: 14px;
  color: var(--ink-800);
}

.ongoing {
  margin-top: var(--gap-lg);
  padding: var(--gap-lg);
}

.ongoing-body {
  display: flex;
  gap: var(--gap-lg);
}

.ongoing-info {
  display: flex;
  flex-direction: column;
  gap: 6px;
  flex: 1;
}

.ongoing-name {
  font-size: 17px;
  font-weight: 600;
  color: var(--ink-900);
}

.ongoing-line {
  font-size: 13.5px;
  display: flex;
  align-items: center;
  gap: 10px;
}

.ongoing-actions {
  margin-top: 10px;
  display: flex;
  gap: 10px;
}

.more {
  font-size: 13px;
  color: var(--ink-500);
}

.more:hover {
  color: var(--ink-900);
}

.cat-row {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
}

.cat-chip {
  display: flex;
  align-items: baseline;
  gap: 8px;
  padding: 12px 18px;
  border-radius: var(--radius-md);
  background: var(--card-bg);
  border: 1px solid var(--card-border);
  transition: border-color 0.15s, transform 0.15s;
}

.cat-chip:hover {
  border-color: var(--card-border-strong);
  transform: translateY(-1px);
}

.cat-name {
  font-size: 14px;
  font-weight: 600;
  color: var(--ink-900);
}

.cat-count {
  font-size: 12px;
  color: var(--ink-400);
}

.pkg-grid {
  grid-template-columns: repeat(auto-fill, minmax(260px, 1fr));
}

.pkg-card {
  overflow: hidden;
  display: flex;
  flex-direction: column;
  transition: transform 0.2s, box-shadow 0.2s;
}

.pkg-card:hover {
  transform: translateY(-2px);
  box-shadow: var(--shadow-md);
}

.pkg-cat {
  position: absolute;
  left: 10px;
  top: 10px;
}

.img-empty {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  color: var(--ink-400);
  font-size: 12px;
}

.pkg-body {
  padding: 14px 16px 16px;
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.pkg-name {
  font-size: 15px;
  font-weight: 600;
  color: var(--ink-900);
}

.pkg-meta {
  font-size: 12.5px;
}

.pkg-deposit {
  font-size: 12px;
}

.sample-grid {
  grid-template-columns: repeat(auto-fill, minmax(180px, 1fr));
}

.sample-item {
  border: 1px solid var(--card-border);
}

.sample-cap {
  position: absolute;
  left: 0;
  right: 0;
  bottom: 0;
  padding: 18px 10px 8px;
  font-size: 12px;
  color: #fff;
  background: linear-gradient(180deg, rgba(0, 0, 0, 0) 0%, rgba(0, 0, 0, 0.55) 100%);
}

.photographer-grid {
  grid-template-columns: repeat(auto-fill, minmax(200px, 1fr));
}

.ph-card {
  padding: 22px 16px;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;
  text-align: center;
}

.ph-avatar {
  background: var(--ink-200);
  color: var(--ink-700);
}

.ph-name {
  margin-top: 6px;
  font-size: 15px;
  font-weight: 600;
  color: var(--ink-900);
}

.ph-title {
  font-size: 12.5px;
}

.ph-tags {
  margin-top: 6px;
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  gap: 6px;
}

.day-row {
  display: grid;
  grid-template-columns: repeat(7, minmax(0, 1fr));
  gap: 12px;
}

.day-card {
  padding: 14px 10px;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;
  transition: border-color 0.15s;
}

.day-card:hover {
  border-color: var(--card-border-strong);
}

.day-date {
  font-size: 17px;
  font-weight: 600;
  color: var(--ink-900);
}

.day-week {
  font-size: 12px;
  margin-bottom: 4px;
}

.day-card .slot-chip {
  width: 100%;
  cursor: default;
}

@media (max-width: 980px) {
  .hero {
    grid-template-columns: 1fr;
  }
  .hero-meta {
    padding-left: 0;
    border-left: none;
    border-top: 1px solid var(--ink-100);
    padding-top: var(--gap-md);
  }
  .day-row {
    grid-template-columns: repeat(4, minmax(0, 1fr));
  }
}

@media (max-width: 640px) {
  .hero-title {
    font-size: 24px;
  }
  .day-row {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
</style>

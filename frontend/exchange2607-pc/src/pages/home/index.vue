<template>
  <div class="pc-page home-page">
    <div class="home-grid">
      <!-- 左侧主区域 -->
      <div class="home-main">
        <!-- 资产概览卡 -->
        <div class="asset-overview" @click="router.push('/assets')">
          <div class="asset-overview__bg"></div>
          <div class="asset-overview__content">
            <div class="asset-overview__header">
              <span class="asset-overview__label">{{ t('common.totalAssetsUsdt') }}</span>
              <button v-if="userStore.isLoggedIn" class="asset-overview__toggle" @click.stop="hideBalance = !hideBalance">
                <t-icon :name="hideBalance ? 'eye-slash' : 'eye'" />
              </button>
            </div>
            <div class="asset-overview__value">
              <template v-if="!userStore.isLoggedIn">--</template>
              <template v-else-if="hideBalance">******</template>
              <template v-else>{{ formatAmount(total?.totalUsdt) }}</template>
            </div>
            <div class="asset-overview__fiat">
              <template v-if="!userStore.isLoggedIn">{{ t('home.loginToViewAssets') }}</template>
              <template v-else-if="total?.totalFiat != null && !hideBalance">≈ {{ formatNum(total.totalFiat, 2) }} {{ total.fiatCode }}</template>
            </div>
          </div>
          <div class="asset-overview__actions">
            <button class="asset-action-btn" @click.stop="go('/deposit')">
              <t-icon name="arrow-down" />
              <span>{{ t('deposit.title') }}</span>
            </button>
            <button class="asset-action-btn" @click.stop="go('/withdraw')">
              <t-icon name="arrow-up" />
              <span>{{ t('withdraw.title') }}</span>
            </button>
            <button class="asset-action-btn" @click.stop="go('/assetTransfer')">
              <t-icon name="swap" />
              <span>{{ t('assetTransfer.title') }}</span>
            </button>
            <button class="asset-action-btn" @click.stop="go('/c2cHall')">
              <t-icon name="cart" />
              <span>{{ t('home.c2cBuy') }}</span>
            </button>
          </div>
        </div>

        <!-- 快捷入口 -->
        <div class="quick-grid">
          <div class="quick-card" @click="go('/spotTrade')">
            <div class="quick-card__icon quick-card__icon--blue">
              <t-icon name="chart-bar" />
            </div>
            <div class="quick-card__text">
              <span class="quick-card__title">{{ t('tabbar.spot') }}</span>
              <span class="quick-card__desc">{{ t('home.spotDesc') }}</span>
            </div>
          </div>
          <div class="quick-card" @click="go('/perpTrade')">
            <div class="quick-card__icon quick-card__icon--gold">
              <t-icon name="chart-line" />
            </div>
            <div class="quick-card__text">
              <span class="quick-card__title">{{ t('perpTrade.title') }}</span>
              <span class="quick-card__desc">{{ t('home.perpDesc') }}</span>
            </div>
          </div>
          <div class="quick-card" @click="go('/investment')">
            <div class="quick-card__icon quick-card__icon--green">
              <t-icon name="money" />
            </div>
            <div class="quick-card__text">
              <span class="quick-card__title">{{ t('investmentCommon.earn') }}</span>
              <span class="quick-card__desc">{{ t('home.earnDesc') }}</span>
            </div>
          </div>
          <div class="quick-card" @click="go('/account/invite')">
            <div class="quick-card__icon quick-card__icon--purple">
              <t-icon name="gift" />
            </div>
            <div class="quick-card__text">
              <span class="quick-card__title">{{ t('home.inviteEarn') }}</span>
              <span class="quick-card__desc">{{ t('home.inviteDesc') }}</span>
            </div>
          </div>
        </div>

        <!-- 进行中订单 / 新手引导 -->
        <div class="home-block">
          <div class="home-section-head">
            <h3 class="home-section-title">
              {{ ongoingOrders.length ? t('home.ongoingTitle') : t('home.guideTitle') }}
            </h3>
            <router-link v-if="ongoingOrders.length" :to="{ name: 'c2cMyOrders' }" class="home-section-link">
              {{ t('home.viewAll') }}
              <t-icon name="chevron-right" />
            </router-link>
          </div>

          <div v-if="ongoingOrders.length" class="ongoing-list">
            <div v-for="row in ongoingOrders" :key="row.id" class="ongoing-row" @click="openOrder(row)">
              <t-tag size="small" :theme="isBuy(row) ? 'success' : 'danger'" variant="outline">
                {{ isBuy(row) ? t('c2cCommon.buy') : t('c2cCommon.sell') }} {{ row.assetCode }}
              </t-tag>
              <span class="ongoing-total">{{ formatNum(row.fiatAmount, 2) }} {{ row.fiatCode }}</span>
              <span class="ongoing-status" :class="statusClass(row)">{{ statusText(row) }}</span>
              <span class="ongoing-time">{{ String(row.createTime || '').slice(5, 16) }}</span>
              <button type="button" class="ongoing-btn" @click.stop="openOrder(row)">
                {{ t('home.goHandle') }}
                <t-icon name="chevron-right" />
              </button>
            </div>
          </div>

          <div v-else class="guide-steps">
            <div
              v-for="(step, i) in guideSteps"
              :key="i"
              class="guide-step"
              @click="step.action()"
            >
              <span class="guide-step__num">{{ i + 1 }}</span>
              <div class="guide-step__text">
                <span class="guide-step__title">{{ step.title }}</span>
                <span class="guide-step__desc">{{ step.desc }}</span>
              </div>
              <t-icon name="chevron-right" class="guide-step__arrow" />
            </div>
          </div>
        </div>

        <!-- 市场行情 -->
        <div class="home-markets">
          <div class="home-section-head">
            <h3 class="home-section-title">{{ t('home.marketOverview') }}</h3>
            <router-link :to="{ path: '/markets', query: { tab: homeCategory } }" class="home-section-link">
              {{ t('home.viewAll') }}
              <t-icon name="chevron-right" />
            </router-link>
          </div>
          <MarketList
            v-model:category="homeCategory"
            show-tabs
            show-sub-tabs
            detail
            :limit="10"
            show-action
          />
        </div>
      </div>

      <!-- 右侧边栏 -->
      <aside class="home-side">
        <!-- 公告栏 -->
        <div class="side-card">
          <div class="side-card__head">
            <h3 class="side-card__title">
              <t-icon name="notification" class="side-card__icon" />
              {{ t('footer.notice') }}
            </h3>
            <router-link to="/noticeList" class="side-card__more">{{ t('home.more') }}</router-link>
          </div>
          <div class="notice-list">
            <t-loading v-if="noticesLoading" size="small" class="notice-loading" />
            <template v-else-if="notices.length">
              <router-link
                v-for="item in notices"
                :key="item.id"
                :to="{ name: 'noticeDetail', query: { id: item.id } }"
                class="notice-item"
              >
                <span class="notice-dot"></span>
                <span class="notice-title">{{ item.title }}</span>
                <span class="notice-date">{{ item.publishTime?.slice(0, 10) }}</span>
              </router-link>
            </template>
            <div v-else class="notice-empty">{{ t('common.noData') }}</div>
          </div>
        </div>

        <!-- 精选理财 -->
        <div v-if="featuredProducts.length" class="side-card">
          <div class="side-card__head">
            <h3 class="side-card__title">
              <t-icon name="money" class="side-card__icon" />
              {{ t('home.featuredTitle') }}
            </h3>
            <router-link to="/investment" class="side-card__more">{{ t('home.more') }}</router-link>
          </div>
          <div class="featured-list">
            <div
              v-for="p in featuredProducts"
              :key="p.id"
              class="featured-item"
              @click="goProduct(p)"
            >
              <CurrencyLogo :code="p.assetCode" :size="20" />
              <div class="featured-item__main">
                <span class="featured-item__asset">{{ p.assetCode }}</span>
                <span class="featured-item__meta">{{ productTypeLabel(p) }} · {{ termText(p) }}</span>
              </div>
              <div class="featured-item__rate">
                <b>{{ rateOf(p) }}<i>% APY</i></b>
              </div>
            </div>
          </div>
        </div>

      </aside>
    </div>

    <!-- 底部功能入口 -->
    <div class="home-entries">
      <div
        v-for="entry in entries"
        :key="entry.key"
        class="entry-card"
        @click="entry.action()"
      >
        <span class="entry-card__icon"><t-icon :name="entry.icon" /></span>
        <div class="entry-card__text">
          <span class="entry-card__title">{{ entry.title }}</span>
          <span class="entry-card__desc">{{ entry.desc }}</span>
        </div>
        <t-icon name="chevron-right" class="entry-card__arrow" />
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue';
import { useRouter } from 'vue-router';
import { useI18n } from 'vue-i18n';

import { MessagePlugin } from 'tdesign-vue-next';

import { apiData } from '@/api/http';
import { c2cApi, investmentApi, memberAssetApi, noticeApi } from '@/api/modules';
import type { TotalValue, NoticeAbstract, InvestmentProduct } from '@/api/types';
import { useUserStore, useMemberStore, useAppStore } from '@/store';
import type { MarketCategory } from '@/composables/useMarkets';
import { useAppDownload } from '@/composables/useAppDownload';
import { formatNum } from '@/utils/format';
import { useDictItemText } from '@/utils/dictItem';
import { openCustomerServiceInNewTabAsync } from '@/utils/customerService';
import MarketList from '@/components/MarketList.vue';
import CurrencyLogo from '@/components/CurrencyLogo.vue';

const { t } = useI18n();
const router = useRouter();
const userStore = useUserStore();
const memberStore = useMemberStore();
const appStore = useAppStore();
const dictText = useDictItemText();

const total = ref<TotalValue | null>(null);
const hideBalance = ref(false);
const notices = ref<NoticeAbstract[]>([]);
const noticesLoading = ref(false);
const homeCategory = ref<MarketCategory>('spot');
const ongoingOrders = ref<any[]>([]);
const featuredProducts = ref<InvestmentProduct[]>([]);

function formatAmount(value?: number | null) {
  if (value === undefined || value === null) return '--';
  return Number(value).toLocaleString('en-US', { minimumFractionDigits: 2, maximumFractionDigits: 2 });
}

function go(path: string) {
  if (!userStore.isLoggedIn) {
    router.push({ path: '/login', query: { redirect: encodeURIComponent(path) } });
    return;
  }
  router.push(path);
}

async function loadNotices() {
  noticesLoading.value = true;
  try {
    const res = await apiData(noticeApi.findNoticeByPage({ pageNum: 1, pageSize: 5 }));
    notices.value = res?.content || [];
  } catch { /* 静默 */ } finally {
    noticesLoading.value = false;
  }
}

async function loadTotalValue() {
  if (!userStore.isLoggedIn) return;
  try {
    total.value = await apiData(memberAssetApi.getTotalValue(appStore.effectiveDisplayFiat));
  } catch { /* 全局已提示 */ }
}

/** 进行中订单：待付款(1) + 已付款(2)，按创建时间倒序取前 3 条 */
async function loadOngoingOrders() {
  if (!userStore.isLoggedIn) {
    ongoingOrders.value = [];
    return;
  }
  try {
    const [unpaid, paid] = await Promise.all([
      apiData(c2cApi.findMyOrderByPage({ pageNum: 1, pageSize: 3, status: '1' })),
      apiData(c2cApi.findMyOrderByPage({ pageNum: 1, pageSize: 3, status: '2' })),
    ]);
    ongoingOrders.value = [...(unpaid?.content || []), ...(paid?.content || [])]
      .sort((a, b) => String(b.createTime || '').localeCompare(String(a.createTime || '')))
      .slice(0, 3);
  } catch {
    ongoingOrders.value = [];
  }
}

/** 精选理财：游客也可访问，取前 5 个在售产品 */
async function loadFeaturedProducts() {
  try {
    const list = await apiData(investmentApi.findEnabledProducts());
    featuredProducts.value = (list || []).slice(0, 5);
  } catch { /* 静默 */ }
}

const { appDownloadUrl, ensureAppDownloadUrl } = useAppDownload();

const guideSteps = computed(() => [
  {
    title: t('home.guideStep1Title'),
    desc: t('home.guideStep1Desc'),
    action: () => router.push(userStore.isLoggedIn ? '/account/verify' : '/register'),
  },
  {
    title: t('home.guideStep2Title'),
    desc: t('home.guideStep2Desc'),
    action: () => go('/deposit'),
  },
  {
    title: t('home.guideStep3Title'),
    desc: t('home.guideStep3Desc'),
    action: () => go('/spotTrade'),
  },
]);

function isBuy(row: any) { return row.buyerId === userStore.accountId; }
function statusText(row: any) { return dictText('c2cOrderStatus', row.status, row.statusName); }
function statusClass(row: any) {
  const s = String(row.status);
  if (s === '2') return 'is-gold';
  return 'is-warn';
}
function openOrder(row: any) {
  router.push({ name: 'c2cOrderDetail', query: { orderId: row.id } });
}
function rateOf(p: any) { return p.subsidizedRate && p.rewardLimit ? p.subsidizedRate : p.annualRate; }
function productTypeLabel(p: any) {
  if (p.productType === 'FLEXIBLE') return t('investmentCommon.flexible');
  return dictText('investmentProductType', p.productType, p.productTypeName || '');
}
function termText(p: any) {
  if (p.productType === 'FLEXIBLE') return t('investmentCommon.redeemAnytime');
  return t('investmentIndex.termDays', { n: p.lockDays || 0 });
}
function goProduct(p: any) {
  router.push({ name: 'investmentProductDetail', query: { id: p.id, assetCode: p.assetCode } });
}

/** 底部功能入口：App 下载未配置时自动隐藏该项 */
const entries = computed(() => {
  const list: Array<{ key: string; icon: string; title: string; desc: string; action: () => void }> = [];
  if (appDownloadUrl.value) {
    list.push({
      key: 'app',
      icon: 'download',
      title: t('appUpdate.downloadApp'),
      desc: t('home.entryAppDesc'),
      action: () => window.open(appDownloadUrl.value, '_blank', 'noopener,noreferrer'),
    });
  }
  list.push(
    {
      key: 'help',
      icon: 'help-circle',
      title: t('footer.help'),
      desc: t('usingHelpList.heroDesc'),
      action: () => router.push({ name: 'usingHelpList' }),
    },
    {
      key: 'security',
      icon: 'lock-on',
      title: t('footer.security'),
      desc: t('account.security.desc'),
      action: () => go('/account/security'),
    },
    {
      key: 'support',
      icon: 'chat',
      title: t('footer.support'),
      desc: t('home.entrySupportDesc'),
      action: async () => {
        const ok = await openCustomerServiceInNewTabAsync();
        if (!ok) MessagePlugin.warning(t('home.supportBusy'));
      },
    },
  );
  return list;
});

onMounted(async () => {
  loadNotices();
  loadFeaturedProducts();
  ensureAppDownloadUrl();
  if (!userStore.isLoggedIn) return;
  memberStore.ensureMemberInfo().catch(() => {});
  loadOngoingOrders();
  await loadTotalValue();
});

/** 头部切换折算货币后重算总资产 */
watch(() => appStore.effectiveDisplayFiat, () => { void loadTotalValue(); });
</script>

<style scoped>
.home-page {
  padding: var(--pc-page-gap) var(--pc-space-lg);
}

/* 主网格 */
.home-grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 320px;
  gap: var(--pc-space-lg);
  align-items: start;
}
.home-main {
  display: flex;
  flex-direction: column;
  gap: var(--pc-space-lg);
  min-width: 0;
}
.home-side {
  display: flex;
  flex-direction: column;
  gap: var(--pc-space-lg);
  position: sticky;
  top: calc(var(--pc-header-height) + var(--pc-space-md));
}

/* ── 底部功能入口 ── */
.home-entries {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(220px, 1fr));
  gap: var(--pc-space-md);
  margin-top: var(--pc-space-lg);
}
.entry-card {
  display: flex;
  align-items: center;
  gap: var(--pc-space-md);
  padding: var(--pc-space-md) var(--pc-space-lg);
  background: var(--pc-surface);
  border: 1px solid var(--pc-border);
  border-radius: var(--pc-radius-lg);
  cursor: pointer;
  transition: all var(--pc-transition);
}
.entry-card:hover {
  border-color: var(--pc-border-gold);
  box-shadow: var(--pc-shadow-sm);
  transform: translateY(-1px);
}
.entry-card__icon {
  width: 38px;
  height: 38px;
  flex-shrink: 0;
  border-radius: var(--pc-radius-md);
  background: var(--pc-gold-soft);
  color: var(--pc-gold);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 18px;
}
.entry-card__text {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}
.entry-card__title {
  font-size: var(--pc-font-sm);
  font-weight: 600;
  color: var(--pc-text-bright);
}
.entry-card__desc {
  font-size: var(--pc-font-xs);
  color: var(--pc-text-muted);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.entry-card__arrow {
  margin-left: auto;
  color: var(--pc-text-dim);
}

/* ── 资产概览卡 ── */
.asset-overview {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: var(--pc-space-xl) var(--pc-space-xl);
  border-radius: var(--pc-radius-xl);
  border: 1px solid var(--pc-border-gold);
  overflow: hidden;
  cursor: pointer;
  transition: box-shadow var(--pc-transition);
}
.asset-overview:hover {
  box-shadow: var(--pc-shadow-gold);
}
.asset-overview__bg {
  position: absolute;
  inset: 0;
  background: var(--pc-gradient-gold);
  z-index: 0;
}
.asset-overview__content {
  position: relative;
  z-index: 1;
}
.asset-overview__header {
  display: flex;
  align-items: center;
  gap: var(--pc-space-xs);
}
.asset-overview__label {
  font-size: var(--pc-font-sm);
  color: var(--pc-text-muted);
  text-transform: uppercase;
  letter-spacing: 0.04em;
}
.asset-overview__toggle {
  border: 0;
  background: transparent;
  color: var(--pc-text-dim);
  cursor: pointer;
  padding: 2px;
  font-size: 14px;
}
.asset-overview__toggle:hover {
  color: var(--pc-gold);
}
.asset-overview__value {
  margin-top: var(--pc-space-xs);
  font-size: var(--pc-font-3xl);
  font-weight: 700;
  color: var(--pc-gold);
  font-variant-numeric: tabular-nums;
  letter-spacing: -0.02em;
}
.asset-overview__fiat {
  margin-top: 6px;
  font-size: var(--pc-font-sm);
  color: var(--pc-text-dim);
}
.asset-overview__actions {
  position: relative;
  z-index: 1;
  display: flex;
  gap: var(--pc-space-xs);
}
.asset-action-btn {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
  padding: 10px 16px;
  border: 1px solid var(--pc-border-strong);
  border-radius: var(--pc-radius-md);
  background: var(--pc-surface);
  color: var(--pc-text-secondary);
  font-size: var(--pc-font-xs);
  cursor: pointer;
  transition: all var(--pc-transition-fast);
  min-width: 64px;
}
.asset-action-btn:hover {
  border-color: var(--pc-border-gold);
  color: var(--pc-gold);
}

/* ── 快捷入口 ── */
.quick-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: var(--pc-space-md);
}
.quick-card {
  display: flex;
  align-items: center;
  gap: var(--pc-space-md);
  padding: var(--pc-space-md) var(--pc-space-lg);
  background: var(--pc-surface);
  border: 1px solid var(--pc-border);
  border-radius: var(--pc-radius-lg);
  cursor: pointer;
  transition: all var(--pc-transition);
}
.quick-card:hover {
  border-color: var(--pc-border-gold);
  box-shadow: var(--pc-shadow-sm);
  transform: translateY(-1px);
}
.quick-card__icon {
  width: 40px;
  height: 40px;
  flex-shrink: 0;
  border-radius: var(--pc-radius-md);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 20px;
}
.quick-card__icon--blue {
  background: rgba(74, 158, 255, 0.1);
  color: #4a9eff;
}
.quick-card__icon--gold {
  background: var(--pc-gold-soft);
  color: var(--pc-gold);
}
.quick-card__icon--green {
  background: var(--pc-up-soft);
  color: var(--pc-up);
}
.quick-card__icon--purple {
  background: rgba(147, 112, 219, 0.1);
  color: #9370db;
}
.quick-card__text {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}
.quick-card__title {
  font-size: var(--pc-font-md);
  font-weight: 600;
  color: var(--pc-text-bright);
}
.quick-card__desc {
  font-size: var(--pc-font-xs);
  color: var(--pc-text-muted);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

/* ── 市场行情 ── */
.home-markets {
  background: var(--pc-surface);
  border: 1px solid var(--pc-border);
  border-radius: var(--pc-radius-lg);
  overflow: hidden;
}
.home-section-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: var(--pc-space-md) var(--pc-space-lg);
  border-bottom: 1px solid var(--pc-border);
}
.home-section-title {
  margin: 0;
  font-size: var(--pc-font-md);
  font-weight: 600;
  color: var(--pc-text-bright);
}
.home-section-link {
  display: inline-flex;
  align-items: center;
  gap: 2px;
  font-size: var(--pc-font-sm);
  color: var(--pc-text-muted);
  text-decoration: none;
  transition: color var(--pc-transition-fast);
}
.home-section-link:hover {
  color: var(--pc-gold);
}

/* ── 进行中订单 / 新手引导 ── */
.home-block {
  background: var(--pc-surface);
  border: 1px solid var(--pc-border);
  border-radius: var(--pc-radius-lg);
  overflow: hidden;
}
.ongoing-list {
  display: flex;
  flex-direction: column;
}
.ongoing-row {
  display: flex;
  align-items: center;
  gap: var(--pc-space-md);
  padding: var(--pc-space-md) var(--pc-space-lg);
  border-bottom: 1px solid var(--pc-border-light);
  cursor: pointer;
  transition: background var(--pc-transition-fast);
}
.ongoing-row:last-child {
  border-bottom: 0;
}
.ongoing-row:hover {
  background: var(--pc-surface-hover);
}
.ongoing-total {
  font-size: var(--pc-font-md);
  font-weight: 600;
  color: var(--pc-text-bright);
  font-variant-numeric: tabular-nums;
}
.ongoing-status {
  font-size: var(--pc-font-xs);
  padding: 2px 8px;
  border-radius: var(--pc-radius-full);
}
.ongoing-status.is-warn {
  color: #e6a23c;
  background: rgba(230, 162, 60, 0.12);
}
.ongoing-status.is-gold {
  color: var(--pc-gold);
  background: var(--pc-gold-soft);
}
.ongoing-time {
  margin-left: auto;
  font-size: var(--pc-font-xs);
  color: var(--pc-text-dim);
  font-variant-numeric: tabular-nums;
}
.ongoing-btn {
  display: inline-flex;
  align-items: center;
  gap: 2px;
  padding: 4px 10px;
  border: 1px solid var(--pc-border-gold);
  border-radius: var(--pc-radius-full);
  background: transparent;
  color: var(--pc-gold);
  font-size: var(--pc-font-xs);
  cursor: pointer;
  transition: all var(--pc-transition-fast);
}
.ongoing-btn:hover {
  background: var(--pc-gold-soft);
}

.guide-steps {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
}
.guide-step {
  display: flex;
  align-items: center;
  gap: var(--pc-space-md);
  padding: var(--pc-space-lg);
  border-right: 1px solid var(--pc-border-light);
  cursor: pointer;
  transition: background var(--pc-transition-fast);
}
.guide-step:last-child {
  border-right: 0;
}
.guide-step:hover {
  background: var(--pc-surface-hover);
}
.guide-step__num {
  width: 28px;
  height: 28px;
  flex-shrink: 0;
  border-radius: 50%;
  border: 1px solid var(--pc-border-gold);
  color: var(--pc-gold);
  font-size: var(--pc-font-sm);
  font-weight: 600;
  display: flex;
  align-items: center;
  justify-content: center;
}
.guide-step__text {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}
.guide-step__title {
  font-size: var(--pc-font-sm);
  font-weight: 600;
  color: var(--pc-text-bright);
}
.guide-step__desc {
  font-size: var(--pc-font-xs);
  color: var(--pc-text-muted);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.guide-step__arrow {
  margin-left: auto;
  color: var(--pc-text-dim);
}

/* ── 精选理财 ── */
.featured-list {
  display: flex;
  flex-direction: column;
}
.featured-item {
  display: flex;
  align-items: center;
  gap: var(--pc-space-sm);
  padding: 12px var(--pc-space-lg);
  border-bottom: 1px solid var(--pc-border-light);
  cursor: pointer;
  transition: background var(--pc-transition-fast);
}
.featured-item:last-child {
  border-bottom: 0;
}
.featured-item:hover {
  background: var(--pc-surface-hover);
}
.featured-item__main {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}
.featured-item__asset {
  font-size: var(--pc-font-sm);
  font-weight: 600;
  color: var(--pc-text-bright);
}
.featured-item__meta {
  font-size: var(--pc-font-xs);
  color: var(--pc-text-muted);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.featured-item__rate {
  margin-left: auto;
  flex-shrink: 0;
}
.featured-item__rate b {
  font-size: var(--pc-font-md);
  color: var(--pc-gold);
  font-variant-numeric: tabular-nums;
}
.featured-item__rate i {
  margin-left: 2px;
  font-size: var(--pc-font-xs);
  font-style: normal;
  font-weight: 400;
  color: var(--pc-text-muted);
}

/* ── 侧边栏 ── */
.side-card {
  background: var(--pc-surface);
  border: 1px solid var(--pc-border);
  border-radius: var(--pc-radius-lg);
  overflow: hidden;
}
.side-card__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: var(--pc-space-md) var(--pc-space-lg);
  border-bottom: 1px solid var(--pc-border);
}
.side-card__title {
  display: flex;
  align-items: center;
  gap: 8px;
  margin: 0;
  font-size: var(--pc-font-md);
  font-weight: 600;
  color: var(--pc-text-bright);
}
.side-card__icon {
  color: var(--pc-gold);
  font-size: 16px;
}
.side-card__more {
  font-size: var(--pc-font-sm);
  color: var(--pc-text-muted);
  text-decoration: none;
  transition: color var(--pc-transition-fast);
}
.side-card__more:hover {
  color: var(--pc-gold);
}
.notice-list {
  padding: var(--pc-space-sm) var(--pc-space-md);
}
.notice-item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px var(--pc-space-xs);
  text-decoration: none;
  border-bottom: 1px solid var(--pc-border-light);
  transition: background var(--pc-transition-fast);
}
.notice-item:last-child {
  border-bottom: 0;
}
.notice-item:hover {
  background: var(--pc-surface-hover);
}
.notice-dot {
  width: 4px;
  height: 4px;
  flex-shrink: 0;
  border-radius: 50%;
  background: var(--pc-gold);
}
.notice-title {
  flex: 1;
  font-size: var(--pc-font-sm);
  color: var(--pc-text-secondary);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.notice-item:hover .notice-title {
  color: var(--pc-gold);
}
.notice-date {
  font-size: var(--pc-font-xs);
  color: var(--pc-text-dim);
  flex-shrink: 0;
}
.notice-loading {
  display: flex;
  justify-content: center;
  padding: var(--pc-space-lg);
}
.notice-empty {
  padding: var(--pc-space-lg);
  text-align: center;
  color: var(--pc-text-dim);
  font-size: var(--pc-font-sm);
}

@media (max-width: 1100px) {
  .home-grid {
    grid-template-columns: 1fr;
  }
  .home-side {
    position: static;
  }
  .quick-grid {
    grid-template-columns: repeat(2, 1fr);
  }
  .guide-steps {
    grid-template-columns: 1fr;
  }
  .guide-step {
    border-right: 0;
    border-bottom: 1px solid var(--pc-border-light);
  }
  .guide-step:last-child {
    border-bottom: 0;
  }
}
</style>

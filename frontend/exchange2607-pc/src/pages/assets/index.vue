<template>
  <div class="pc-page assets-page">
    <PageHeader :title="t('tabbar.assets')" :description="t('assets.desc')" />

    <div class="assets-layout">
      <!-- 左栏：总览 + 资产列表 -->
      <div class="assets-main">
        <!-- 资产总览卡 -->
        <div class="assets-overview">
          <div class="assets-overview__bg"></div>
          <div class="assets-overview__main">
            <div class="assets-overview__header">
              <span class="assets-overview__label">{{ t('common.totalAssetsUsdt') }}</span>
              <button type="button" class="assets-overview__toggle" @click="hideBalance = !hideBalance">
                <t-icon :name="hideBalance ? 'browse-off' : 'browse'" />
              </button>
            </div>
            <div class="assets-overview__value">{{ mask(formatAmount(totalValue?.totalUsdt)) }}</div>
            <div class="assets-overview__fiat">≈ {{ mask(totalFiatText) }}</div>
          </div>
          <div class="assets-overview__stats">
            <div class="overview-stat">
              <span class="overview-stat__label">{{ t('common.available') }} (USDT)</span>
              <span class="overview-stat__value">{{ mask(formatAmount(availableUsdt)) }}</span>
            </div>
            <div class="overview-stat">
              <span class="overview-stat__label">{{ t('pc.frozen') }} (USDT)</span>
              <span class="overview-stat__value">{{ mask(formatAmount(frozenUsdt)) }}</span>
            </div>
            <div class="overview-stat">
              <span class="overview-stat__label">{{ t('investmentCommon.earn') }} (USDT)</span>
              <span class="overview-stat__value">{{ mask(formatAmount(investUsdt)) }}</span>
            </div>
          </div>
        </div>

        <!-- 资产列表 -->
        <div class="assets-content">
          <div class="assets-content__head">
            <div class="assets-tabs" role="tablist">
              <button
                v-for="tab in tabOptions"
                :key="tab.value"
                type="button"
                role="tab"
                class="assets-tab"
                :class="{ 'is-active': activeTab === tab.value }"
                :aria-selected="activeTab === tab.value"
                @click="activeTab = tab.value"
              >
                {{ tab.label }}
              </button>
            </div>
            <div class="assets-tools">
              <t-input
                v-model="keyword"
                :placeholder="t('assets.searchPlaceholder')"
                clearable
                size="small"
                class="assets-search"
              >
                <template #prefix-icon><t-icon name="search" /></template>
              </t-input>
              <t-checkbox v-model="hideSmall" class="assets-hide-small">{{ t('assets.hideSmall') }}</t-checkbox>
            </div>
          </div>

          <!-- 按币种 -->
          <template v-if="activeTab === 'currency'">
            <div class="assets-thead assets-thead--currency">
              <span class="col-currency">{{ t('assets.tabCurrency') }}</span>
              <span class="col-available">{{ t('common.available') }}</span>
              <span class="col-frozen">{{ t('pc.frozen') }}</span>
              <span class="col-total">{{ t('pc.total') }}</span>
              <span class="col-usdt">{{ t('pc.usdtValue') }}</span>
              <span class="col-action" />
            </div>
            <div class="assets-body pc-scroll">
              <div v-if="loading" class="assets-skeleton">
                <div v-for="i in 5" :key="i" class="sk-row">
                  <span class="sk-block sk-block--logo"></span>
                  <span class="sk-block"></span>
                  <span class="sk-block sk-block--sm"></span>
                </div>
              </div>
              <template v-else-if="visibleCurrencyRows.length">
                <div
                  v-for="row in visibleCurrencyRows"
                  :key="row.currencyCode"
                  class="assets-row assets-row--currency"
                  @click="openCurrency(row)"
                >
                  <span class="col-currency">
                    <CurrencyLogo :code="row.currencyCode" :size="32" />
                    <span class="currency-info">
                      <span class="currency-code">{{ row.currencyCode }}</span>
                      <span class="currency-name">{{ currencyName(row.currencyCode) }}</span>
                    </span>
                  </span>
                  <span class="col-available">{{ mask(formatByCurrency(row.currencyCode, row.available)) }}</span>
                  <span class="col-frozen">{{ mask(formatByCurrency(row.currencyCode, row.frozen)) }}</span>
                  <span class="col-total">{{ mask(formatByCurrency(row.currencyCode, row.total)) }}</span>
                  <span class="col-usdt">{{ mask(formatAmount(row.usdtValue)) }}</span>
                  <span class="col-action"><t-icon name="chevron-right" /></span>
                </div>
              </template>
              <div v-else class="assets-empty">
                <t-icon name="wallet" class="assets-empty__icon" />
                <p>{{ t('assets.empty') }}</p>
                <t-button v-if="!searching" size="small" variant="outline" @click="router.push({ name: 'deposit' })">{{ t('assets.goDeposit') }}</t-button>
              </div>
            </div>
            <div class="assets-foot">
              <span>{{ t('pc.total') }} ({{ visibleCurrencyRows.length }})</span>
              <b>{{ mask(formatAmount(visibleCurrencyUsdt)) }}</b>
            </div>
          </template>

          <!-- 按账户 -->
          <template v-else>
            <div class="assets-thead assets-thead--account">
              <span class="col-currency">{{ t('assets.tabAccount') }}</span>
              <span class="col-usdt">{{ t('pc.usdtValue') }}</span>
              <span class="col-fiat">{{ fiatColumnTitle }}</span>
              <span class="col-share">{{ t('assets.proportion') }}</span>
            </div>
            <div class="assets-body pc-scroll">
              <div v-if="loading" class="assets-skeleton">
                <div v-for="i in 4" :key="i" class="sk-row">
                  <span class="sk-block sk-block--logo"></span>
                  <span class="sk-block"></span>
                  <span class="sk-block sk-block--sm"></span>
                </div>
              </div>
              <template v-else-if="visibleAccountRows.length">
                <div v-for="row in visibleAccountRows" :key="row.accountType" class="assets-row assets-row--account">
                  <span class="col-currency">
                    <span class="account-icon"><t-icon name="wallet" /></span>
                    <span class="currency-code">{{ row.accountTypeName }}</span>
                  </span>
                  <span class="col-usdt">{{ mask(formatAmount(row.usdtValue)) }}</span>
                  <span class="col-fiat">{{ mask(formatAmount(row.fiatValue)) }}</span>
                  <span class="share-cell">
                    <span class="share-bar">
                      <t-progress
                        theme="line"
                        :percentage="row.shareBar"
                        :label="false"
                        :stroke-width="6"
                        color="var(--pc-gold)"
                        track-color="var(--pc-surface-4)"
                      />
                    </span>
                    <em :class="{ 'is-loss': row.share !== null && row.share < 0 }">{{ row.shareText }}</em>
                  </span>
                </div>
              </template>
              <div v-else class="assets-empty">
                <t-icon name="wallet" class="assets-empty__icon" />
                <p>{{ t('assets.empty') }}</p>
              </div>
            </div>
            <div class="assets-foot">
              <span>{{ t('pc.total') }} ({{ visibleAccountRows.length }})</span>
              <b>{{ mask(formatAmount(visibleAccountUsdt)) }}</b>
            </div>
          </template>
        </div>
      </div>

      <!-- 右栏：快捷操作 + 折算说明 -->
      <aside class="assets-side">
        <div class="side-card">
          <div class="side-card__head">
            <h3 class="side-card__title">
              <t-icon name="control-platform" class="side-card__icon" />
              {{ t('assets.quickActions') }}
            </h3>
          </div>
          <div class="side-actions">
            <button
              v-for="item in quickActions"
              :key="item.name"
              type="button"
              class="side-action"
              @click="router.push({ name: item.name })"
            >
              <span class="side-action__icon" :class="item.tone"><t-icon :name="item.icon" /></span>
              <span class="side-action__text">{{ item.label }}</span>
              <t-icon name="chevron-right" class="side-action__arrow" />
            </button>
          </div>
        </div>

        <div class="side-card">
          <div class="side-card__head">
            <h3 class="side-card__title">
              <t-icon name="currency-exchange" class="side-card__icon" />
              {{ fiatColumnTitle }}
            </h3>
          </div>
          <p class="side-note">{{ t('displayCurrency.desc') }}</p>
          <p class="side-note side-note--hint">{{ t('assets.fiatHint') }}</p>
        </div>
      </aside>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue';
import { useRouter } from 'vue-router';
import { useI18n } from 'vue-i18n';

import { apiData } from '@/api/http';
import { memberAssetApi } from '@/api/modules';
import type { AssetByCurrency, AssetByAccount, TotalValue } from '@/api/types';
import CurrencyLogo from '@/components/CurrencyLogo.vue';
import PageHeader from '@/components/PageHeader.vue';
import { currencyName, currencyScale, loadAllCurrencies } from '@/utils/currency';
import { formatNum } from '@/utils/format';
import { useAppStore } from '@/store';

const { t } = useI18n();
const router = useRouter();
const appStore = useAppStore();
const loading = ref(false);
const hideBalance = ref(false);
const activeTab = ref('currency');
const assets = ref<AssetByCurrency[]>([]);
const accountAssets = ref<AssetByAccount[]>([]);
const totalValue = ref<TotalValue | null>(null);

const availableUsdt = computed(() => assets.value.find((a) => a.currencyCode === 'USDT')?.available ?? 0);
const frozenUsdt = computed(() => assets.value.find((a) => a.currencyCode === 'USDT')?.frozen ?? 0);
const totalFiatText = computed(() => {
  const v = totalValue.value;
  if (!v || v.totalFiat === null || v.totalFiat === undefined) return '--';
  return `${formatNum(v.totalFiat, 2)} ${v.fiatCode}`;
});
/** 列名带上实际生效的币种（后端在入参非法时回落 CNY），避免切换后看不出数值口径 */
const fiatColumnTitle = computed(() => `${t('displayCurrency.title')}(${totalValue.value?.fiatCode || appStore.effectiveDisplayFiat})`);

/** 各账户 USDT 估值合计：作为占比分母（含负数，正负相加仍为 100%） */
const accountUsdtTotal = computed(() => accountAssets.value.reduce((sum, row) => sum + Number(row.usdtValue || 0), 0));

/**
 * 账户行 + 占比。
 * 分母 ≤ 0 时占比为 null（显示 --）；进度条宽度单独 clamp 到 0~100，
 * 因为 t-progress 直接拼 `width: ${percentage}%`，负值会退化成 100% 宽。
 */
const accountRows = computed(() => {
  const total = accountUsdtTotal.value;
  return accountAssets.value.map((row) => {
    const usdt = Number(row.usdtValue || 0);
    const share = total > 0 ? (usdt / total) * 100 : null;
    return {
      ...row,
      share,
      shareText: share === null ? '--' : `${share.toFixed(2)}%`,
      shareBar: share === null ? 0 : Math.min(100, Math.max(0, share)),
    };
  });
});

/** 赚币账户折合 USDT（后端按账户汇总里 INVEST 那一行） */
const investUsdt = computed(() => Number(accountAssets.value.find((row) => row.accountType === 'INVEST')?.usdtValue || 0));

const keyword = ref('');
const hideSmall = ref(false);
const searching = computed(() => keyword.value.trim().length > 0);

/** 小额阈值：折合 USDT 绝对值小于该值视为粉尘资产 */
const SMALL_USDT = 1;

const tabOptions = computed(() => [
  { label: t('assets.tabCurrency'), value: 'currency' },
  { label: t('assets.tabAccount'), value: 'account' },
]);

const quickActions = computed(() => [
  { label: t('deposit.heroTitle'), icon: 'arrow-down', tone: 'is-down', name: 'deposit' },
  { label: t('withdraw.heroTitle'), icon: 'arrow-up', tone: 'is-up', name: 'withdraw' },
  { label: t('assetTransfer.title'), icon: 'swap', tone: 'is-gold', name: 'assetTransfer' },
  { label: t('assets.bill'), icon: 'view-list', tone: 'is-blue', name: 'assetChangeLog' },
]);

const visibleCurrencyRows = computed(() => {
  const kw = keyword.value.trim().toLowerCase();
  return assets.value.filter((row) => {
    if (hideSmall.value && Math.abs(Number(row.usdtValue || 0)) < SMALL_USDT) return false;
    if (!kw) return true;
    return row.currencyCode.toLowerCase().includes(kw)
      || currencyName(row.currencyCode).toLowerCase().includes(kw);
  });
});

const visibleAccountRows = computed(() => {
  const kw = keyword.value.trim().toLowerCase();
  return accountRows.value.filter((row) => {
    if (hideSmall.value && Math.abs(Number(row.usdtValue || 0)) < SMALL_USDT) return false;
    if (!kw) return true;
    return (row.accountTypeName || '').toLowerCase().includes(kw);
  });
});

const visibleCurrencyUsdt = computed(() => visibleCurrencyRows.value.reduce((sum, row) => sum + Number(row.usdtValue || 0), 0));
const visibleAccountUsdt = computed(() => visibleAccountRows.value.reduce((sum, row) => sum + Number(row.usdtValue || 0), 0));

function formatAmount(value?: number | null) {
  return formatNum(value, 2);
}
function formatByCurrency(code: string, value?: number | null) {
  return formatNum(value, currencyScale(code, 4));
}

function mask(value: string) {
  return hideBalance.value ? '******' : value;
}

function openCurrency(row: AssetByCurrency) {
  router.push({ name: 'assetDetail', query: { assetCode: row.currencyCode } });
}

async function loadAll() {
  loading.value = true;
  try {
    const [summary] = await Promise.all([
      apiData(memberAssetApi.findByCurrencySummary()),
      loadFiatValues(),
      loadAllCurrencies(),
    ]);
    assets.value = summary || [];
  } finally {
    loading.value = false;
  }
}

/** 受折算货币影响的两块数据：总估值 + 按账户折算列 */
async function loadFiatValues() {
  const [byAccount, total] = await Promise.all([
    apiData(memberAssetApi.findByAccountTypeSummary(appStore.effectiveDisplayFiat)),
    apiData(memberAssetApi.getTotalValue(appStore.effectiveDisplayFiat)),
  ]);
  accountAssets.value = byAccount || [];
  totalValue.value = total || null;
}

onMounted(loadAll);

/** 头部切换折算货币后重算总估值与按账户折算列，币种列表不受影响 */
watch(() => appStore.effectiveDisplayFiat, () => { void loadFiatValues(); });
</script>

<style scoped>
.assets-page {
  padding: var(--pc-page-gap) var(--pc-space-lg);
}

/* ── 两栏工作台 ── */
.assets-layout {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 320px;
  gap: var(--pc-space-lg);
  align-items: start;
}
.assets-main {
  display: flex;
  flex-direction: column;
  gap: var(--pc-space-lg);
  min-width: 0;
}

/* ── 资产总览卡 ── */
.assets-overview {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--pc-space-xl);
  padding: var(--pc-space-xl);
  border-radius: var(--pc-radius-xl);
  border: 1px solid var(--pc-border-gold);
  overflow: hidden;
}
.assets-overview__bg {
  position: absolute;
  inset: 0;
  background: var(--pc-gradient-gold);
  z-index: 0;
}
.assets-overview__main {
  position: relative;
  z-index: 1;
  min-width: 0;
}
.assets-overview__header {
  display: flex;
  align-items: center;
  gap: var(--pc-space-xs);
}
.assets-overview__label {
  font-size: var(--pc-font-sm);
  color: var(--pc-text-muted);
  letter-spacing: 0.02em;
}
.assets-overview__toggle {
  border: 0;
  background: transparent;
  color: var(--pc-text-dim);
  cursor: pointer;
  padding: 2px;
  font-size: 14px;
}
.assets-overview__toggle:hover {
  color: var(--pc-gold);
}
.assets-overview__value {
  margin-top: var(--pc-space-xs);
  font-size: var(--pc-font-3xl);
  font-weight: 700;
  color: var(--pc-gold);
  font-variant-numeric: tabular-nums;
  letter-spacing: -0.02em;
}
.assets-overview__fiat {
  margin-top: 6px;
  font-size: var(--pc-font-sm);
  color: var(--pc-text-dim);
}
.assets-overview__stats {
  position: relative;
  z-index: 1;
  display: flex;
  flex-shrink: 0;
}
.overview-stat {
  display: flex;
  flex-direction: column;
  gap: 6px;
  padding: 0 var(--pc-space-lg);
  border-left: 1px solid var(--pc-border);
}
.overview-stat:first-child {
  padding-left: 0;
  border-left: 0;
}
.overview-stat:last-child {
  padding-right: 0;
}
.overview-stat__label {
  font-size: var(--pc-font-xs);
  color: var(--pc-text-dim);
  white-space: nowrap;
}
.overview-stat__value {
  font-size: var(--pc-font-lg);
  font-weight: 600;
  color: var(--pc-text-bright);
  font-variant-numeric: tabular-nums;
}

/* ── 资产列表 ── */
.assets-content {
  background: var(--pc-surface);
  border: 1px solid var(--pc-border);
  border-radius: var(--pc-radius-lg);
  overflow: hidden;
}
.assets-content__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--pc-space-md);
  padding: 0 var(--pc-space-lg);
  border-bottom: 1px solid var(--pc-border);
}
.assets-tabs {
  display: flex;
  gap: var(--pc-space-xl);
}
.assets-tab {
  position: relative;
  padding: 15px 0;
  border: 0;
  background: transparent;
  color: var(--pc-text-muted);
  font-size: var(--pc-font-md);
  font-weight: 500;
  cursor: pointer;
  transition: color var(--pc-transition-fast);
}
.assets-tab:hover {
  color: var(--pc-text-bright);
}
.assets-tab.is-active {
  color: var(--pc-gold);
}
.assets-tab.is-active::after {
  content: '';
  position: absolute;
  left: 0;
  right: 0;
  bottom: -1px;
  height: 2px;
  border-radius: 1px;
  background: var(--pc-gold);
}
.assets-tab:focus-visible {
  outline: 2px solid var(--pc-gold);
  outline-offset: 2px;
}
.assets-tools {
  display: flex;
  align-items: center;
  gap: var(--pc-space-md);
}
.assets-search {
  width: 220px;
}
.assets-hide-small {
  white-space: nowrap;
}
.assets-hide-small :deep(.t-checkbox__label) {
  font-size: var(--pc-font-xs);
  color: var(--pc-text-muted);
}

/* 表头 / 行：按币种 6 列、按账户 4 列 */
.assets-thead {
  display: grid;
  align-items: center;
  padding: 10px var(--pc-space-lg);
  background: var(--pc-surface-3);
  border-bottom: 1px solid var(--pc-border);
  font-size: var(--pc-font-xs);
  font-weight: 500;
  color: var(--pc-text-dim);
}
.assets-thead--currency,
.assets-row--currency {
  grid-template-columns: 1.6fr 1fr 1fr 1fr 1fr 40px;
}
.assets-thead--account,
.assets-row--account {
  grid-template-columns: 1.6fr 1fr 1fr 1.4fr;
}
.assets-thead span:not(:first-child) {
  text-align: right;
}

.assets-body {
  max-height: 560px;
  overflow-y: auto;
}
.assets-row {
  display: grid;
  align-items: center;
  min-height: 56px;
  padding: 12px var(--pc-space-lg);
  border-bottom: 1px solid var(--pc-border-light);
  font-size: var(--pc-font-base);
  transition: background var(--pc-transition-fast), box-shadow var(--pc-transition-fast);
}
.assets-row:last-child {
  border-bottom: 0;
}
.assets-row > span:not(:first-child) {
  text-align: right;
  font-variant-numeric: tabular-nums;
}
.assets-row--currency {
  cursor: pointer;
}
.assets-row--currency:hover {
  background: var(--pc-surface-hover);
  box-shadow: inset 2px 0 0 var(--pc-gold);
}

.col-currency {
  display: flex;
  align-items: center;
  gap: 12px;
  min-width: 0;
}
.currency-info {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}
.currency-code {
  font-size: var(--pc-font-base);
  font-weight: 600;
  color: var(--pc-text-bright);
}
.currency-name {
  font-size: var(--pc-font-xs);
  color: var(--pc-text-dim);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.col-available,
.col-frozen {
  font-size: 13px;
  color: var(--pc-text-secondary);
}
.col-total {
  font-size: 15px;
  font-weight: 600;
  color: var(--pc-text-bright);
}
.col-usdt {
  font-size: 15px;
  font-weight: 600;
  color: var(--pc-gold);
}
.col-fiat {
  font-size: 13px;
  color: var(--pc-text-secondary);
}
.col-share {
  font-size: var(--pc-font-xs);
  color: var(--pc-text-dim);
}
.col-action {
  display: flex;
  justify-content: flex-end;
  color: var(--pc-text-dim);
  opacity: 0.35;
  transition: color var(--pc-transition-fast), opacity var(--pc-transition-fast);
}
.assets-row--currency:hover .col-action {
  color: var(--pc-gold);
  opacity: 1;
}
.account-icon {
  width: 32px;
  height: 32px;
  border-radius: var(--pc-radius-md);
  background: var(--pc-gold-soft);
  color: var(--pc-gold);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 16px;
  flex-shrink: 0;
}

/* 占比列：细进度条 + 百分比 */
.share-cell {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 10px;
}
.share-bar {
  width: 68px;
  flex-shrink: 0;
}
.share-bar :deep(.t-progress) {
  line-height: 0;
}
.share-bar :deep(.t-progress__info) {
  display: none;
}
.share-cell em {
  width: 56px;
  flex-shrink: 0;
  font-style: normal;
  text-align: right;
  font-variant-numeric: tabular-nums;
  color: var(--pc-text-secondary);
}
.share-cell em.is-loss {
  color: var(--pc-danger);
}

/* 表尾合计 */
.assets-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px var(--pc-space-lg);
  background: var(--pc-surface-3);
  border-top: 1px solid var(--pc-border);
  font-size: var(--pc-font-xs);
  color: var(--pc-text-dim);
}
.assets-foot b {
  font-size: var(--pc-font-base);
  font-weight: 600;
  color: var(--pc-text-bright);
  font-variant-numeric: tabular-nums;
}

/* 骨架屏 */
.assets-skeleton {
  display: flex;
  flex-direction: column;
  gap: 16px;
  padding: var(--pc-space-md) var(--pc-space-lg);
}
.sk-row {
  display: flex;
  align-items: center;
  gap: 14px;
}
.sk-block {
  flex: 1;
  height: 12px;
  border-radius: var(--pc-radius-sm);
  background: var(--pc-surface-4);
  animation: sk-pulse 1.4s ease-in-out infinite;
}
.sk-block--logo {
  flex: 0 0 32px;
  height: 32px;
  border-radius: 50%;
}
.sk-block--sm {
  flex: 0 0 140px;
}
@keyframes sk-pulse {
  0%,
  100% {
    opacity: 0.45;
  }
  50% {
    opacity: 0.9;
  }
}

/* 空态 */
.assets-empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: var(--pc-space-sm);
  padding: var(--pc-space-2xl) var(--pc-space-lg);
  text-align: center;
  font-size: var(--pc-font-md);
  color: var(--pc-text-dim);
}
.assets-empty p {
  margin: 0;
}
.assets-empty__icon {
  font-size: 32px;
  opacity: 0.4;
}

/* ── 右栏 ── */
.assets-side {
  position: sticky;
  top: calc(var(--pc-header-height) + var(--pc-space-md));
  display: flex;
  flex-direction: column;
  gap: var(--pc-space-md);
}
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
  padding: 14px var(--pc-space-md);
  border-bottom: 1px solid var(--pc-border);
}
.side-card__title {
  display: flex;
  align-items: center;
  gap: var(--pc-space-xs);
  margin: 0;
  font-size: var(--pc-font-md);
  font-weight: 600;
  color: var(--pc-text-bright);
}
.side-card__icon {
  font-size: 16px;
  color: var(--pc-gold);
}
.side-actions {
  display: flex;
  flex-direction: column;
  padding: 6px;
}
.side-action {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px;
  border: 0;
  border-radius: var(--pc-radius-md);
  background: transparent;
  color: var(--pc-text-secondary);
  font-size: var(--pc-font-base);
  cursor: pointer;
  transition: background var(--pc-transition-fast), color var(--pc-transition-fast);
}
.side-action:hover {
  background: var(--pc-surface-hover);
  color: var(--pc-gold);
}
.side-action__icon {
  width: 32px;
  height: 32px;
  border-radius: var(--pc-radius-sm);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 16px;
  flex-shrink: 0;
}
.side-action__icon.is-down {
  background: var(--pc-up-soft);
  color: var(--pc-up);
}
.side-action__icon.is-up {
  background: var(--pc-down-soft);
  color: var(--pc-down);
}
.side-action__icon.is-gold {
  background: var(--pc-gold-soft);
  color: var(--pc-gold);
}
.side-action__icon.is-blue {
  background: rgba(74, 158, 255, 0.1);
  color: #4a9eff;
}
.side-action__text {
  flex: 1;
  text-align: left;
}
.side-action__arrow {
  font-size: 14px;
  color: var(--pc-text-dim);
}
.side-action:hover .side-action__arrow {
  color: var(--pc-gold);
}
.side-note {
  margin: 0;
  padding: 14px var(--pc-space-md) 0;
  font-size: var(--pc-font-xs);
  line-height: 1.7;
  color: var(--pc-text-muted);
}
.side-note--hint {
  padding-top: 6px;
  padding-bottom: 14px;
  color: var(--pc-text-dim);
}

@media (max-width: 1180px) {
  .assets-layout {
    grid-template-columns: minmax(0, 1fr);
  }
  .assets-side {
    position: static;
  }
}
@media (max-width: 900px) {
  .assets-overview {
    flex-direction: column;
    align-items: flex-start;
  }
  .assets-overview__stats {
    width: 100%;
  }
  .overview-stat {
    flex: 1;
  }
  .assets-content__head {
    flex-wrap: wrap;
    padding-bottom: var(--pc-space-sm);
  }
  .assets-search {
    width: 100%;
  }
}
</style>

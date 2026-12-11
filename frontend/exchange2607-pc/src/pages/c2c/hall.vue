<template>
  <div class="pc-page-shell c2c-hall">
    <PageHeader :title="t('c2cHall.title')" :description="t('c2cHall.desc')">
      <template #actions>
        <t-button theme="primary" @click="goPublish">
          <template #icon><t-icon name="add" /></template>
          {{ t('c2cMine.publishAd') }}
        </t-button>
      </template>
    </PageHeader>

    <C2cSubNav />

    <!-- 风险提示：默认收起的细条 -->
    <div class="hall-disclaimer" :class="{ expanded: disclaimerOpen }">
      <div class="hall-disclaimer__head" @click="disclaimerOpen = !disclaimerOpen">
        <t-icon name="info-circle" class="hall-disclaimer__icon" />
        <span>{{ t('c2cCommon.disclaimerTitle') }}</span>
        <t-icon :name="disclaimerOpen ? 'chevron-up' : 'chevron-down'" class="hall-disclaimer__caret" />
      </div>
      <div v-if="disclaimerOpen" class="hall-disclaimer__body">{{ t('c2cCommon.disclaimer') }}</div>
    </div>

    <!-- 主面板：方向切换与筛选合并为卡片顶部工具条 -->
    <div class="hall-content">
      <div class="hall-inner">
        <div class="hall-filter">
          <div class="hall-dir-tabs" role="tablist">
            <button
              type="button"
              role="tab"
              class="hall-dir-tab hall-dir-tab--buy"
              :class="{ 'is-active': activeTab === 'buy' }"
              :aria-selected="activeTab === 'buy'"
              @click="switchTab('buy')"
            >
              {{ t('c2cCommon.buy') }}
            </button>
            <button
              type="button"
              role="tab"
              class="hall-dir-tab hall-dir-tab--sell"
              :class="{ 'is-active': activeTab === 'sell' }"
              :aria-selected="activeTab === 'sell'"
              @click="switchTab('sell')"
            >
              {{ t('c2cCommon.sell') }}
            </button>
          </div>
          <t-select
            v-model="pairValue"
            :options="pairOptions"
            :placeholder="t('c2cCommon.selectPair')"
            filterable
            class="filter-select filter-select--pair"
            @change="onPairChange"
          />
          <t-input
            v-model="amountFilter"
            :placeholder="t('c2cHall.amountPlaceholder')"
            type="text"
            inputmode="decimal"
            clearable
            class="filter-input"
            @blur="loadList(true)"
          >
            <template #prefix-icon>
              <span class="filter-input__fiat">{{ fiatSymbol }}</span>
            </template>
          </t-input>
          <t-select
            v-model="paymentTypeCode"
            :options="paymentOptions"
            :placeholder="t('c2cCommon.paymentMethod')"
            clearable
            class="filter-select"
            @change="loadList(true)"
          />
          <button class="filter-reset" @click="resetFilter">
            <t-icon name="refresh" />
            <span>{{ t('c2cHall.resetFilter') }}</span>
          </button>
        </div>

        <div class="hall-thead">
          <span class="col-trader">{{ t('c2cCommon.trader') }}</span>
          <span class="col-price">{{ t('c2cCommon.unitPrice') }}</span>
          <span class="col-limit">{{ t('c2cCommon.limit') }}</span>
          <span class="col-available">{{ t('c2cCommon.available') }}</span>
          <span class="col-payment">{{ t('c2cCommon.paymentMethod') }}</span>
          <span class="col-action">{{ t('markets.colAction') }}</span>
        </div>

        <div v-if="loading" class="hall-skeleton">
          <div v-for="i in 5" :key="i" class="hall-skeleton__row" />
        </div>

        <template v-else-if="list.length">
          <div v-for="row in list" :key="row.id" class="hall-row" :class="activeTab">
            <!-- 商家 -->
            <div class="col-trader">
              <div class="trader-avatar">
                {{ (row.nickName || 'U').slice(0, 1) }}
                <span class="trader-avatar__dot" />
              </div>
              <div class="trader-info">
                <span class="trader-name">{{ row.nickName || '--' }}</span>
                <span class="trader-meta">
                  <span>{{ row.tradeDeadline }}{{ t('c2cCommon.minute') }}</span>
                  <span
                    v-if="row.premiumRate !== undefined && row.premiumRate !== null"
                    class="premium-tag"
                    :class="Number(row.premiumRate) >= 0 ? 'is-up' : 'is-down'"
                  >
                    {{ premiumText(row) }}
                  </span>
                </span>
              </div>
            </div>

            <!-- 单价：视觉焦点 -->
            <div class="col-price">
              <span class="price-value">{{ fiatSymbolOf(row.fiatCode) }} {{ formatPrice(row.price) }}</span>
            </div>

            <!-- 限额 -->
            <div class="col-limit">
              <span class="limit-value">
                {{ formatPrice(row.singleMinFiatAmount) }} - {{ formatPrice(row.singleMaxFiatAmount) }}
                <span class="limit-unit">{{ row.fiatCode }}</span>
              </span>
            </div>

            <!-- 可用 -->
            <div class="col-available">
              <CurrencyLogo :code="row.assetCode" :size="18" />
              <span class="available-value">{{ formatNum(row.availableAmount) }}</span>
              <span class="available-unit">{{ row.assetCode }}</span>
            </div>

            <!-- 支付方式 -->
            <div class="col-payment">
              <div class="payment-tags">
                <span
                  v-for="(p, idx) in visiblePayments(row)"
                  :key="paymentCode(p) || idx"
                  class="payment-tag"
                >
                  <PaymentTypeLogo :code="paymentCode(p)" :types="types" :size="14" />
                  {{ paymentName(p) || paymentLabel(paymentCode(p)) }}
                </span>
                <span v-if="extraPayments(row) > 0" class="payment-more">+{{ extraPayments(row) }}</span>
              </div>
            </div>

            <!-- 操作 -->
            <div class="col-action">
              <t-button
                class="hall-action-btn"
                size="small"
                :theme="activeTab === 'buy' ? 'success' : 'danger'"
                @click="goCreate(row)"
              >
                {{ activeTab === 'buy' ? t('c2cCommon.buy') : t('c2cCommon.sell') }} {{ row.assetCode }}
              </t-button>
            </div>
          </div>
        </template>

        <div v-else class="hall-empty">
          <t-icon name="cart" class="hall-empty__icon" />
          <p class="hall-empty__title">{{ activeTab === 'buy' ? t('c2cHall.emptyBuy') : t('c2cHall.emptySell') }}</p>
          <p class="hall-empty__desc">{{ t('c2cHall.emptyHint') }}</p>
        </div>

        <div v-if="total > 0" class="hall-pagination">
          <t-pagination
            v-model="pageNum"
            :total="total"
            :page-size="pageSize"
            :total-content="false"
            size="small"
            @change="onPageChange"
          />
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue';
import { useRouter } from 'vue-router';
import { useI18n } from 'vue-i18n';

import { apiData } from '@/api/http';
import { c2cApi, commonApi } from '@/api/modules';
import { useUserStore } from '@/store';
import { loadPaymentAccountTypes, paymentAccountTypeLabel } from '@/utils/paymentAccountType';
import { formatNum } from '@/utils/format';
import type { PaymentAccountType } from '@/api/types';
import CurrencyLogo from '@/components/CurrencyLogo.vue';
import PaymentTypeLogo from '@/components/PaymentTypeLogo.vue';
import PageHeader from '@/components/PageHeader.vue';
import C2cSubNav from '@/components/c2c/C2cSubNav.vue';

const { t } = useI18n();
const router = useRouter();
const userStore = useUserStore();

const activeTab = ref<'buy' | 'sell'>('buy');
const disclaimerOpen = ref(true);
const list = ref<any[]>([]);
const types = ref<PaymentAccountType[]>([]);
const symbols = ref<any[]>([]);
const fiats = ref<any[]>([]);
const fiatCode = ref('');
const assetCode = ref('');
const pairValue = ref('');
const paymentTypeCode = ref('');
const amountFilter = ref('');
const pageNum = ref(1);
const pageSize = ref(10);
const total = ref(0);
const loading = ref(false);

const pairOptions = computed(() =>
  symbols.value
    .map((s) => {
      const fiat = s.fiatCode;
      const asset = s.currencyCode;
      if (!fiat || !asset) return null;
      return { label: `${fiat}/${asset}`, value: `${asset}|${fiat}` };
    })
    .filter((option): option is { label: string; value: string } => !!option),
);
const paymentOptions = computed(() => types.value.map((p) => ({ label: p.name || p.code, value: p.code })));
const assetLabel = computed(() => assetCode.value || symbols.value[0]?.currencyCode || 'USDT');
/** 当前交易对法币符号，用于金额筛选输入框前缀 */
const fiatSymbol = computed(() => fiatSymbolOf(fiatCode.value));

function formatPrice(value?: string | number) { return formatNum(value, 2); }
function fiatSymbolOf(code?: string) { return fiats.value.find((f) => (f.fiatCode || f.code) === code)?.fiatSymbol || code || ''; }
function paymentCode(value: any) {
  return typeof value === 'string' ? value : String(value?.code || '');
}
function paymentName(value: any) {
  return typeof value === 'string' ? '' : String(value?.name || '');
}
function paymentLabel(code: string) { return paymentAccountTypeLabel(code, types.value, code); }
function premiumText(row: any) {
  const num = Number(row.premiumRate);
  if (!Number.isFinite(num)) return '';
  return num >= 0
    ? t('c2cHall.premiumValue', { value: `+${num.toFixed(2)}%` })
    : t('c2cHall.discountValue', { value: `${Math.abs(num).toFixed(2)}%` });
}
function visiblePayments(row: any) {
  return (row.supportedPaymentAccountTypes || []).slice(0, 2);
}
function extraPayments(row: any) {
  return Math.max(0, (row.supportedPaymentAccountTypes || []).length - 2);
}
function switchTab(tab: 'buy' | 'sell') {
  if (activeTab.value === tab) return;
  activeTab.value = tab;
  loadList(true);
}
function resetFilter() {
  paymentTypeCode.value = '';
  amountFilter.value = '';
  // 交易对必须始终有值：重置时回到第一个可用交易对
  const first = symbols.value[0];
  if (first?.fiatCode && first?.currencyCode) {
    fiatCode.value = first.fiatCode;
    assetCode.value = first.currencyCode;
    pairValue.value = `${first.currencyCode}|${first.fiatCode}`;
  }
  loadList(true);
}
function onPairChange(value: unknown) {
  const raw = String(value ?? '');
  if (raw.includes('|')) {
    const [asset, fiat] = raw.split('|');
    assetCode.value = asset;
    fiatCode.value = fiat;
  } else {
    // 交易对不允许为空，回退到当前值
    pairValue.value = assetCode.value && fiatCode.value ? `${assetCode.value}|${fiatCode.value}` : '';
    return;
  }
  loadList(true);
}
function goPublish() { router.push({ name: 'c2cPreOrderPublish' }); }
function onPageChange(pageInfo: { current: number }) { pageNum.value = pageInfo.current; loadList(); }
function goCreate(row: any) {
  if (!userStore.isLoggedIn) { router.push({ path: '/login', query: { redirect: encodeURIComponent(`/orderCreate?id=${row.id}`) } }); return; }
  router.push({ name: 'c2cOrderCreate', query: { id: row.id } });
}

async function loadList(reset = false) {
  if (reset) { pageNum.value = 1; list.value = []; }
  loading.value = true;
  try {
    const orderType = activeTab.value === 'buy' ? 'sell' : 'buy';
    const amount = Number(amountFilter.value);
    const res = await apiData(c2cApi.findTradablePreOrderByPage({
      pageNum: pageNum.value, pageSize: pageSize.value, orderType,
      ...(fiatCode.value ? { fiatCode: fiatCode.value } : {}),
      ...(assetCode.value ? { assetCode: assetCode.value } : {}),
      ...(paymentTypeCode.value ? { paymentAccountTypeCode: paymentTypeCode.value } : {}),
      ...(amountFilter.value && Number.isFinite(amount) && amount > 0 ? { expectedFiatAmount: amount } : {}),
    }));
    list.value = res?.content || [];
    total.value = res?.total ?? 0;
  } finally { loading.value = false; }
}

onMounted(async () => {
  const [paymentTypes, symbolList, fiatList] = await Promise.all([
    loadPaymentAccountTypes(),
    apiData(c2cApi.findAllEnabledSymbol()),
    apiData(commonApi.findAllC2cFiat()),
  ]).catch(() => [[], [], []] as any);
  types.value = paymentTypes || [];
  symbols.value = symbolList || [];
  fiats.value = fiatList || [];
  // 默认选中第一个可用交易对，避免进页空筛选
  if (!pairValue.value && symbols.value.length) {
    const fiat = symbols.value[0].fiatCode;
    const asset = symbols.value[0].currencyCode;
    if (fiat && asset) {
      fiatCode.value = fiat;
      assetCode.value = asset;
      pairValue.value = `${asset}|${fiat}`;
    }
  }
  await loadList(true);
});
</script>

<style scoped>
.c2c-hall {
  /* 宽度与内边距由 .pc-page-shell 统一提供 */
}

/* ── 风险提示（细条） ── */
.hall-disclaimer {
  margin-bottom: var(--pc-space-md);
}
.hall-disclaimer__head {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 4px 0;
  color: var(--pc-text-dim);
  font-size: var(--pc-font-xs);
  cursor: pointer;
  transition: color var(--pc-transition-fast);
}
.hall-disclaimer__head:hover {
  color: var(--pc-text-secondary);
}
.hall-disclaimer__icon {
  color: var(--pc-gold);
  font-size: 14px;
}
.hall-disclaimer__caret {
  margin-left: auto;
  font-size: 12px;
}
.hall-disclaimer__body {
  padding: var(--pc-space-sm) var(--pc-space-md);
  margin-top: 6px;
  background: var(--pc-gold-soft);
  border: 1px solid var(--pc-border-gold);
  border-radius: var(--pc-radius-md);
  color: var(--pc-text-muted);
  font-size: var(--pc-font-xs);
  line-height: 1.7;
}

/* ── 方向切换（筛选工具条内） ── */
.hall-dir-tabs {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 3px;
  background: var(--pc-surface);
  border: 1px solid var(--pc-border);
  border-radius: var(--pc-radius-md);
}
.hall-dir-tab {
  height: 26px;
  padding: 0 16px;
  border: none;
  border-radius: var(--pc-radius-sm);
  background: transparent;
  color: var(--pc-text-muted);
  font-size: var(--pc-font-sm);
  font-weight: 600;
  white-space: nowrap;
  cursor: pointer;
  transition: background var(--pc-transition-fast), color var(--pc-transition-fast);
}
.hall-dir-tab:hover { color: var(--pc-text-secondary); }
.hall-dir-tab--buy.is-active { background: var(--pc-up-soft); color: var(--pc-up); }
.hall-dir-tab--sell.is-active { background: var(--pc-down-soft); color: var(--pc-down); }

/* ── 主面板 ── */
.hall-content {
  background: var(--pc-surface);
  border: 1px solid var(--pc-border);
  border-radius: var(--pc-radius-lg);
  overflow-x: auto;
}
.hall-inner {
  min-width: 960px;
}
/* ── 筛选工具条 ── */
.hall-filter {
  display: flex;
  align-items: center;
  gap: var(--pc-space-sm);
  flex-wrap: wrap;
  padding: var(--pc-space-sm) var(--pc-space-lg);
  background: var(--pc-gradient-surface);
  border-bottom: 1px solid var(--pc-border);
}
.filter-select { width: 132px; }
.filter-select--pair { width: 168px; }
.filter-input { width: 148px; height: 32px; }
.filter-input__fiat {
  color: var(--pc-text-muted);
  font-size: var(--pc-font-xs);
}
.filter-reset {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  height: 32px;
  padding: 0 10px;
  border: 1px solid var(--pc-border);
  border-radius: var(--pc-radius-sm);
  background: transparent;
  color: var(--pc-text-muted);
  font-size: var(--pc-font-sm);
  white-space: nowrap;
  cursor: pointer;
  transition: border-color var(--pc-transition-fast), color var(--pc-transition-fast);
}
.filter-reset:hover {
  border-color: var(--pc-border-gold);
  color: var(--pc-gold);
}

/* ── 表头 / 行 ── */
.hall-thead,
.hall-row {
  display: grid;
  grid-template-columns: 220px 150px 190px 170px minmax(140px, 1fr) 140px;
  align-items: center;
  padding-left: var(--pc-space-lg);
  padding-right: var(--pc-space-lg);
}
.hall-thead {
  min-height: 40px;
  padding-top: 8px;
  padding-bottom: 8px;
  background: var(--pc-surface-2);
  border-bottom: 1px solid var(--pc-border);
  font-size: var(--pc-font-xs);
  color: var(--pc-text-dim);
  text-transform: uppercase;
  letter-spacing: 0.04em;
  font-weight: 600;
}
.hall-thead > span:not(:first-child) {
  text-align: right;
}
.hall-row {
  position: relative;
  min-height: 76px;
  padding-top: 12px;
  padding-bottom: 12px;
  border-bottom: 1px solid var(--pc-border-light);
  transition: background var(--pc-transition-fast);
}
.hall-row.buy { --row-accent: var(--pc-up); }
.hall-row.sell { --row-accent: var(--pc-down); }
.hall-row::before {
  content: '';
  position: absolute;
  left: 0;
  top: 0;
  bottom: 0;
  width: 2px;
  background: var(--row-accent);
  opacity: 0;
  transition: opacity var(--pc-transition-fast);
}
.hall-row:hover {
  background: var(--pc-surface-hover);
}
.hall-row:hover::before {
  opacity: 1;
}

/* 商家 */
.col-trader {
  display: flex;
  align-items: center;
  gap: 10px;
}
.trader-avatar {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  width: 38px;
  height: 38px;
  border: 1px solid var(--pc-border-gold);
  border-radius: var(--pc-radius-md);
  background: var(--pc-gold-soft);
  color: var(--pc-gold);
  font-size: var(--pc-font-md);
  font-weight: 600;
}
.trader-avatar__dot {
  position: absolute;
  right: -3px;
  bottom: -3px;
  width: 8px;
  height: 8px;
  border: 2px solid var(--pc-surface);
  border-radius: var(--pc-radius-full);
  background: var(--pc-up);
}
.trader-info {
  display: flex;
  flex-direction: column;
  gap: 4px;
  min-width: 0;
}
.trader-name {
  color: var(--pc-text-bright);
  font-weight: 600;
  font-size: var(--pc-font-sm);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.trader-meta {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: var(--pc-font-xs);
  color: var(--pc-text-dim);
}
.premium-tag {
  padding: 1px 6px;
  border-radius: var(--pc-radius-full);
  font-size: 10px;
  font-variant-numeric: tabular-nums;
  white-space: nowrap;
}
.premium-tag.is-up {
  color: var(--pc-up);
  background: var(--pc-up-soft);
}
.premium-tag.is-down {
  color: var(--pc-down);
  background: var(--pc-down-soft);
}

/* 单价 */
.col-price {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 3px;
}
.price-value {
  font-size: 20px;
  font-weight: 700;
  font-variant-numeric: tabular-nums;
  color: var(--pc-text-bright);
  letter-spacing: -0.01em;
}
.hall-row.buy .price-value { color: var(--pc-up); }
.hall-row.sell .price-value { color: var(--pc-down); }

/* 骨架屏 */
.hall-skeleton {
  display: flex;
  flex-direction: column;
  gap: 1px;
}
.hall-skeleton__row {
  height: 76px;
  margin: 0 var(--pc-space-lg);
  border-bottom: 1px solid var(--pc-border-light);
  background: linear-gradient(90deg, transparent, var(--pc-surface-2), transparent);
  background-size: 200% 100%;
  animation: hall-shimmer 1.3s ease-in-out infinite;
}
@keyframes hall-shimmer {
  0% { background-position: 200% 0; }
  100% { background-position: -200% 0; }
}

/* 限额 */
.col-limit {
  display: flex;
  justify-content: flex-end;
}
.limit-value {
  color: var(--pc-text-secondary);
  font-variant-numeric: tabular-nums;
  font-size: var(--pc-font-sm);
}
.limit-unit {
  margin-left: 4px;
  color: var(--pc-text-dim);
  font-size: var(--pc-font-xs);
}

/* 可用 */
.col-available {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 6px;
}
.available-value {
  color: var(--pc-text-bright);
  font-variant-numeric: tabular-nums;
  font-size: var(--pc-font-sm);
  font-weight: 600;
}
.available-unit {
  color: var(--pc-text-dim);
  font-size: var(--pc-font-xs);
}

/* 支付方式 */
.col-payment {
  display: flex;
  justify-content: flex-end;
}
.payment-tags {
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
  justify-content: flex-end;
}
.payment-tag,
.payment-more {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 3px 7px;
  border: 1px solid var(--pc-border-light);
  border-radius: var(--pc-radius-sm);
  background: var(--pc-surface-3);
  font-size: var(--pc-font-xs);
  color: var(--pc-text-muted);
  white-space: nowrap;
}
.payment-more {
  color: var(--pc-text-dim);
}

/* 操作 */
.col-action {
  display: flex;
  justify-content: flex-end;
}
.hall-action-btn {
  min-width: 96px;
  height: 34px;
  font-weight: 600;
}

/* ── 状态 ── */
.hall-empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: var(--pc-space-2xl) var(--pc-space-lg);
  text-align: center;
}
.hall-empty__icon {
  font-size: 40px;
  color: var(--pc-text-dim);
  opacity: 0.4;
}
.hall-empty__title {
  margin: var(--pc-space-md) 0 4px;
  color: var(--pc-text-secondary);
  font-size: var(--pc-font-md);
}
.hall-empty__desc {
  margin: 0 0 var(--pc-space-md);
  color: var(--pc-text-dim);
  font-size: var(--pc-font-sm);
}
.hall-pagination {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: var(--pc-space-md);
  padding: var(--pc-space-sm) var(--pc-space-lg);
  border-top: 1px solid var(--pc-border);
}
</style>

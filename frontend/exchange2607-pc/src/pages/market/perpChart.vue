<template>
  <div class="chart-page">
    <div class="chart-head">
      <div class="chart-head__left">
        <t-button variant="text" @click="router.back()"><t-icon name="chevron-left" /></t-button>
        <div>
          <div class="symbol">{{ formatSymbol(symbolCode) }}</div>
          <div class="price" :class="priceClass">{{ formatPrice(symbol?.closePrice) }} <span class="chg">{{ chgText }}</span></div>
        </div>
      </div>
      <div class="chart-head__right">
        <div><span class="label">{{ t('common.high') }}</span> {{ formatPrice(symbol?.highestPrice) }}</div>
        <div><span class="label">{{ t('common.low') }}</span> {{ formatPrice(symbol?.lowestPrice) }}</div>
      </div>
    </div>

    <div class="period-bar">
      <button v-for="p in periods" :key="p" :class="['period', { active: period === p }]" @click="period = p">{{ pLabel(p) }}</button>
    </div>

    <div class="chart-wrap">
      <KLineChart :symbol="symbolCode" :period="period" :price-scale="priceScale" biz-type="contract" :theme="theme" />
    </div>

    <div class="orderbook">
      <div class="orderbook__side">
        <div class="side-title">{{ t('perpTrade.bookPriceCol') }} / {{ t('perpTrade.bookAmountCol') }}</div>
        <div v-for="(row, i) in asks" :key="`a-${i}`" class="book-row ask">
          <div class="depth" :style="{ width: `${depthWidth(row[1])}%` }"></div>
          <span class="price">{{ row[0] }}</span><span class="size">{{ formatSize(row[1]) }}</span>
        </div>
      </div>
      <div class="orderbook__side">
        <div class="side-title">{{ t('perpTrade.bookPriceCol') }} / {{ t('perpTrade.bookAmountCol') }}</div>
        <div v-for="(row, i) in bids" :key="`b-${i}`" class="book-row bid">
          <div class="depth" :style="{ width: `${depthWidth(row[1])}%` }"></div>
          <span class="price">{{ row[0] }}</span><span class="size">{{ formatSize(row[1]) }}</span>
        </div>
      </div>
    </div>
    <div class="ratio-bar"><div class="buy" :style="{ width: `${buyRatio}%` }"></div><div class="sell" :style="{ width: `${100 - buyRatio}%` }"></div></div>
  </div>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { useI18n } from 'vue-i18n';

import { apiData } from '@/api/http';
import { perpetualApi, klineApi } from '@/api/modules';
import KLineChart from '@/components/KLineChart/index.vue';
import { useAppTheme } from '@/composables/useAppTheme';
import { useSymbolStore } from '@/composables/useSymbolStore';

const { t } = useI18n();
const route = useRoute();
const router = useRouter();
const symbolStore = useSymbolStore();
const symbolCode = ref(String(route.query.symbolCode || ''));
const symbol = ref<any>(null);
const period = ref('1H');
const asks = ref<string[][]>([]);
const bids = ref<string[][]>([]);
const buyRatio = ref(50);
const priceScale = ref(2);
const amountScale = ref(4);
const { theme } = useAppTheme();
const periods = ['1m', '15m', '1H', '4H', '1D'];
let priceTimer: ReturnType<typeof setInterval> | null = null;
let bookTimer: ReturnType<typeof setInterval> | null = null;

function formatSymbol(code: string) { return code.replace(/-/g, '/'); }
function formatPrice(value?: string) {
  if (!value) return '--';
  return Number(value).toLocaleString('en-US', { minimumFractionDigits: priceScale.value, maximumFractionDigits: priceScale.value });
}
function formatSize(value: string) {
  const v = Number(value);
  if (v >= 1e6) return `${(v / 1e6).toFixed(2)}M`;
  if (v >= 1e3) return `${(v / 1e3).toFixed(2)}K`;
  return v.toFixed(amountScale.value);
}
function pLabel(p: string) {
  const keys: Record<string, string> = { '1m': 'perpChart.period1m', '15m': 'perpChart.period15m', '1H': 'perpChart.period1H', '4H': 'perpChart.period4H', '1D': 'perpChart.period1D' };
  return t(keys[p]);
}
const chgText = computed(() => {
  const v = parseFloat(symbol.value?.chg || '0') || 0;
  return `${v >= 0 ? '+' : ''}${v.toFixed(2)}%`;
});
const priceClass = computed(() => {
  const v = parseFloat(symbol.value?.chg || '0') || 0;
  return v > 0 ? 'up' : v < 0 ? 'down' : '';
});
const maxSize = computed(() => Math.max(1, ...asks.value.map((r) => Number(r[1]) || 0), ...bids.value.map((r) => Number(r[1]) || 0)));
function depthWidth(size: string) { return (Number(size) / maxSize.value) * 100; }

async function loadSymbol() {
  const list = await apiData(perpetualApi.findEnableSymbols());
  symbol.value = (list || []).find((s: any) => s.symbolCode === symbolCode.value) || null;
  if (symbol.value) {
    priceScale.value = symbol.value.priceScale ?? 2;
    amountScale.value = symbol.value.amountScale ?? 4;
  }
}

async function loadBook() {
  try {
    const raw = await apiData(klineApi.findOrderBook(symbolCode.value, 'contract'));
    const data = typeof raw === 'string' ? JSON.parse(raw) : raw;
    asks.value = (data?.asks || []).slice(0, 10).map((a: string[]) => [a[0], a[1]]);
    bids.value = (data?.bids || []).slice(0, 10).map((a: string[]) => [a[0], a[1]]);
    const buy = bids.value.reduce((s, r) => s + (Number(r[1]) || 0), 0);
    const sell = asks.value.reduce((s, r) => s + (Number(r[1]) || 0), 0);
    buyRatio.value = buy + sell > 0 ? Math.round((buy / (buy + sell)) * 100) : 50;
  } catch { /* 静默 */ }
}

onMounted(async () => {
  if (!symbolCode.value) {
    await symbolStore.loadPerpSymbols();
    symbolCode.value = symbolStore.getDefaultPerp();
    if (!symbolCode.value) { router.replace({ name: 'markets' }); return; }
    router.replace({ query: { ...route.query, symbolCode: symbolCode.value } });
  }
  await loadSymbol();
  await loadBook();
  priceTimer = setInterval(loadSymbol, 3000);
  bookTimer = setInterval(loadBook, 2000);
});

onBeforeUnmount(() => {
  if (priceTimer) clearInterval(priceTimer);
  if (bookTimer) clearInterval(bookTimer);
});
</script>

<style scoped>
.chart-page { max-width: var(--pc-container-width); margin: 0 auto; }
.chart-head { display: flex; align-items: center; justify-content: space-between; margin-bottom: 12px; }
.chart-head__left { display: flex; align-items: center; gap: 12px; }
.symbol { font-size: 18px; font-weight: 700; color: var(--pc-text); }
.price { font-size: 15px; margin-top: 4px; }
.price .chg { margin-left: 8px; font-size: 13px; }
.chart-head__right { display: flex; gap: 20px; font-size: 12px; color: var(--pc-text); }
.label { color: var(--pc-text-dim); }
.up { color: var(--pc-up); }
.down { color: var(--pc-down); }
.period-bar { display: flex; gap: 6px; margin-bottom: 8px; }
.period { border: none; background: var(--pc-surface); color: var(--pc-text-muted); padding: 6px 12px; border-radius: 6px; cursor: pointer; font-size: 12px; }
.period.active { color: var(--pc-gold); background: rgba(var(--pc-gold-rgb),.12); }
.chart-wrap { height: 420px; background: var(--pc-surface); border: 1px solid var(--pc-border); border-radius: 8px; padding: 8px; }
.orderbook { display: grid; grid-template-columns: 1fr 1fr; gap: 16px; margin-top: 16px; }
.orderbook__side { background: var(--pc-surface); border: 1px solid var(--pc-border); border-radius: 8px; padding: 12px; }
.side-title { font-size: 11px; color: var(--pc-text-dim); margin-bottom: 8px; }
.book-row { position: relative; display: flex; justify-content: space-between; padding: 5px 6px; font-size: 12px; }
.depth { position: absolute; top: 0; right: 0; bottom: 0; opacity: .15; transition: width .2s; }
.ask .depth { background: var(--pc-down); }
.bid .depth { background: var(--pc-up); }
.book-row span { position: relative; }
.ask .price { color: var(--pc-down); }
.bid .price { color: var(--pc-up); }
.size { color: var(--pc-text-muted); }
.ratio-bar { display: flex; height: 6px; margin-top: 12px; border-radius: 3px; overflow: hidden; }
.ratio-bar .buy { background: var(--pc-up); }
.ratio-bar .sell { background: var(--pc-down); }
</style>

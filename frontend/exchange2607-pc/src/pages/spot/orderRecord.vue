<template>
  <div class="pc-record-page">
    <PageHeader :title="t('spot.orderRecordTitle')" :description="t('spot.spotOrderRecordDesc')">
      <template #actions>
        <t-button theme="primary" @click="router.push({ name: 'spotTrade' })">
          <template #icon><t-icon name="swap" /></template>
          {{ t('spot.title') }}
        </t-button>
      </template>
    </PageHeader>

    <!-- Tab 切换 -->
    <t-radio-group v-model="tab" variant="default-filled" class="record-tabs">
      <t-radio-button value="current">{{ t('spot.allOrders') }}</t-radio-button>
      <t-radio-button value="history">{{ t('spot.history') }}</t-radio-button>
    </t-radio-group>

    <!-- 筛选栏 -->
    <div class="record-filters">
      <div class="filter-group">
        <span class="filter-label">{{ t('spot.symbolLabel') }}</span>
        <t-select v-model="symbolCode" :options="symbolOptions" :placeholder="t('spot.allSymbols')" clearable class="filter-select" />
      </div>
      <div class="filter-group">
        <span class="filter-label">{{ t('spot.entrustType') }}</span>
        <t-select v-model="orderType" :options="orderTypeOptions" class="filter-select" />
      </div>
      <div class="filter-group">
        <span class="filter-label">{{ t('spot.side') }}</span>
        <t-select v-model="side" :options="sideOptions" :placeholder="t('spot.allSides')" clearable class="filter-select" />
      </div>
    </div>

    <!-- 表格 -->
    <div class="record-table-wrap">
      <DataState :error="error" min-height="0" @retry="loadList(true)">
        <t-table
          :data="list"
          :columns="columns"
          row-key="id"
          table-layout="auto"
          :loading="loading"
          :empty="t('spot.noOrders')"
          :pagination="{ pageSize, total, current: pageNum }"
          :row-class-name="rowClassName"
          class="record-table"
          @page-change="onPageChange"
          @row-click="onRowClick"
        >
          <template #side="{ row }">
            <t-tag size="small" :theme="row.side === 'buy' ? 'success' : 'danger'" variant="light">{{ dictText('spotOrderSide', row.side) }}</t-tag>
          </template>
          <template #symbol="{ row }">
            <span class="symbol-cell">{{ formatSymbol(row.symbolCode) }}</span>
          </template>
          <template #status="{ row }">
            <t-tag size="small" :theme="statusTheme(row)" variant="light">{{ statusText(row) }}</t-tag>
          </template>
          <template #entrustType="{ row }">{{ row.entrustType === 'market' ? t('spot.market') : t('spot.limit') }}</template>
          <template #price="{ row }">{{ row.entrustType === 'market' ? t('spot.market') : formatPrice(row.price) }}</template>
          <template #execPrice="{ row }">{{ row.execType === 'market' ? t('spot.market') : formatPrice(row.price) }}</template>
          <template #triggerPrice="{ row }">{{ formatPrice(row.triggerPrice) }}</template>
          <template #triggerTime="{ row }">{{ row.triggerTime || '—' }}</template>
          <template #dealPrice="{ row }">{{ formatPrice(row.dealPrice) }}</template>
          <template #amount="{ row }"><span class="num-cell">{{ formatNum(row.amount) }}</span></template>
          <template #dealAmount="{ row }"><span class="num-cell">{{ formatNum(row.dealAmount) }}</span></template>
          <template #dealTotal="{ row }"><span class="num-cell num-gold">{{ formatNum(row.dealTotal) }}</span></template>
          <template #action="{ row }">
            <t-button size="small" variant="text" theme="danger" @click.stop="cancel(row)">
              {{ t('spot.cancel') }}
            </t-button>
          </template>
        </t-table>
      </DataState>
    </div>

    <SpotOrderDetailDialog v-model:visible="detailVisible" :order-id="detailOrderId" />
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue';
import { useRouter } from 'vue-router';
import { useI18n } from 'vue-i18n';
import { MessagePlugin } from 'tdesign-vue-next';
import type { PrimaryTableCol } from 'tdesign-vue-next';

import { apiData } from '@/api/http';
import { spotApi, spotPlanOrderApi, spotSymbolApi } from '@/api/modules';
import { useUserStore } from '@/store';
import PageHeader from '@/components/PageHeader.vue';
import DataState from '@/components/DataState.vue';
import SpotOrderDetailDialog from '@/components/spot/SpotOrderDetailDialog.vue';
import { formatNum } from '@/utils/format';

const { t } = useI18n();
const router = useRouter();
const userStore = useUserStore();

const tab = ref<'current' | 'history'>('current');
const orderType = ref<'limit' | 'plan'>('limit');
const symbolCode = ref<string>('');
const side = ref<string>('');
const list = ref<any[]>([]);
const symbols = ref<any[]>([]);
const pageNum = ref(1);
const pageSize = ref(15);
const total = ref(0);
const loading = ref(false);
const error = ref(false);
const detailVisible = ref(false);
const detailOrderId = ref<string>('');

const symbolOptions = computed(() => symbols.value.map((s) => ({ label: s.symbolCode, value: s.symbolCode })));
const orderTypeOptions = computed(() => [
  { label: t('spot.limitMarket'), value: 'limit' },
  { label: t('spot.plan'), value: 'plan' },
]);
const sideOptions = computed(() => [
  { label: t('spot.buy'), value: 'buy' },
  { label: t('spot.sell'), value: 'sell' },
]);

const columns = computed<PrimaryTableCol[]>(() => {
  const isHistory = tab.value === 'history';
  const base: PrimaryTableCol[] = [
    { colKey: 'side', title: t('spot.side'), cell: 'side' },
    { colKey: 'symbolCode', title: t('spot.symbolLabel'), cell: 'symbol' },
  ];
  // 全部委托中的委托均为「委托中」，状态仅在历史记录展示
  if (isHistory) {
    base.push({ colKey: 'status', title: t('common.status'), cell: 'status' });
  }
  if (orderType.value === 'plan') {
    return [
      ...base,
      { colKey: 'triggerPrice', title: t('spot.triggerPrice'), cell: 'triggerPrice' },
      { colKey: 'execPrice', title: t('spot.entrustPrice'), cell: 'execPrice' },
      { colKey: 'amount', title: t('spot.entrustAmount'), cell: 'amount' },
      // 全部委托中的计划单尚未触发，没有触发时间，仅历史记录展示
      ...(isHistory ? [{ colKey: 'triggerTime', title: t('spot.triggerTime') }] : []),
      { colKey: 'createTime', title: t('common.time') },
      // 历史记录不可撤销，不展示操作列
      ...(!isHistory ? [{ colKey: 'action', title: '', cell: 'action', minWidth: 90, align: 'right' as const }] : []),
    ];
  }
  // 全部委托只展示委托价/委托量，成交价、成交量、成交额仅历史记录有值
  if (!isHistory) {
    return [
      ...base,
      { colKey: 'entrustType', title: t('spot.entrustType'), cell: 'entrustType' },
      { colKey: 'price', title: t('spot.entrustPrice'), cell: 'price' },
      { colKey: 'amount', title: t('spot.entrustAmount'), cell: 'amount' },
      { colKey: 'createTime', title: t('common.time') },
      { colKey: 'action', title: '', cell: 'action', minWidth: 90, align: 'right' as const },
    ];
  }
  return [
    ...base,
    { colKey: 'price', title: t('spot.entrustPrice'), cell: 'price' },
    { colKey: 'dealPrice', title: t('spot.dealPrice'), cell: 'dealPrice' },
    { colKey: 'amount', title: t('spot.entrustAmount'), cell: 'amount' },
    { colKey: 'dealAmount', title: t('spot.dealAmount'), cell: 'dealAmount' },
    { colKey: 'dealTotal', title: t('spot.dealTotal'), cell: 'dealTotal' },
    { colKey: 'createTime', title: t('common.time') },
  ];
});

function formatSymbol(code: string) { return (code || '').replace(/-/g, '/'); }
function formatPrice(value?: string | number) { return formatNum(value); }
function dictText(dict: string, code: string) { return t(`dictItem.${dict}.${code}`); }
function statusText(row: any) {
  const dict = orderType.value === 'plan' ? 'spotPlanOrderStatus' : 'spotOrderStatus';
  return dictText(dict, String(row.status ?? ''));
}
function statusTheme(row: any) {
  const s = String(row.status ?? '');
  if (s === '1') return 'success';
  if (s === '2' || s === '3') return 'default';
  return 'warning';
}
function canOpenDetail(row: any) {
  return tab.value === 'history' && orderType.value === 'limit' && String(row.status) === '1';
}
/** 仅可进入详情的订单显示可点击手型（历史记录 + 已成交） */
function rowClassName({ row }: { row: any }) {
  return canOpenDetail(row) ? 'row-clickable' : '';
}
function onRowClick({ row }: { row: any }) {
  if (!canOpenDetail(row)) return;
  detailOrderId.value = String(row.id);
  detailVisible.value = true;
}
function onPageChange(pageInfo: { current: number }) { pageNum.value = pageInfo.current; loadList(); }

async function loadList(reset = false) {
  if (!userStore.isLoggedIn) return;
  if (reset) { pageNum.value = 1; list.value = []; }
  loading.value = true;
  error.value = false;
  try {
    const status = tab.value === 'current'
      ? '0'
      : (orderType.value === 'plan' ? '1,2,3' : '1,2');
    const params: Record<string, unknown> = {
      pageNum: pageNum.value,
      pageSize: pageSize.value,
      status,
      ...(symbolCode.value ? { symbolCode: symbolCode.value } : {}),
      ...(side.value ? { side: side.value } : {}),
    };
    const api = orderType.value === 'plan' ? spotPlanOrderApi.findMyOrderByPage : spotApi.findMyOrderByPage;
    const res = await apiData(api(params));
    list.value = res?.content || [];
    total.value = res?.total ?? 0;
  } catch {
    error.value = true;
    list.value = [];
    total.value = 0;
  } finally {
    loading.value = false;
  }
}

async function cancel(row: any) {
  if (orderType.value === 'plan') await apiData(spotPlanOrderApi.cancel(row.id));
  else await apiData(spotApi.cancelOrder(row.id));
  MessagePlugin.success(t('spot.cancelSuccess'));
  await loadList(true);
}

watch([tab, orderType, symbolCode, side], () => loadList(true));

onMounted(async () => {
  symbols.value = await apiData(spotSymbolApi.findEnableSymbol()) || [];
  await loadList(true);
});
</script>

<style scoped>
.record-tabs { margin-bottom: var(--pc-space-md); }

/* ── 筛选栏 ── */
.record-filters {
  display: flex; gap: var(--pc-space-lg); align-items: center;
  margin-bottom: var(--pc-space-md);
  padding: var(--pc-space-md) var(--pc-space-lg);
  background: var(--pc-surface);
  border: 1px solid var(--pc-border);
  border-radius: var(--pc-radius-md);
  flex-wrap: wrap;
}
.filter-group { display: flex; align-items: center; gap: 8px; }
.filter-label {
  font-size: var(--pc-font-sm); color: var(--pc-text-muted);
  white-space: nowrap;
}
.filter-select { width: 160px; }

/* ── 表格 ── */
.record-table-wrap {
  background: var(--pc-surface);
  border: 1px solid var(--pc-border);
  border-radius: var(--pc-radius-md);
  overflow: hidden;
}
.record-table { --td-bg-color-container: transparent; }

:deep(.row-clickable) { cursor: pointer; }

.side-tag {
  display: inline-block; padding: 2px 10px;
  border-radius: var(--pc-radius-xs);
  font-size: var(--pc-font-xs); font-weight: 700;
}
.side-tag.buy { background: var(--pc-up-soft); color: var(--pc-up); }
.side-tag.sell { background: var(--pc-down-soft); color: var(--pc-down); }

.symbol-cell { font-weight: 600; color: var(--pc-text-bright); font-variant-numeric: tabular-nums; }

.num-cell { font-variant-numeric: tabular-nums; color: var(--pc-text-secondary); }
.num-gold { color: var(--pc-gold); }

</style>

<template>
  <div class="pc-record-page">
    <PageHeader :title="t('perpOrderRecord.title')">
      <template #actions>
        <t-button theme="primary" @click="router.push({ name: 'perpTrade' })">
          <template #icon><t-icon name="chart-line" /></template>
          {{ t('perpOrderRecord.trade') }}
        </t-button>
      </template>
    </PageHeader>

    <t-tabs v-model="tab" class="tabs">
      <t-tab-panel value="current" :label="t('perpOrderRecord.tabCurrent')" />
      <t-tab-panel value="history" :label="t('perpOrderRecord.tabHistory')" />
      <t-tab-panel value="closed" :label="t('perpOrderRecord.tabClosed')" />
      <t-tab-panel value="funding" :label="t('perpOrderRecord.tabFunding')" />
    </t-tabs>

    <div class="filters">
      <t-select v-model="symbolFilter" :options="symbolOptions" :placeholder="t('perpOrderRecord.selectSymbol')" clearable style="width: 160px" @change="refresh" />
      <template v-if="(tab === 'current' || tab === 'history')">
        <t-select v-model="subTab" :options="subOptions" style="width: 150px" @change="refresh" />
      </template>
      <template v-if="tab === 'funding'">
        <t-select v-model="fundingType" :options="fundingOptions" :placeholder="t('perpOrderRecord.selectChangeType')" clearable style="width: 180px" @change="refresh" />
      </template>
      <DateRangeFilter v-if="tab === 'closed' || tab === 'funding'" v-model="dateRange" :default-quick="30" @change="refresh" />
    </div>

    <DataState :error="error" @retry="loadList" min-height="0">
      <t-table
        :data="records"
        :columns="columns"
        row-key="id"
        table-layout="auto"
        :loading="loading"
        :empty="emptyText"
        :pagination="tab === 'current' ? undefined : { pageSize, total, current: pageNum }"
        :row-class-name="rowClassName"
        @page-change="onPageChange"
        @row-click="onRowClick"
      >
        <template #symbol="{ row }"><span class="link" @click="goTrade(row.symbolCode)">{{ symbolText(row.symbolCode) }}</span></template>
        <template #direction="{ row }"><t-tag size="small" :theme="row.direction === 'long' ? 'success' : 'danger'" variant="outline">{{ directionText(row) }}</t-tag></template>
        <template #entrustType="{ row }"><t-tag size="small" variant="outline">{{ dictText('perpetualEntrustType', row.entrustType, row.entrustTypeName || '') }}</t-tag></template>
        <template #source="{ row }"><t-tag size="small" variant="outline">{{ dictText('perpetualPlanSource', row.source, row.sourceName || '') }}</t-tag></template>
        <template #price="{ row }">{{ isPlanRow(row) && (row.source === 'tp' || row.source === 'sl') ? t('perpTrade.tpslMarket') : fmt(row.price ?? row.avgPrice) }}</template>
        <template #trigger="{ row }"><span v-if="row.triggerPrice != null">{{ row.triggerType === 'ge' ? '≥' : '≤' }} {{ fmt(row.triggerPrice) }}</span><span v-else>—</span></template>
        <template #size="{ row }">{{ fmt(row.filledSize ?? row.size) }} / {{ fmt(row.size) }}</template>
        <template #planSize="{ row }">{{ fmt(row.size) }}</template>
        <template #positionSize="{ row }">{{ fmt(row.size) }} {{ baseCode(row.symbolCode) }}</template>
        <template #avgPrice="{ row }">{{ fmt(row.avgPrice) }}</template>
        <template #status="{ row }">{{ dictText(row.source ? 'perpetualPlanOrderStatus' : 'perpetualOrderStatus', row.status, row.statusName || '') }}</template>
        <template #pnl="{ row }"><span :class="pnlClass(row.pnl ?? row.realizedPnl)">{{ signed(row.pnl ?? row.realizedPnl) }}{{ tab === 'closed' ? ' USDT' : '' }}</span></template>
        <template #change="{ row }"><span :class="pnlClass(row.balanceChange)">{{ signed(row.balanceChange) }}</span></template>
        <template #action="{ row }">
          <span class="actions">
            <template v-if="tab === 'current'">
              <t-button v-if="!isPlanRow(row) && row.entrustType === 'limit'" size="small" variant="text" theme="primary" @click="openModify(row)">{{ t('perpTrade.modifyOrder') }}</t-button>
              <t-button size="small" variant="text" theme="danger" @click="cancel(row)">{{ t('common.cancel') }}</t-button>
            </template>
            <t-button v-else-if="tab === 'history' && !isPlanRow(row)" size="small" variant="text" theme="primary" @click="openDetail(row)">{{ t('common.viewDetail') }}</t-button>
          </span>
        </template>
      </t-table>
    </DataState>

    <t-dialog v-model:visible="modifyVisible" :header="t('perpTrade.modifyOrder')" :on-confirm="submitModify" destroy-on-close>
      <div class="dialog-field"><label>{{ t('perpCommon.entrustPrice') }}</label><t-input v-model="modifyPrice" /></div>
      <div class="dialog-field"><label>{{ t('perpCommon.entrustSizeWithBase', { base: baseCode(modifySymbol) }) }}</label><t-input v-model="modifySize" /></div>
    </t-dialog>

    <PerpOrderDetailDialog v-model:visible="detailVisible" :order-id="detailOrderId" />
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue';
import { useRouter } from 'vue-router';
import { useI18n } from 'vue-i18n';
import { MessagePlugin } from 'tdesign-vue-next';
import type { PrimaryTableCol } from 'tdesign-vue-next';

import { apiData } from '@/api/http';
import { balanceLogApi, perpetualApi } from '@/api/modules';
import { lastNDays } from '@/utils/app';
import { useDictItemText } from '@/utils/dictItem';
import { formatBaseSymbol, formatSymbol } from '@/utils/symbol';
import { formatNum, formatSigned } from '@/utils/format';
import { useSymbolStore } from '@/composables/useSymbolStore';
import DataState from '@/components/DataState.vue';
import DateRangeFilter from '@/components/DateRangeFilter.vue';
import PageHeader from '@/components/PageHeader.vue';
import PerpOrderDetailDialog from '@/components/perp/PerpOrderDetailDialog.vue';

type Tab = 'current' | 'history' | 'closed' | 'funding';

const { t } = useI18n();
const router = useRouter();
const dictText = useDictItemText();
const symbolStore = useSymbolStore();

const tab = ref<Tab>('current');
const subTab = ref('limit');
const symbolFilter = ref<string>('');
const fundingType = ref<string>('');
const symbols = ref<any[]>([]);
const records = ref<any[]>([]);
const pageNum = ref(1);
const pageSize = ref(15);
const total = ref(0);
const loading = ref(false);
const error = ref(false);
const dateRange = ref<string[]>([]);
const modifyVisible = ref(false);
const detailVisible = ref(false);
const detailOrderId = ref('');
const modifyId = ref('');
const modifyPrice = ref('');
const modifySize = ref('');
const modifySymbol = ref('');

const symbolOptions = computed(() => symbols.value.map((s) => ({ label: formatSymbol(s.symbolCode), value: s.symbolCode })));
const subOptions = computed(() => tab.value === 'current'
  ? [
      { label: t('perpOrderRecord.entrustLimitMarket'), value: 'limit' },
      { label: t('perpTrade.tabPlan'), value: 'plan' },
      { label: t('perpTrade.tabTpsl'), value: 'tpsl' },
    ]
  : [
      { label: t('perpOrderRecord.historyTitleLimit'), value: 'limit' },
      { label: t('perpOrderRecord.historyTitleMarket'), value: 'market' },
      { label: t('perpOrderRecord.historyTitlePlan'), value: 'plan' },
      { label: t('perpOrderRecord.historyTitleTpsl'), value: 'tpsl' },
    ]);
const fundingOptions = computed(() => [
  { label: t('perpFunding.perpClose'), value: 'PERP_CLOSE' },
  { label: t('perpFunding.perpLiquidation'), value: 'PERP_LIQUIDATION' },
  { label: t('perpFunding.fundingFee'), value: 'FUNDING_FEE' },
  { label: t('perpFunding.perpFee'), value: 'PERP_FEE' },
]);
const emptyText = computed(() => {
  if (tab.value === 'current') return subTab.value === 'plan' ? t('perpOrderRecord.emptyPlan') : subTab.value === 'tpsl' ? t('perpOrderRecord.emptyTpsl') : t('perpOrderRecord.emptyPending');
  if (tab.value === 'history') return subTab.value === 'tpsl' ? t('perpOrderRecord.emptyTpsl') : t('perpOrderRecord.emptyHistory');
  if (tab.value === 'closed') return t('perpOrderRecord.emptyClosed');
  return t('perpOrderRecord.emptyFunding');
});
const isCurrent = computed(() => tab.value === 'current');
const isPlan = computed(() => subTab.value === 'plan' || subTab.value === 'tpsl');
const isFunding = computed(() => tab.value === 'funding');

const columns = computed<PrimaryTableCol[]>(() => {
  // 全页统一使用 table-layout="auto"，列宽由内容与容器自适应，不再写死
  if (isFunding.value) return [
    { colKey: 'assetCode', title: t('perpFunding.asset') },
    { colKey: 'changeTime', title: t('common.time') },
    { colKey: 'changeType', title: t('perpOrderRecord.fundingType'), cell: 'direction' },
    { colKey: 'symbolCode', title: t('perpOrderRecord.fundingContract'), cell: 'symbol' },
    { colKey: 'balanceChange', title: t('perpOrderRecord.fundingTotal'), cell: 'change' },
  ];
  if (tab.value === 'closed') return [
    { colKey: 'symbolCode', title: t('perpCommon.symbol'), cell: 'symbol' },
    { colKey: 'direction', title: t('perpCommon.direction'), cell: 'direction' },
    { colKey: 'leverage', title: t('perpCommon.leverage') },
    { colKey: 'realizedPnl', title: t('perpOrderDetail.fieldPnl'), cell: 'pnl' },
    { colKey: 'openPrice', title: t('perpCommon.openPrice') },
    { colKey: 'closePrice', title: t('perpCommon.closePrice') },
    { colKey: 'size', title: t('perpCommon.size'), cell: 'positionSize' },
    { colKey: 'openTime', title: t('perpOrderRecord.openTime') },
    { colKey: 'closeTime', title: t('perpOrderRecord.closeTime') },
  ];
  const base = [
    { colKey: 'symbolCode', title: t('perpCommon.symbol'), cell: 'symbol' },
    { colKey: 'createTime', title: t('common.time') },
    { colKey: 'direction', title: t('perpCommon.direction'), cell: 'direction' },
    { colKey: 'leverage', title: t('perpCommon.leverage') },
  ];
  if (isPlan.value) {
    const planCols: PrimaryTableCol[] = [
      ...base,
      { colKey: 'source', title: t('perpOrderRecord.source'), cell: 'source' },
      { colKey: 'price', title: t('perpCommon.entrustPrice'), cell: 'price' },
      { colKey: 'triggerPrice', title: t('perpCommon.triggerPrice'), cell: 'trigger' },
      { colKey: 'size', title: t('perpCommon.size'), cell: 'planSize' },
    ];
    if (isCurrent.value) {
      planCols.push({ colKey: 'action', title: '', cell: 'action' });
    } else {
      planCols.push({ colKey: 'status', title: t('perpCommon.status'), cell: 'status' });
    }
    return planCols;
  }
  return [
    ...base,
    { colKey: 'entrustType', title: t('perpCommon.entrustType'), cell: 'entrustType' },
    { colKey: 'price', title: t('perpCommon.entrustPrice'), cell: 'price' },
    { colKey: 'size', title: t('perpCommon.size'), cell: 'size' },
    ...(isCurrent.value
      ? []
      : [
          { colKey: 'avgPrice', title: t('perpOrderRecord.avgPrice'), cell: 'avgPrice' },
          { colKey: 'pnl', title: t('perpOrderDetail.fieldPnl'), cell: 'pnl' },
          { colKey: 'status', title: t('perpCommon.status'), cell: 'status' },
        ]),
    { colKey: 'action', title: '', cell: 'action' },
  ];
});

function symbolText(code?: string) { return formatSymbol(code || ''); }
function baseCode(code?: string) { return formatBaseSymbol(code || ''); }
function fmt(val?: number | string | null) { return formatNum(val); }
function signed(val?: number | null) { return formatSigned(val); }
function pnlClass(val?: number | null) { return val == null ? '' : val > 0 ? 'win' : val < 0 ? 'loss' : ''; }
function isPlanRow(row: any) { return !!row.source || !!row.triggerPrice; }
function directionText(row: any) {
  if (isFunding.value) return dictText('memberAssetChangeType', row.changeType, row.changeTypeName || '');
  if (tab.value === 'closed') return dictText('perpetualDirection', row.direction, row.directionName || '');
  return dictText('perpetualOrderDirection', `${row.type || ''}-${row.direction}`, row.orderDirectionName || '');
}
function goTrade(code?: string) {
  if (!code) return;
  symbolStore.requestPerp(code);
  router.push({ name: 'perpTrade', query: { symbolCode: code } });
}
function onPageChange(pageInfo: { current: number }) { pageNum.value = pageInfo.current; loadList(); }
function refresh() { pageNum.value = 1; loadList(); }

/** 历史委托-普通委托整行可点进详情（与 uniapp 卡片一致） */
function rowClassName({ row }: { row: any }) {
  return tab.value === 'history' && !isPlanRow(row) ? 'row-clickable' : '';
}
function onRowClick({ row }: { row: any }) {
  if (tab.value !== 'history' || isPlanRow(row)) return;
  openDetail(row);
}

function openDetail(row: any) {
  detailOrderId.value = String(row.id || '');
  detailVisible.value = true;
}


function timeParams() {
  if (dateRange.value?.length !== 2) return {};
  return { timeStart: `${dateRange.value[0]} 00:00:00`, timeEnd: `${dateRange.value[1]} 23:59:59` };
}
async function loadList() {
  loading.value = true;
  error.value = false;
  try {
    const symbolParam = symbolFilter.value ? { symbolCode: symbolFilter.value } : {};
    let res: any;
    if (tab.value === 'current') {
      if (isPlan.value) {
        res = await apiData(perpetualApi.findMyPendingPlanOrder({ ...symbolParam, source: subTab.value === 'tpsl' ? 'tp,sl' : 'plan' }));
        records.value = res || [];
      } else {
        res = await apiData(perpetualApi.findMyPendingOrder(symbolParam));
        records.value = res || [];
      }
      total.value = records.value.length;
    } else if (tab.value === 'history') {
      if (isPlan.value) {
        res = await apiData(perpetualApi.findMyHistoryPlanOrderByPage({ pageNum: pageNum.value, pageSize: pageSize.value, ...symbolParam, source: subTab.value === 'tpsl' ? 'tp,sl' : 'plan' }));
      } else {
        res = await apiData(perpetualApi.findMyHistoryOrderByPage({ pageNum: pageNum.value, pageSize: pageSize.value, ...symbolParam, entrustType: subTab.value }));
      }
      records.value = res?.content || [];
      total.value = res?.total ?? 0;
    } else if (tab.value === 'closed') {
      res = await apiData(perpetualApi.findMyClosedPositionByPage({ pageNum: pageNum.value, pageSize: pageSize.value, ...symbolParam, ...timeParams() }));
      records.value = res?.content || [];
      total.value = res?.total ?? 0;
    } else {
      res = await apiData(balanceLogApi.findByPage({
        pageNum: pageNum.value,
        pageSize: pageSize.value,
        accountType: 'FUTURES',
        changeType: fundingType.value || 'PERP_CLOSE,PERP_LIQUIDATION,FUNDING_FEE,PERP_FEE',
        ...symbolParam,
        ...timeParams(),
      }));
      records.value = res?.content || [];
      total.value = res?.total ?? 0;
    }
  } catch {
    error.value = true;
    records.value = [];
    total.value = 0;
  } finally {
    loading.value = false;
  }
}

async function cancel(row: any) {
  if (row.source || row.triggerPrice != null) await apiData(perpetualApi.cancelPlanOrder(row.id));
  else await apiData(perpetualApi.cancelOrder(row.id));
  MessagePlugin.success(t('perpOrderRecord.cancelSuccess'));
  await loadList();
}
async function openModify(row: any) {
  modifyId.value = row.id;
  modifySymbol.value = row.symbolCode;
  const detail = await apiData(perpetualApi.findPerpetualLimitModifyOrderById(row.id));
  modifyPrice.value = String(detail?.price ?? row.price ?? '');
  modifySize.value = String(detail?.size ?? row.size ?? '');
  modifyVisible.value = true;
}
async function submitModify() {
  await apiData(perpetualApi.changeOrder({ orderId: modifyId.value, price: Number(modifyPrice.value), size: Number(modifySize.value) }));
  MessagePlugin.success(t('common.save'));
  await loadList();
}

watch(tab, () => { subTab.value = 'limit'; refresh(); });
watch([subTab, symbolFilter, fundingType], () => refresh());

onMounted(async () => {
  const r = lastNDays(30);
  dateRange.value = [r.start.slice(0, 10), r.end.slice(0, 10)];
  try { symbols.value = await apiData(perpetualApi.findEnableSymbols()) || []; } catch { symbols.value = []; }
  await loadList();
});
</script>

<style scoped>
.tabs { margin-bottom: 12px; }
.filters { display: flex; flex-wrap: wrap; gap: 12px; margin-bottom: 16px; padding: 14px; background: var(--pc-surface); border: 1px solid var(--pc-border); border-radius: 8px; }
.link { cursor: pointer; color: var(--pc-gold); }
.win { color: var(--pc-up); }
.loss { color: var(--pc-down); }
.actions { display: inline-flex; gap: 6px; }
:deep(.row-clickable) { cursor: pointer; }
.dialog-field { margin-bottom: 12px; }
.dialog-field label { display: block; margin-bottom: 6px; font-size: 12px; color: var(--pc-text-muted); }
</style>

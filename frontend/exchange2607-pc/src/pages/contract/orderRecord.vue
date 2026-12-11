<template>
  <div class="pc-record-page">
    <PageHeader :title="t('secondContractOrderRecord.title')">
      <template #actions>
        <t-button theme="primary" @click="router.push({ name: 'secondContractTrade' })">
          <template #icon><t-icon name="chart-line" /></template>
          {{ t('secondContractTrade.title') }}
        </t-button>
      </template>
    </PageHeader>
    <t-tabs v-model="tab" class="tabs">
      <t-tab-panel value="" :label="t('common.all')" />
      <t-tab-panel value="1" :label="dictText('secondContractOrderStatus', '1')" />
      <t-tab-panel value="2" :label="dictText('secondContractOrderStatus', '2')" />
    </t-tabs>

    <t-table
      :data="records"
      :columns="columns"
      row-key="id"
      table-layout="auto"
      :loading="loading"
      :empty="t('secondContractOrderRecord.empty')"
      :pagination="{ pageSize, total, current: pageNum }"
      @page-change="onPageChange"
      @row-click="openDetail"
    >
      <template #direction="{ row }"><t-tag size="small" :theme="row.direction === 'long' ? 'success' : 'danger'" variant="outline">{{ dictText('secondContractDirection', row.direction, row.directionName || '') }}</t-tag></template>
      <template #status="{ row }">{{ dictText('secondContractOrderStatus', row.status, row.statusName || '') }}</template>
      <template #amount="{ row }">{{ fmt(row.amount) }} USDT</template>
      <template #period="{ row }">{{ fmt(row.period) }}{{ t('secondContractCommon.seconds') }}</template>
      <template #pnl="{ row }">
        <span v-if="row.status === '1'" class="waiting">{{ t('secondContractOrderRecord.waiting') }}</span>
        <span v-else-if="row.pnl != null" :class="pnlClass(row.pnl)">{{ formatSigned(row.pnl) }}</span>
        <span v-else>—</span>
      </template>
    </t-table>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue';
import { useRouter } from 'vue-router';
import { useI18n } from 'vue-i18n';
import type { PrimaryTableCol } from 'tdesign-vue-next';

import { apiData } from '@/api/http';
import { contractApi } from '@/api/modules';
import type { ContractOrderItem } from '@/api/types';
import { useDictItemText } from '@/utils/dictItem';
import { formatSymbol } from '@/utils/symbol';
import { formatNum, formatSigned } from '@/utils/format';
import PageHeader from '@/components/PageHeader.vue';

const { t } = useI18n();
const router = useRouter();
const dictText = useDictItemText();
const tab = ref('');
const records = ref<ContractOrderItem[]>([]);
const pageNum = ref(1);
const pageSize = 15;
const total = ref(0);
const loading = ref(false);

const columns = computed<PrimaryTableCol[]>(() => [
  { colKey: 'direction', title: t('secondContractCommon.pnl'), cell: 'direction' },
  { colKey: 'symbolCode', title: t('secondContractCommon.order') },
  { colKey: 'openPrice', title: t('secondContractCommon.openPrice') },
  { colKey: 'amount', title: t('secondContractCommon.amount'), cell: 'amount' },
  { colKey: 'period', title: t('secondContractCommon.period'), cell: 'period' },
  { colKey: 'openTime', title: t('secondContractCommon.openTime') },
  { colKey: 'status', title: t('secondContractOrderDetail.title'), cell: 'status' },
  { colKey: 'pnl', title: t('secondContractCommon.pnl'), cell: 'pnl' },
]);

function fmt(val?: number | string | null) { return formatNum(val); }
function pnlClass(pnl: number | string) { const value = Number(pnl); return value > 0 ? 'win' : value < 0 ? 'loss' : ''; }
function onPageChange(pageInfo: { current: number }) { pageNum.value = pageInfo.current; loadList(); }
function openDetail(context: { row: any }) {
  const row = context?.row as ContractOrderItem | undefined;
  if (row?.id) router.push({ name: 'secondContractOrderDetail', query: { id: row.id } });
}

async function loadList() {
  loading.value = true;
  try {
    const params: Record<string, unknown> = { pageNum: pageNum.value, pageSize };
    if (tab.value) params.status = tab.value;
    const res = await apiData(contractApi.findMyOrderByPage(params));
    records.value = res?.content || [];
    total.value = res?.total ?? 0;
  } catch {
    records.value = [];
    total.value = 0;
  } finally { loading.value = false; }
}

watch(tab, () => { pageNum.value = 1; loadList(); });
onMounted(loadList);
</script>

<style scoped>
.tabs { margin-bottom: 12px; }
:deep(.t-table__row) { cursor: pointer; }
.win { color: var(--pc-up); }
.loss { color: var(--pc-down); }
.waiting { color: var(--pc-text-muted); }
</style>

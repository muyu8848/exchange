<template>
  <div class="pc-record-page">
    <PageHeader :title="t('convertRecord.title')">
      <template #actions>
        <t-button theme="primary" @click="router.push({ name: 'convert' })">
          <template #icon><t-icon name="swap" /></template>
          {{ t('convert.title') }}
        </t-button>
      </template>
    </PageHeader>
    <div class="filters">
      <t-select v-model="filterAssetCode" :options="coinOptions" :placeholder="t('common.allCoin')" clearable style="width: 140px" @change="refresh" />
      <DateRangeFilter v-model="dateRange" :default-quick="30" @change="refresh" />
    </div>

    <t-table
      :data="records"
      :columns="columns"
      row-key="id"
      table-layout="auto"
      :loading="loading"
      :pagination="{ pageSize, total, current: pageNum }"
      @page-change="onPageChange"
    >
      <template #pair="{ row }"><span class="pair">{{ row.fromAssetCode }} → {{ row.toAssetCode }}</span></template>
      <template #fromAmount="{ row }">{{ fmtNum(row.fromAmount) }} {{ row.fromAssetCode }}</template>
      <template #toAmount="{ row }"><span class="gold">{{ fmtNum(row.toAmount) }} {{ row.toAssetCode }}</span></template>
      <template #rate="{ row }">{{ t('convert.rateLine', { from: row.fromAssetCode, rate: fmtNum(row.exchangeRate), to: row.toAssetCode }) }}</template>
      <template #empty>
        <div class="empty">
          <div>{{ t('convertRecord.emptyTitle') }}</div>
          <div class="empty-desc">{{ t('convertRecord.emptyDesc') }}</div>
        </div>
      </template>
    </t-table>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue';
import { useRouter } from 'vue-router';
import { useI18n } from 'vue-i18n';
import type { PrimaryTableCol } from 'tdesign-vue-next';

import { apiData } from '@/api/http';
import { convertApi } from '@/api/modules';
import type { ConvertOrderItem } from '@/api/types';
import { loadAllCurrencies } from '@/utils/currency';
import { lastNDays } from '@/utils/app';
import DateRangeFilter from '@/components/DateRangeFilter.vue';
import PageHeader from '@/components/PageHeader.vue';
import { formatNum } from '@/utils/format';

const { t } = useI18n();
const router = useRouter();
const currencies = ref<any[]>([]);
const records = ref<ConvertOrderItem[]>([]);
const filterAssetCode = ref<string>('');
const defaultRange = lastNDays(30);
const dateRange = ref<string[]>([defaultRange.start.slice(0, 10), defaultRange.end.slice(0, 10)]);
const pageNum = ref(1);
const pageSize = 20;
const total = ref(0);
const loading = ref(false);

const coinOptions = computed(() => currencies.value.map((c) => ({ label: c.currencyCode, value: c.currencyCode })));
const columns = computed<PrimaryTableCol[]>(() => [
  { colKey: 'pair', title: t('convertRecord.title'), cell: 'pair' },
  { colKey: 'fromAmount', title: t('convert.payRole'), cell: 'fromAmount' },
  { colKey: 'toAmount', title: t('convert.receiveRole'), cell: 'toAmount' },
  { colKey: 'rate', title: t('convertRecord.colRate'), cell: 'rate' },
  { colKey: 'createTime', title: t('common.time') },
]);

function fmtNum(val: number | string | undefined | null): string {
  return formatNum(val);
}
function onPageChange(pageInfo: { current: number }) { pageNum.value = pageInfo.current; loadList(); }
function refresh() { pageNum.value = 1; loadList(); }

async function loadList() {
  loading.value = true;
  try {
    const params: Record<string, unknown> = { pageNum: pageNum.value, pageSize };
    if (filterAssetCode.value) params.fromAssetCode = filterAssetCode.value;
    if (dateRange.value?.length === 2) {
      params.timeStart = `${dateRange.value[0]} 00:00:00`;
      params.timeEnd = `${dateRange.value[1]} 23:59:59`;
    }
    const res = await apiData(convertApi.findByPage(params));
    records.value = res?.content || [];
    total.value = res?.total ?? 0;
  } catch {
    records.value = [];
    total.value = 0;
  } finally {
    loading.value = false;
  }
}

onMounted(async () => {
  currencies.value = await loadAllCurrencies();
  await loadList();
});
</script>

<style scoped>
.filters { display: flex; gap: 12px; margin-bottom: 16px; padding: 14px; background: var(--pc-surface); border: 1px solid var(--pc-border); border-radius: 8px; }
.pair { color: var(--pc-text); font-weight: 600; }
.empty { padding: 40px; text-align: center; color: var(--pc-text-dim); }
.empty-desc { margin-top: 6px; font-size: var(--pc-font-xs); color: var(--pc-text-dim); }
.gold { color: var(--pc-gold); }
</style>

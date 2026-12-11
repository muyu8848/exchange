<template>
  <div class="pc-record-page">
    <PageHeader :title="t('assetChangeLog.title')" />

    <div class="filters">
      <t-select v-model="accountType" :options="accountOptions" :placeholder="t('assetChangeLog.allAccounts')" clearable style="width: 140px" @change="refresh" />
      <t-select v-model="assetCode" :options="coinOptions" :placeholder="t('common.allCoin')" clearable style="width: 140px" @change="refresh" />
      <DateRangeFilter v-model="dateRange" :default-quick="30" @change="refresh" />
    </div>
    <div class="type-chips">
      <button :class="{ active: !changeType }" @click="setType('')">{{ t('common.allType') }}</button>
      <button v-for="item in changeTypeItems" :key="item.code" :class="{ active: changeType === item.code }" @click="setType(item.code)">{{ item.name }}</button>
    </div>

    <DataState :error="error" @retry="loadList">
      <t-table
        :data="list"
        :columns="columns"
        row-key="id"
        table-layout="auto"
        :loading="loading"
        :empty="t('assetChangeLog.empty')"
        :pagination="{ pageSize, total, current: pageNum }"
        class="clickable-table"
        @page-change="onPageChange"
        @row-click="onRowClick"
      >
        <template #account="{ row }">{{ row.accountTypeName || dictText('accountType', row.accountType, row.accountType) || '--' }}</template>
        <template #type="{ row }">
          <span class="coin"><CurrencyLogo :code="row.assetCode" :size="18" />{{ dictText('memberAssetChangeType', row.changeType, row.changeTypeName) }}</span>
        </template>
        <template #change="{ row }">
          <b :class="Number(row.balanceChange) >= 0 ? 'up' : 'down'">{{ formatSigned(row.balanceChange) }} {{ row.assetCode }}</b>
        </template>
        <template #balance="{ row }">{{ formatNum(row.balanceAfter) }} {{ row.assetCode }}</template>
        <template #time="{ row }">{{ row.changeTime }}</template>
        <template #action="{ row }">
          <t-button size="small" variant="text" theme="primary" @click.stop="openDetail(row)">{{ t('common.viewDetail') }}</t-button>
        </template>
      </t-table>
    </DataState>

    <AssetChangeLogDetailDialog v-model:visible="detailVisible" :id="detailId" :row="detailRow" />
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { useI18n } from 'vue-i18n';
import type { PrimaryTableCol } from 'tdesign-vue-next';

import { apiData } from '@/api/http';
import { balanceLogApi, dictApi } from '@/api/modules';
import AssetChangeLogDetailDialog from '@/components/AssetChangeLogDetailDialog.vue';
import CurrencyLogo from '@/components/CurrencyLogo.vue';
import PageHeader from '@/components/PageHeader.vue';
import DateRangeFilter from '@/components/DateRangeFilter.vue';
import DataState from '@/components/DataState.vue';
import { loadAllCurrencies } from '@/utils/currency';
import { lastNDays } from '@/utils/app';
import { useDictItemText } from '@/utils/dictItem';
import { formatNum, formatSigned } from '@/utils/format';

const { t } = useI18n();
const route = useRoute();
const router = useRouter();
const dictText = useDictItemText();
const accountType = ref<string>('');
const assetCode = ref(String(route.query.assetCode || ''));
const changeType = ref(String(route.query.changeType || ''));
const defaultRange = lastNDays(30);
const dateRange = ref<string[]>([defaultRange.start.slice(0, 10), defaultRange.end.slice(0, 10)]);
const changeTypeItems = ref<any[]>([]);
const currencies = ref<any[]>([]);
const list = ref<any[]>([]);
const pageNum = ref(1);
const pageSize = ref(10);
const total = ref(0);
const loading = ref(false);
const error = ref(false);
const detailVisible = ref(false);
const detailId = ref('');
const detailRow = ref<any>(null);

const accountOptions = ['SPOT', 'FUTURES', 'FIAT'].map((code) => ({ label: dictText('accountType', code, code), value: code }));
const coinOptions = computed(() => currencies.value.map((c) => ({ label: c.currencyCode, value: c.currencyCode })));
const columns = computed<PrimaryTableCol[]>(() => [
  { colKey: 'accountType', title: t('assetChangeLog.colAccountType'), cell: 'account' },
  { colKey: 'changeType', title: t('assetChangeLog.colType'), cell: 'type' },
  { colKey: 'balanceChange', title: t('assetChangeLog.colChange'), cell: 'change' },
  { colKey: 'balanceAfter', title: t('assetChangeLog.colBalance'), cell: 'balance' },
  { colKey: 'changeTime', title: t('common.time'), cell: 'time' },
  { colKey: 'action', title: '', cell: 'action', minWidth: 100, align: 'right' },
]);

function setType(code: string) { changeType.value = changeType.value === code ? '' : code; refresh(); }
function openDetail(row: any) {
  detailRow.value = row || null;
  detailId.value = String(row?.id || '');
  detailVisible.value = true;
}
function onRowClick({ row }: { row: any }) { openDetail(row); }
function onPageChange(pageInfo: { current: number }) { pageNum.value = pageInfo.current; loadList(); }
function refresh() { pageNum.value = 1; list.value = []; loadList(); }

/** 深链 /assetChangeLogDetail?id=xxx 重定向过来后自动打开详情，关闭时清掉 id 参数 */
watch(() => route.query.id, (id) => {
  if (!id) return;
  detailRow.value = null;
  detailId.value = String(id);
  detailVisible.value = true;
}, { immediate: true });

watch(detailVisible, (visible) => {
  if (visible || !route.query.id) return;
  const query = { ...route.query };
  delete query.id;
  router.replace({ query });
});

async function loadList() {
  loading.value = true;
  error.value = false;
  try {
    let timeStart: string | undefined;
    let timeEnd: string | undefined;
    if (dateRange.value.length === 2) {
      timeStart = `${dateRange.value[0]} 00:00:00`;
      timeEnd = `${dateRange.value[1]} 23:59:59`;
    } else {
      const r = lastNDays(30);
      timeStart = r.start; timeEnd = r.end;
    }
    const res = await apiData(balanceLogApi.findByPage({
      pageNum: pageNum.value, pageSize: pageSize.value, timeStart, timeEnd,
      ...(accountType.value ? { accountType: accountType.value } : {}),
      ...(assetCode.value ? { assetCode: assetCode.value } : {}),
      ...(changeType.value ? { changeType: changeType.value } : {}),
    }));
    list.value = res?.content || [];
    total.value = res?.total ?? 0;
  } catch {
    error.value = true;
    list.value = [];
    total.value = 0;
  } finally { loading.value = false; }
}

onMounted(async () => {
  const [dictItems, cs] = await Promise.all([
    apiData(dictApi.findDictItemInCache('memberAssetChangeType')),
    loadAllCurrencies(),
  ]);
  changeTypeItems.value = (dictItems as any[] || []).map((d) => ({
    code: d.dictItemCode,
    name: dictText('memberAssetChangeType', d.dictItemCode, d.dictItemName),
  }));
  currencies.value = cs;
  await loadList();
});
</script>

<style scoped>
.filters { display: flex; gap: 12px; padding: 14px; background: var(--pc-surface); border: 1px solid var(--pc-border); border-radius: 8px; flex-wrap: wrap; }
.type-chips { display: flex; gap: 8px; margin: 14px 0; flex-wrap: wrap; }
.type-chips button { border: 1px solid var(--pc-border); background: var(--pc-surface); color: var(--pc-text-muted); padding: 6px 12px; border-radius: 14px; cursor: pointer; font-size: var(--pc-font-sm); }
.type-chips button.active { border-color: var(--pc-gold); color: var(--pc-gold); }
.coin { display: inline-flex; align-items: center; gap: 6px; }
.up { color: var(--pc-up); }
.down { color: var(--pc-down); }
.clickable-table :deep(.t-table__row) { cursor: pointer; }
</style>

<template>
  <div class="record-page">
    <PageHeader :title="t('loginRecord.title')" :breadcrumbs="breadcrumbs" />
    <t-tabs v-model="statusFilter" class="tabs">
      <t-tab-panel value="" :label="t('common.all')" />
      <t-tab-panel value="1" :label="dictText('loginRecord', '1')" />
      <t-tab-panel value="0" :label="dictText('loginRecord', '0')" />
    </t-tabs>

    <t-table
      :data="records"
      :columns="columns"
      row-key="id"
      table-layout="auto"
      :loading="loading"
      :empty="statusFilter === '0' ? t('loginRecord.emptyFail') : t('loginRecord.emptyAll')"
      :pagination="{ pageSize, total, current: pageNum }"
      @page-change="onPageChange"
    >
      <template #loginTime="{ row }">{{ stripSeconds(row.loginTime) }}</template>
      <template #status="{ row }"><t-tag size="small" :theme="row.status === '0' ? 'danger' : 'success'" variant="outline">{{ dictText('loginRecord', row.status, row.statusName || '') }}</t-tag></template>
      <template #device="{ row }"><span>{{ deviceText(row) }}</span></template>
    </t-table>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue';
import { useI18n } from 'vue-i18n';
import type { PrimaryTableCol } from 'tdesign-vue-next';

import { apiData } from '@/api/http';
import { memberApi } from '@/api/modules';
import type { LoginLogItem } from '@/api/types';
import { stripSeconds } from '@/utils/app';
import { useDictItemText } from '@/utils/dictItem';
import { securityCrumbs } from '@/config/accountNav';
import PageHeader from '@/components/PageHeader.vue';

const { t } = useI18n();
const dictText = useDictItemText();
const breadcrumbs = computed(() => securityCrumbs(t, t('loginRecord.title')));
type StatusFilter = '' | '1' | '0';
const statusFilter = ref<StatusFilter>('');
const records = ref<LoginLogItem[]>([]);
const pageNum = ref(1);
const pageSize = 10;
const total = ref(0);
const loading = ref(false);

const columns = computed<PrimaryTableCol[]>(() => [
  { colKey: 'loginTime', title: t('common.time'), cell: 'loginTime' },
  { colKey: 'device', title: t('loginRecord.device'), cell: 'device' },
  { colKey: 'ip', title: t('loginDevices.loginIp') },
  { colKey: 'status', title: t('common.status'), cell: 'status' },
]);

function deviceText(row: LoginLogItem) {
  return [row.os, row.browser].filter(Boolean).join(' · ') || t('loginRecord.unknownDevice');
}
function onPageChange(pageInfo: { current: number }) { pageNum.value = pageInfo.current; loadList(); }

async function loadList() {
  loading.value = true;
  try {
    const res = await apiData(memberApi.findLoginLogByPage({
      pageNum: pageNum.value,
      pageSize,
      status: statusFilter.value || undefined,
    }));
    records.value = res?.content || [];
    total.value = res?.total ?? 0;
  } catch {
    records.value = [];
    total.value = 0;
  } finally { loading.value = false; }
}

watch(statusFilter, () => { pageNum.value = 1; loadList(); });
onMounted(loadList);
</script>

<style scoped>
.record-page { display: flex; flex-direction: column; gap: var(--pc-space-md); }
.tabs { margin-bottom: 0; }
</style>

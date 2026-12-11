<template>
  <div class="pc-record-page">
    <PageHeader :title="t('messageList.title')">
      <template #actions>
        <t-button theme="primary" @click="markAllRead">
          <template #icon><t-icon name="check" /></template>
          {{ t('messageList.markAllRead') }}
        </t-button>
      </template>
    </PageHeader>

    <div class="filter-row">
      <t-tabs v-model="readFilter">
        <t-tab-panel value="all" :label="t('common.all')" />
        <t-tab-panel value="unread" :label="t('messageList.unread')" />
      </t-tabs>
    </div>

    <DataState :error="error" @retry="loadList">
      <t-table
        :data="records"
        :columns="columns"
        row-key="id"
        table-layout="auto"
        :loading="loading"
        :empty="t('messageList.empty')"
        :pagination="{ pageSize, total, current: pageNum }"
        @page-change="onPageChange"
      >
        <template #title="{ row }">
          <span class="title-cell">
            <span v-if="!row.readFlag" class="unread-dot" />
            <b>{{ row.title }}</b>
          </span>
        </template>
        <template #type="{ row }"><t-tag size="small" variant="outline">{{ dictText('memberNotificationType', row.type, row.typeName || '') }}</t-tag></template>
        <template #content="{ row }"><span class="content-cell">{{ row.content }}</span></template>
        <template #action="{ row }"><span class="link" @click="openMessage(row)">{{ t('common.viewDetail') }} <t-icon name="chevron-right" /></span></template>
      </t-table>
    </DataState>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue';
import { useRouter } from 'vue-router';
import { useI18n } from 'vue-i18n';
import { MessagePlugin } from 'tdesign-vue-next';
import type { PrimaryTableCol } from 'tdesign-vue-next';

import { apiData } from '@/api/http';
import { memberNotificationApi } from '@/api/modules';
import type { MemberNotification } from '@/api/types';
import { useDictItemText } from '@/utils/dictItem';
import DataState from '@/components/DataState.vue';
import PageHeader from '@/components/PageHeader.vue';

const { t } = useI18n();
const router = useRouter();
const dictText = useDictItemText();
const readFilter = ref<'all' | 'unread'>('all');
const records = ref<MemberNotification[]>([]);
const pageNum = ref(1);
const pageSize = 20;
const total = ref(0);
const loading = ref(false);
const error = ref(false);

const columns = computed<PrimaryTableCol[]>(() => [
  { colKey: 'title', title: t('messageList.colTitle'), cell: 'title' },
  { colKey: 'type', title: t('messageList.colType'), cell: 'type' },
  { colKey: 'content', title: t('messageList.colContent'), cell: 'content' },
  { colKey: 'createTime', title: t('messageList.colTime') },
  { colKey: 'action', title: t('messageList.colAction'), cell: 'action', minWidth: 120 },
]);

function onPageChange(pageInfo: { current: number }) { pageNum.value = pageInfo.current; loadList(); }

async function loadList() {
  loading.value = true;
  error.value = false;
  try {
    const res = await apiData(memberNotificationApi.findByPage({
      pageNum: pageNum.value,
      pageSize,
      readFlag: readFilter.value === 'unread' ? false : undefined,
    }));
    records.value = res?.content || [];
    total.value = res?.total ?? 0;
  } catch {
    error.value = true;
    records.value = [];
    total.value = 0;
  } finally {
    loading.value = false;
  }
}

async function refresh() { pageNum.value = 1; await loadList(); }

async function markAllRead() {
  try {
    await apiData(memberNotificationApi.markAllRead());
    MessagePlugin.success(t('messageList.markAllRead'));
    window.dispatchEvent(new Event('notification-changed'));
    await refresh();
  } catch { /* 全局已提示 */ }
}

async function openMessage(item: MemberNotification) {
  if (!item.readFlag && item.id) {
    try {
      await apiData(memberNotificationApi.markRead(item.id));
      item.readFlag = true;
      window.dispatchEvent(new Event('notification-changed'));
    } catch { /* 全局已提示 */ }
  }
  if (item.type === 'c2c_trade' && item.bizId) {
    router.push({ name: 'c2cOrderDetail', query: { orderId: item.bizId } });
    return;
  }
  if (item.type === 'deposit' && item.bizId) {
    router.push({ name: 'depositDetail', query: { id: item.bizId } });
    return;
  }
  if (item.type === 'withdraw' && item.bizId) {
    router.push({ name: 'withdrawDetail', query: { id: item.bizId } });
  }
}

watch(readFilter, () => { refresh(); });

onMounted(refresh);
</script>

<style scoped>
.filter-row { margin-bottom: 12px; }
.title-cell { display: inline-flex; align-items: center; gap: 8px; color: var(--pc-text); }
.unread-dot { width: 7px; height: 7px; border-radius: 50%; background: var(--pc-gold); }
.content-cell { display: block; white-space: normal; word-break: break-word; overflow-wrap: anywhere; line-height: 1.6; color: var(--pc-text-muted); }
.link { cursor: pointer; color: var(--pc-gold); font-size: 12px; }
.link:hover { color: var(--pc-gold-light); }
</style>

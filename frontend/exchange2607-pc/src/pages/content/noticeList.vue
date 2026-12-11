<template>
  <div class="pc-record-page">
    <PageHeader :title="t('noticeList.title')" :description="t('noticeList.heroDesc')" />

    <div class="notice-card">
      <DataState
        :loading="loading"
        :error="loadError"
        :error-text="t('common.networkError')"
        :empty="!loading && !loadError && !records.length"
        :empty-text="t('noticeList.empty')"
        min-height="320px"
        @retry="loadList(true)"
      >
        <div class="notice-list">
          <div
            v-for="row in records"
            :key="row.id"
            class="notice-item"
            :class="{ 'notice-item--latest': isLatest(row) }"
            @click="openDetail(row)"
          >
            <div class="notice-item__date">
              <span class="notice-item__day">{{ dateParts(row.publishTime).day }}</span>
              <span class="notice-item__ym">{{ dateParts(row.publishTime).ym }}</span>
            </div>
            <div class="notice-item__main">
              <div class="notice-item__title">
                <t-tag v-if="isLatest(row)" size="small" theme="primary" variant="light">{{ t('common.latest') }}</t-tag>
                <span class="notice-item__text" :title="row.title">{{ row.title }}</span>
              </div>
              <div class="notice-item__meta">{{ t('noticeList.publishedAt') }} {{ stripSeconds(row.publishTime) }}</div>
            </div>
            <t-icon name="chevron-right" class="notice-item__arrow" />
          </div>
        </div>
        <div v-if="total > 0" class="notice-pagination">
          <t-pagination v-model="pageNum" :total="total" :page-size="pageSize" size="small" @change="onPageChange" />
        </div>
      </DataState>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue';
import { useRouter } from 'vue-router';
import { useI18n } from 'vue-i18n';

import { apiData } from '@/api/http';
import { noticeApi } from '@/api/modules';
import type { NoticeAbstract } from '@/api/types';
import { stripSeconds } from '@/utils/app';
import DataState from '@/components/DataState.vue';
import PageHeader from '@/components/PageHeader.vue';

const { t } = useI18n();
const router = useRouter();
const records = ref<NoticeAbstract[]>([]);
const pageNum = ref(1);
const pageSize = 10;
const total = ref(0);
const loading = ref(false);
const loadError = ref(false);

/** publishTime 形如 2025-01-02 10:00:00 → 左侧日期块展示「02 / 2025-01」 */
function dateParts(value?: string) {
  const [ym = '', day = ''] = String(value || '').split(' ');
  return { day: day.slice(0, 2) || '--', ym };
}
function isLatest(row: NoticeAbstract) { return records.value[0]?.id === row.id; }
function openDetail(row: NoticeAbstract) {
  if (row.id) router.push({ name: 'noticeDetail', query: { id: row.id } });
}
function onPageChange(pageInfo: { current: number }) { pageNum.value = pageInfo.current; loadList(); }

async function loadList(reset = false) {
  if (reset) pageNum.value = 1;
  loading.value = true;
  loadError.value = false;
  try {
    const res = await apiData(noticeApi.findNoticeByPage({ pageNum: pageNum.value, pageSize }));
    records.value = res?.content || [];
    total.value = res?.total ?? 0;
  } catch {
    records.value = [];
    total.value = 0;
    loadError.value = true;
  } finally {
    loading.value = false;
  }
}

onMounted(() => loadList(true));
</script>

<style scoped>
.notice-card {
  background: var(--pc-surface);
  border: 1px solid var(--pc-border);
  border-radius: var(--pc-radius-lg);
  overflow: hidden;
}
.notice-list { display: flex; flex-direction: column; }
.notice-item {
  position: relative;
  display: flex;
  align-items: center;
  gap: var(--pc-space-lg);
  padding: 18px var(--pc-space-lg);
  border-bottom: 1px solid var(--pc-border);
  cursor: pointer;
  transition: background var(--pc-transition-fast);
}
.notice-item:last-child { border-bottom: none; }
.notice-item:hover { background: var(--pc-surface-2); }
.notice-item--latest { background: rgba(var(--pc-gold-rgb), 0.04); }
.notice-item--latest::before {
  content: '';
  position: absolute;
  left: 0;
  top: 0;
  bottom: 0;
  width: 2px;
  background: var(--pc-gold);
}
.notice-item__date {
  flex-shrink: 0;
  width: 64px;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 2px;
}
.notice-item__day {
  font-size: 22px;
  font-weight: 600;
  line-height: 1.1;
  color: var(--pc-text-bright);
  font-variant-numeric: tabular-nums;
}
.notice-item__ym { font-size: 11px; color: var(--pc-text-dim); }
.notice-item__main { flex: 1; min-width: 0; }
.notice-item__title { display: flex; align-items: center; gap: 8px; min-width: 0; }
.notice-item__text {
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: var(--pc-font-md);
  color: var(--pc-text);
  transition: color var(--pc-transition-fast);
}
.notice-item:hover .notice-item__text { color: var(--pc-gold); }
.notice-item__meta { margin-top: 6px; font-size: var(--pc-font-xs); color: var(--pc-text-muted); }
.notice-item__arrow {
  flex-shrink: 0;
  font-size: 18px;
  color: var(--pc-text-dim);
  transition: color var(--pc-transition-fast), transform var(--pc-transition-fast);
}
.notice-item:hover .notice-item__arrow { color: var(--pc-gold); transform: translateX(2px); }
.notice-pagination {
  display: flex;
  justify-content: flex-end;
  padding: 14px var(--pc-space-lg);
  border-top: 1px solid var(--pc-border);
}
</style>

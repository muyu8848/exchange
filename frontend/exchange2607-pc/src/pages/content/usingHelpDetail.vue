<template>
  <div class="pc-record-page">
    <PageHeader :title="t('usingHelpDetail.title')" :breadcrumbs="crumbs">
      <template #actions>
        <t-button theme="primary" @click="goList">
          <template #icon><t-icon name="arrow-left" /></template>
          {{ t('usingHelpDetail.backToList') }}
        </t-button>
      </template>
    </PageHeader>

    <t-loading v-if="loading" size="small" />

    <div v-else-if="loadError" class="state-card">
      <t-icon name="error-circle" class="state-icon" />
      <div class="state-title">{{ t('common.loadFail') }}</div>
      <div class="state-desc">{{ t('usingHelpDetail.loadFailDesc') }}</div>
      <t-button variant="outline" size="small" @click="loadDetail">{{ t('common.reload') }}</t-button>
    </div>

    <div v-else-if="record" class="detail-layout">
      <article class="article-card">
        <div class="article-meta">
          <span class="eyebrow">{{ t('usingHelpDetail.eyebrow') }}</span>
          <span v-if="record.latelyUpdateTime" class="meta-item">
            <t-icon name="time" />
            {{ t('usingHelpDetail.updated') }} {{ stripSeconds(record.latelyUpdateTime) }}
          </span>
        </div>
        <h1>{{ record.title }}</h1>
        <div class="article-divider"></div>
        <div v-if="record.content" class="article-content" v-html="record.content" />
        <div v-else class="article-empty">{{ t('usingHelpDetail.contentEmpty') }}</div>
      </article>

      <aside class="side">
        <div class="side-card">
          <div class="side-card__head">
            <h3>{{ t('usingHelpDetail.latestDocs') }}</h3>
            <a class="side-card__more" @click="goList">{{ t('common.more') }}<t-icon name="chevron-right" /></a>
          </div>
          <div v-if="latest.length" class="latest-list">
            <div
              v-for="item in latest"
              :key="item.id"
              class="latest-item"
              :class="{ active: item.id === record.id }"
              @click="goDetail(item)"
            >
              <span class="latest-item__title" :title="item.title">{{ item.title }}</span>
              <span class="latest-item__time">{{ stripSeconds(item.latelyUpdateTime) }}</span>
            </div>
          </div>
          <div v-else class="latest-empty">{{ t('usingHelpDetail.latestEmpty') }}</div>
        </div>
      </aside>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { useI18n } from 'vue-i18n';

import { apiData } from '@/api/http';
import { usingHelpApi } from '@/api/modules';
import type { UsingHelpAbstract, UsingHelpItem } from '@/api/types';
import { stripSeconds } from '@/utils/app';
import PageHeader from '@/components/PageHeader.vue';

const { t } = useI18n();
const route = useRoute();
const router = useRouter();
const id = ref(String(route.query.id || ''));
const record = ref<UsingHelpItem | null>(null);
const latest = ref<UsingHelpAbstract[]>([]);
const loading = ref(true);
const loadError = ref(false);

const crumbs = computed(() => [
  { label: t('tabbar.home'), to: '/' },
  { label: t('usingHelpList.title'), to: { name: 'usingHelpList' } },
  { label: t('usingHelpDetail.title') },
]);

function goList() { router.push({ name: 'usingHelpList' }); }
function goDetail(item: UsingHelpAbstract) {
  if (!item.id || item.id === record.value?.id) return;
  router.push({ name: 'usingHelpDetail', query: { id: item.id } });
}

async function loadDetail() {
  if (!id.value) { loading.value = false; loadError.value = true; return; }
  loading.value = true;
  loadError.value = false;
  try {
    record.value = await apiData(usingHelpApi.getUsingHelpDetail(id.value));
    if (record.value?.title) document.title = record.value.title;
  } catch {
    record.value = null;
    loadError.value = true;
  } finally {
    loading.value = false;
  }
}

async function loadLatest() {
  try {
    const res = await apiData(usingHelpApi.findUsingHelpByPage({ pageNum: 1, pageSize: 5 }));
    latest.value = res?.content || [];
  } catch {
    latest.value = [];
  }
}

watch(() => route.query.id, (value) => {
  id.value = String(value || '');
  loadDetail();
});

onMounted(() => {
  loadDetail();
  loadLatest();
});
</script>

<style scoped>
.detail-layout {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 288px;
  gap: var(--pc-space-lg);
  align-items: start;
}
.article-card {
  padding: 32px 36px;
  background: var(--pc-surface);
  border: 1px solid var(--pc-border);
  border-radius: var(--pc-radius-lg);
}
.article-meta { display: flex; align-items: center; gap: 14px; font-size: var(--pc-font-xs); color: var(--pc-text-muted); }
.eyebrow { color: var(--pc-gold); letter-spacing: 0.12em; text-transform: uppercase; }
.meta-item { display: inline-flex; align-items: center; gap: 4px; }
.article-card h1 { margin: 14px 0 0; font-size: 24px; line-height: 1.5; color: var(--pc-text-bright); letter-spacing: -0.01em; }
.article-divider { height: 1px; margin: 20px 0; background: var(--pc-border); }
.article-content {
  font-size: 15px;
  line-height: 1.9;
  color: var(--pc-text-secondary);
  word-break: break-word;
  overflow-wrap: anywhere;
}
.article-content :deep(h2) { margin: 28px 0 12px; font-size: 18px; font-weight: 600; color: var(--pc-text-bright); }
.article-content :deep(h3) { margin: 22px 0 10px; font-size: 16px; font-weight: 600; color: var(--pc-text); }
.article-content :deep(p) { margin: 0 0 14px; }
.article-content :deep(ul),
.article-content :deep(ol) { margin: 0 0 14px; padding-left: 20px; }
.article-content :deep(li) { margin: 4px 0; }
.article-content :deep(a) { color: var(--pc-gold); text-decoration: none; }
.article-content :deep(a:hover) { text-decoration: underline; }
.article-content :deep(blockquote) {
  margin: 16px 0;
  padding: 10px 16px;
  border-left: 2px solid var(--pc-gold);
  background: var(--pc-surface-2);
  color: var(--pc-text-muted);
}
.article-content :deep(img) { max-width: 100%; height: auto; border-radius: 8px; }
.article-content :deep(table) { width: 100%; margin: 16px 0; border-collapse: collapse; }
.article-content :deep(th),
.article-content :deep(td) { padding: 8px 12px; border: 1px solid var(--pc-border); text-align: left; }
.article-empty { padding: 40px 0; text-align: center; font-size: 13px; color: var(--pc-text-dim); }

.side { position: sticky; top: 88px; }
.side-card {
  padding: 16px;
  background: var(--pc-surface);
  border: 1px solid var(--pc-border);
  border-radius: var(--pc-radius-lg);
}
.side-card__head { display: flex; align-items: center; justify-content: space-between; margin-bottom: 6px; }
.side-card__head h3 { margin: 0; font-size: var(--pc-font-sm); font-weight: 600; color: var(--pc-text-bright); letter-spacing: 0.04em; }
.side-card__more { display: inline-flex; align-items: center; gap: 2px; font-size: var(--pc-font-xs); color: var(--pc-text-muted); cursor: pointer; transition: color var(--pc-transition-fast); }
.side-card__more:hover { color: var(--pc-gold); }
.latest-list { display: flex; flex-direction: column; }
.latest-item { padding: 10px 0; border-bottom: 1px dashed var(--pc-border); cursor: pointer; }
.latest-item:last-child { border-bottom: none; }
.latest-item__title {
  display: block;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: 13px;
  color: var(--pc-text);
  transition: color var(--pc-transition-fast);
}
.latest-item:hover .latest-item__title,
.latest-item.active .latest-item__title { color: var(--pc-gold); }
.latest-item__time { display: block; margin-top: 4px; font-size: 11px; color: var(--pc-text-dim); }
.latest-empty { padding: 16px 0; text-align: center; font-size: 12px; color: var(--pc-text-dim); }

.state-card {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 12px;
  padding: 60px;
  background: var(--pc-surface);
  border: 1px solid var(--pc-border);
  border-radius: var(--pc-radius-lg);
  color: var(--pc-text);
}
.state-icon { font-size: 40px; color: var(--pc-danger); }
.state-title { font-size: var(--pc-font-base); color: var(--pc-text-muted); }
.state-desc { font-size: 12px; color: var(--pc-text-dim); }

@media (max-width: 900px) {
  .detail-layout { grid-template-columns: 1fr; }
  .side { display: none; }
}
</style>

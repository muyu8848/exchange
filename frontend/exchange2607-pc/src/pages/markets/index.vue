<template>
  <div class="pc-page markets-page">
    <PageHeader :title="t('tabbar.markets')" :description="t('markets.desc')">
      <template #actions>
        <t-input
          v-model="keyword"
          :placeholder="t('markets.searchPlaceholder')"
          clearable
          class="markets-search"
        >
          <template #prefix-icon>
            <t-icon name="search" />
          </template>
        </t-input>
      </template>
    </PageHeader>

    <div class="markets-content">
      <MarketList
        v-model:category="category"
        v-model:keyword="keyword"
        show-tabs
        show-sub-tabs
        detail
        show-action
        max-height="600px"
      >
        <template #empty>
          <t-icon name="search" class="markets-empty__icon" />
          <p>{{ keyword ? t('markets.noResult') : t('common.noData') }}</p>
        </template>
      </MarketList>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue';
import { useRoute } from 'vue-router';
import { useI18n } from 'vue-i18n';

import type { MarketCategory } from '@/composables/useMarkets';
import PageHeader from '@/components/PageHeader.vue';
import MarketList from '@/components/MarketList.vue';

const { t } = useI18n();
const route = useRoute();

const keyword = ref('');
const category = ref<MarketCategory>(normalizeTab(route.query.tab));

function normalizeTab(tab: unknown): MarketCategory {
  const value = String(tab || '');
  return value === 'perp' || value === 'second' ? value : 'spot';
}
</script>

<style scoped>
.markets-page {
  padding: var(--pc-page-gap) var(--pc-space-lg);
}
.markets-search {
  width: 280px;
}
.markets-content {
  background: var(--pc-surface);
  border: 1px solid var(--pc-border);
  border-radius: var(--pc-radius-lg);
  overflow: hidden;
}
.markets-empty__icon {
  font-size: 40px;
  color: var(--pc-text-dim);
  opacity: 0.4;
  margin-bottom: var(--pc-space-md);
}
</style>

<template>
  <div class="pc-record-page account-shell">
    <div class="account-shell__grid">
      <aside class="account-nav">
        <div class="account-nav__head">
          <span class="account-nav__head-title">{{ t('account.title') }}</span>
          <span class="account-nav__head-uid">UID {{ memberInfo.uid || '--' }}</span>
        </div>

        <nav v-for="group in navGroups" :key="group.key" class="account-nav__group">
          <p class="account-nav__group-title">{{ t(group.title) }}</p>
          <router-link
            v-for="item in group.items"
            :key="item.key"
            :to="item.to"
            class="account-nav__item"
            :class="{ 'is-active': isActive(item) }"
          >
            <t-icon :name="item.icon" class="account-nav__icon" />
            <span class="account-nav__label">{{ t(item.label) }}</span>
            <t-icon name="chevron-right" class="account-nav__arrow" />
          </router-link>
        </nav>
      </aside>

      <section class="account-main">
        <router-view />
      </section>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted } from 'vue';
import { useRoute } from 'vue-router';
import { useI18n } from 'vue-i18n';

import { useMemberStore } from '@/store';
import { ACCOUNT_NAV } from '@/config/accountNav';
import type { AccountNavItem } from '@/config/accountNav';

const { t } = useI18n();
const route = useRoute();
const memberStore = useMemberStore();
const memberInfo = computed(() => memberStore.memberInfo);
const navGroups = ACCOUNT_NAV;

onMounted(() => memberStore.ensureMemberInfo());

function isActive(item: AccountNavItem) {
  return route.meta.nav === item.key || route.path === item.to;
}
</script>

<style scoped>
.account-shell { padding-top: var(--pc-page-gap); }
.account-shell__grid {
  display: grid;
  grid-template-columns: 208px minmax(0, 1fr);
  gap: var(--pc-space-lg);
  align-items: start;
}

/* ── 侧栏 ── */
.account-nav {
  position: sticky;
  top: calc(var(--pc-header-height) + var(--pc-space-md));
  display: flex;
  flex-direction: column;
  gap: var(--pc-space-md);
  padding: var(--pc-space-md);
  background: var(--pc-surface);
  border: 1px solid var(--pc-border);
  border-radius: var(--pc-radius-lg);
}
.account-nav__head {
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding: 0 var(--pc-space-xs) var(--pc-space-sm);
  border-bottom: 1px solid var(--pc-border-light);
}
.account-nav__head-title {
  font-size: var(--pc-font-md);
  font-weight: 600;
  color: var(--pc-text-bright);
}
.account-nav__head-uid {
  font-size: var(--pc-font-xs);
  color: var(--pc-text-dim);
  font-variant-numeric: tabular-nums;
}
.account-nav__group { display: flex; flex-direction: column; gap: 2px; }
.account-nav__group-title {
  margin: 0 0 4px;
  padding: 0 var(--pc-space-xs);
  font-size: var(--pc-font-xs);
  color: var(--pc-text-dim);
  letter-spacing: .08em;
  text-transform: uppercase;
}
.account-nav__item {
  display: flex;
  align-items: center;
  gap: var(--pc-space-xs);
  padding: 9px var(--pc-space-xs);
  border-radius: var(--pc-radius-md);
  font-size: var(--pc-font-md);
  color: var(--pc-text-secondary);
  text-decoration: none;
  transition: background var(--pc-transition-fast), color var(--pc-transition-fast);
}
.account-nav__item:hover { background: var(--pc-surface-hover); color: var(--pc-text-bright); }
.account-nav__item.is-active { background: var(--pc-gold-soft); color: var(--pc-gold); }
.account-nav__icon { font-size: 16px; flex-shrink: 0; }
.account-nav__label { flex: 1; min-width: 0; }
.account-nav__arrow {
  font-size: 14px;
  color: var(--pc-text-dim);
  opacity: 0;
  transition: opacity var(--pc-transition-fast);
}
.account-nav__item:hover .account-nav__arrow,
.account-nav__item.is-active .account-nav__arrow { opacity: 1; }

/* ── 内容区 ── */
.account-main { min-width: 0; padding-bottom: var(--pc-space-xl); }

@media (max-width: 960px) {
  .account-shell__grid { grid-template-columns: 1fr; gap: var(--pc-space-md); }
  .account-nav { position: static; flex-direction: row; flex-wrap: wrap; gap: var(--pc-space-xs); }
  .account-nav__head { flex-direction: row; align-items: center; gap: var(--pc-space-xs); width: 100%; padding-bottom: var(--pc-space-xs); }
  .account-nav__group { flex-direction: row; flex-wrap: wrap; gap: 2px; }
  .account-nav__group-title { display: none; }
  .account-nav__arrow { display: none; }
  .account-nav__item { padding: 6px var(--pc-space-sm); border: 1px solid var(--pc-border); }
  .account-nav__item.is-active { border-color: var(--pc-border-gold); }
}
</style>

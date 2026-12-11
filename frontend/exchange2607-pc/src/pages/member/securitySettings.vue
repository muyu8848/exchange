<template>
  <div class="sec-page">
    <PageHeader :title="t('account.security.title')" :description="t('account.security.desc')" />

    <!-- 安全摘要 -->
    <div class="sec-summary">
      <div class="sec-summary__value">
        <b>{{ enabledCount }}</b><span>/ {{ totalCount }}</span>
      </div>
      <div class="sec-summary__text">
        <p>{{ t('account.security.summaryLabel') }}</p>
        <span>{{ t('account.security.summaryHint') }}</span>
      </div>
      <t-progress
        class="sec-summary__bar"
        :percentage="enabledPercent"
        :label="false"
        :color="'var(--pc-gold)'"
        :stroke-width="6"
      />
    </div>

    <section v-for="group in securityGroups" :key="group.key" class="sec-card">
      <header class="sec-card__head">
        <h3>{{ t(group.title) }}</h3>
      </header>
      <div class="sec-card__body">
        <div v-for="item in group.items" :key="item.key" class="sec-row" @click="go(item.to)">
          <span class="sec-row__label">
            <t-icon :name="item.icon" class="sec-row__icon" />
            {{ t(item.label) }}
          </span>
          <span class="sec-row__value">
            <span :class="{ 'is-off': !item.enabled() }">{{ item.valueText() }}</span>
            <t-icon name="chevron-right" class="sec-row__arrow" />
          </span>
        </div>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted } from 'vue';
import { useRouter } from 'vue-router';
import { useI18n } from 'vue-i18n';

import { useMemberStore } from '@/store';
import PageHeader from '@/components/PageHeader.vue';

const { t } = useI18n();
const router = useRouter();
const memberStore = useMemberStore();
const memberInfo = computed(() => memberStore.memberInfo);

const securityGroups = computed(() => [
  {
    key: 'password',
    title: 'security.section.password',
    items: [
      {
        key: 'loginPwd',
        label: 'security.loginPwd',
        icon: 'lock-on',
        enabled: () => true,
        valueText: () => t('common.modify'),
        to: '/account/security/password',
      },
      {
        key: 'fundPwd',
        label: 'account.security.fundPwd',
        icon: 'secured',
        enabled: () => !!memberInfo.value.hasFundPwdFlag,
        valueText: () => (memberInfo.value.hasFundPwdFlag ? t('common.modify') : t('account.security.setNow')),
        to: '/account/security/fund-password',
      },
    ],
  },
  {
    key: 'verify',
    title: 'security.section.verify',
    items: [
      {
        key: 'google',
        label: 'settings.googleAuth',
        icon: 'secured',
        enabled: () => !!memberInfo.value.googleAuthBindTime,
        valueText: () => (memberInfo.value.googleAuthBindTime ? t('common.bound') : t('common.unbound')),
        to: '/account/security/google',
      },
    ],
  },
  {
    key: 'bind',
    title: 'security.section.bind',
    items: [
      {
        key: 'phone',
        label: 'security.phone',
        icon: 'mobile',
        enabled: () => !!memberInfo.value.phone,
        valueText: () => (memberInfo.value.phone ? `+${memberInfo.value.phoneAreaCode || '86'} ${memberInfo.value.phone}` : t('common.unbound')),
        to: '/account/security/phone',
      },
      {
        key: 'email',
        label: 'security.email',
        icon: 'mail',
        enabled: () => !!memberInfo.value.email,
        valueText: () => memberInfo.value.email || t('common.unbound'),
        to: '/account/security/email',
      },
    ],
  },
  {
    key: 'device',
    title: 'security.section.device',
    items: [
      {
        key: 'devices',
        label: 'settings.loginDevices',
        icon: 'desktop',
        enabled: () => true,
        valueText: () => t('common.view'),
        to: '/account/security/devices',
      },
      {
        key: 'records',
        label: 'settings.loginRecord',
        icon: 'view-list',
        enabled: () => true,
        valueText: () => t('common.view'),
        to: '/account/security/records',
      },
    ],
  },
]);

// 「设备与记录」只是查看入口，不参与安全项统计
const measureItems = computed(() =>
  securityGroups.value.filter((group) => group.key !== 'device').flatMap((group) => group.items),
);
const totalCount = computed(() => measureItems.value.length);
const enabledCount = computed(() => measureItems.value.filter((item) => item.enabled()).length);
const enabledPercent = computed(() => Math.round((enabledCount.value / (totalCount.value || 1)) * 100));

onMounted(() => memberStore.ensureMemberInfo());

function go(path: string) {
  router.push(path);
}
</script>

<style scoped>
.sec-page { display: flex; flex-direction: column; gap: var(--pc-space-md); }

/* ── 摘要 ── */
.sec-summary {
  display: flex;
  align-items: center;
  gap: var(--pc-space-md);
  padding: var(--pc-space-lg);
  background: var(--pc-gradient-hero);
  border: 1px solid var(--pc-border-gold);
  border-radius: var(--pc-radius-lg);
}
.sec-summary__value {
  display: flex;
  align-items: baseline;
  gap: 4px;
  color: var(--pc-text-muted);
}
.sec-summary__value b {
  font-size: var(--pc-font-3xl);
  font-weight: 600;
  color: var(--pc-gold);
  line-height: 1;
  font-variant-numeric: tabular-nums;
}
.sec-summary__value span { font-size: var(--pc-font-md); }
.sec-summary__text { flex: 1; min-width: 0; }
.sec-summary__text p {
  margin: 0;
  font-size: var(--pc-font-md);
  color: var(--pc-text);
}
.sec-summary__text span { font-size: var(--pc-font-sm); color: var(--pc-text-muted); }
.sec-summary__bar { width: 160px; flex-shrink: 0; }
.sec-summary__bar :deep(.t-progress) { line-height: 0; }
.sec-summary__bar :deep(.t-progress__info) { display: none; }
.sec-summary__bar :deep(.t-progress--thin) { background: var(--pc-surface-4); }

/* ── 分组卡 ── */
.sec-card {
  background: var(--pc-surface);
  border: 1px solid var(--pc-border);
  border-radius: var(--pc-radius-lg);
  overflow: hidden;
}
.sec-card__head {
  padding: var(--pc-space-md) var(--pc-space-lg);
  border-bottom: 1px solid var(--pc-border-light);
  background: var(--pc-surface-2);
}
.sec-card__head h3 {
  margin: 0;
  font-size: var(--pc-font-sm);
  font-weight: 600;
  letter-spacing: .05em;
  text-transform: uppercase;
  color: var(--pc-text-dim);
}
.sec-card__body { display: flex; flex-direction: column; }
.sec-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--pc-space-md);
  padding: 14px var(--pc-space-lg);
  border-bottom: 1px solid var(--pc-border-light);
  cursor: pointer;
  transition: background var(--pc-transition-fast);
}
.sec-row:last-child { border-bottom: none; }
.sec-row:hover { background: var(--pc-surface-hover); }
.sec-row__label {
  display: flex;
  align-items: center;
  gap: var(--pc-space-sm);
  font-size: var(--pc-font-md);
  color: var(--pc-text);
}
.sec-row__icon { font-size: 16px; color: var(--pc-gold); }
.sec-row__value {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: var(--pc-font-sm);
  color: var(--pc-text-muted);
}
.sec-row__value .is-off { color: var(--pc-text-dim); }
.sec-row__arrow { font-size: 15px; color: var(--pc-text-dim); }

@media (max-width: 720px) {
  .sec-summary { flex-wrap: wrap; }
  .sec-summary__bar { width: 100%; }
}
</style>

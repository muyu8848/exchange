<template>
  <div class="ov-page">
    <PageHeader :title="t('account.overview.title')" :description="t('account.overview.desc')">
      <template #actions>
        <t-button theme="primary" @click="go('/account/profile')">
          <template #icon><t-icon name="user" /></template>
          {{ t('account.profile.title') }}
        </t-button>
      </template>
    </PageHeader>

    <!-- 资料卡 -->
    <div class="ov-hero">
      <div class="ov-hero__bg"></div>
      <div class="ov-hero__content">
        <div class="ov-avatar">{{ avatarLetter }}</div>
        <div class="ov-identity">
          <div class="ov-name">{{ memberInfo.nickName || t('my.defaultName') }}</div>
          <div class="ov-meta">
            <span class="ov-uid" @click="copyUid">UID {{ memberInfo.uid || '--' }}</span>
            <span class="ov-meta-dot"></span>
            <span>{{ t('account.overview.registeredAt') }} {{ registerDate }}</span>
          </div>
        </div>
        <div class="ov-badge" :class="authTagClass" :title="t('account.nav.verify')" @click="go('/account/verify')">
          <t-icon v-if="isVerified" name="check" size="14px" />
          {{ authTagText }}
          <t-icon name="chevron-right" size="12px" class="ov-badge__arrow" />
        </div>
      </div>
      <div class="ov-hero__actions">
        <t-button variant="outline" size="small" @click="go('/deposit')">
          <template #icon><t-icon name="arrow-down" /></template>
          {{ t('account.overview.deposit') }}
        </t-button>
        <t-button variant="outline" size="small" @click="go('/withdraw')">
          <template #icon><t-icon name="arrow-up" /></template>
          {{ t('account.overview.withdraw') }}
        </t-button>
        <t-button variant="outline" size="small" @click="go('/assets')">
          <template #icon><t-icon name="wallet" /></template>
          {{ t('tabbar.assets') }}
        </t-button>
      </div>
    </div>

    <div class="ov-grid">
      <!-- 安全项 -->
      <section class="ov-card">
        <header class="ov-card__head">
          <h3>{{ t('account.overview.securityTitle') }}</h3>
          <router-link to="/account/security" class="ov-link">
            {{ t('account.overview.manage') }}
            <t-icon name="chevron-right" />
          </router-link>
        </header>

        <div class="ov-list">
          <div v-for="item in securityItems" :key="item.key" class="ov-row" @click="go(item.to)">
            <span class="ov-row__label">
              <t-icon :name="item.icon" class="ov-row__icon" />
              {{ t(item.label) }}
            </span>
            <span class="ov-row__state" :class="item.stateClass">{{ item.state }}</span>
          </div>
        </div>

        <p class="ov-card__foot">{{ t('account.overview.lastLogin', { time: memberInfo.latelyLoginTime || '--' }) }}</p>
      </section>

      <!-- 邀请返佣 -->
      <section class="ov-card">
        <header class="ov-card__head">
          <h3>{{ t('account.overview.inviteTitle') }}</h3>
          <router-link to="/account/invite" class="ov-link">
            {{ t('account.overview.viewMore') }}
            <t-icon name="chevron-right" />
          </router-link>
        </header>

        <div class="ov-stats">
          <div class="ov-stat">
            <span>{{ t('account.overview.directCount') }}</span>
            <b>{{ overview?.directCount ?? 0 }}</b>
          </div>
          <div class="ov-stat">
            <span>{{ t('account.overview.todayNew') }}</span>
            <b>{{ overview?.todayNewDirect ?? 0 }}</b>
          </div>
          <div class="ov-stat">
            <span>{{ t('rebateCommon.rebateRate') }}</span>
            <b class="is-gold">{{ rateText }}</b>
          </div>
        </div>

        <div class="ov-code">
          <span class="ov-code__label">{{ t('account.overview.inviteCode') }}</span>
          <b class="ov-code__value">{{ inviteCode || '—' }}</b>
          <t-button size="small" variant="text" theme="primary" :disabled="!inviteCode" @click="copyInviteCode">
            {{ t('common.copy') }}
          </t-button>
        </div>
      </section>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue';
import { useRouter } from 'vue-router';
import { useI18n } from 'vue-i18n';
import { MessagePlugin } from 'tdesign-vue-next';

import { useMemberStore } from '@/store';
import { apiData } from '@/api/http';
import { rebateRecordApi, teamApi } from '@/api/modules';
import { copyText } from '@/utils/app';
import PageHeader from '@/components/PageHeader.vue';

const { t } = useI18n();
const router = useRouter();
const memberStore = useMemberStore();
const memberInfo = computed(() => memberStore.memberInfo);

const overview = ref<{ directCount?: number; todayNewDirect?: number } | null>(null);
const rebateRate = ref<number | null>(null);

const authStatus = computed(() => String(memberInfo.value.authenticationStatus || '1'));
const isVerified = computed(() => authStatus.value === '3');
const authTagText = computed(() => {
  // 与 uniapp 一致：按 dictItem.auth 取多语言文案，未知状态统一按未认证展示
  const code = ['2', '3'].includes(authStatus.value) ? authStatus.value : '1';
  return t(`dictItem.auth.${code}`);
});
const authTagClass = computed(() => (isVerified.value ? 'is-passed' : authStatus.value === '2' ? 'is-pending' : 'is-none'));
const avatarLetter = computed(() => String(memberInfo.value.nickName || memberInfo.value.uid || 'U').charAt(0).toUpperCase());
const registerDate = computed(() => String(memberInfo.value.createTime || '--').slice(0, 10));
const inviteCode = computed(() => String(memberInfo.value.inviteCode || ''));
const rateText = computed(() => {
  if (rebateRate.value == null) return '—';
  const value = Number(rebateRate.value) * 100;
  return `${Number(value.toFixed(2))}%`;
});

const securityItems = computed(() => {
  // 实名认证展示认证状态（未认证/审核中/已认证），其余绑定项才用已绑定/未绑定
  const bindState = (bound: boolean) => (bound ? t('common.bound') : t('common.unbound'));
  const bindClass = (bound: boolean) => (bound ? '' : 'is-off');
  const googleBound = !!memberInfo.value.googleAuthBindTime;
  const phoneBound = !!memberInfo.value.phone;
  const emailBound = !!memberInfo.value.email;
  const fundPwdBound = !!memberInfo.value.hasFundPwdFlag;
  return [
    { key: 'google', label: 'settings.googleAuth', icon: 'secured', state: bindState(googleBound), stateClass: bindClass(googleBound), to: '/account/security/google' },
    { key: 'phone', label: 'security.phone', icon: 'mobile', state: bindState(phoneBound), stateClass: bindClass(phoneBound), to: '/account/security/phone' },
    { key: 'email', label: 'security.email', icon: 'mail', state: bindState(emailBound), stateClass: bindClass(emailBound), to: '/account/security/email' },
    { key: 'fundPwd', label: 'account.security.fundPwd', icon: 'lock-on', state: fundPwdBound ? t('updateFundPwd.badgeSet') : t('updateFundPwd.badgeUnset'), stateClass: bindClass(fundPwdBound), to: '/account/security/fund-password' },
  ];
});

onMounted(async () => {
  memberStore.ensureMemberInfo().catch(() => {});
  try {
    overview.value = await apiData(teamApi.getDirectOverview());
  } catch {
    overview.value = null;
  }
  try {
    rebateRate.value = await apiData(rebateRecordApi.getRebateRate());
  } catch {
    rebateRate.value = null;
  }
});

function go(path: string) {
  router.push(path);
}

function copyUid() {
  if (!memberInfo.value.uid) return;
  copyText(String(memberInfo.value.uid));
  MessagePlugin.success(t('common.copied'));
}

function copyInviteCode() {
  if (!inviteCode.value) return;
  copyText(inviteCode.value);
  MessagePlugin.success(t('common.copied'));
}
</script>

<style scoped>
.ov-page { display: flex; flex-direction: column; gap: var(--pc-space-md); }

/* ── 资料卡 ── */
.ov-hero {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--pc-space-lg);
  padding: var(--pc-space-lg) var(--pc-space-xl);
  overflow: hidden;
  background: var(--pc-gradient-hero);
  border: 1px solid var(--pc-border-gold);
  border-radius: var(--pc-radius-lg);
}
.ov-hero__bg {
  position: absolute;
  inset: 0;
  background: var(--pc-gradient-gold);
  opacity: .35;
  pointer-events: none;
}
.ov-hero__content {
  position: relative;
  display: flex;
  align-items: center;
  gap: var(--pc-space-md);
  min-width: 0;
}
.ov-avatar {
  width: 56px;
  height: 56px;
  flex-shrink: 0;
  border-radius: 50%;
  background: linear-gradient(135deg, var(--pc-gold), var(--pc-gold-deep));
  color: var(--pc-bg);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: var(--pc-font-xl);
  font-weight: 700;
  box-shadow: var(--pc-shadow-gold);
}
.ov-identity { min-width: 0; }
.ov-name {
  font-size: var(--pc-font-lg);
  font-weight: 600;
  color: var(--pc-text-bright);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.ov-meta {
  display: flex;
  align-items: center;
  gap: var(--pc-space-xs);
  margin-top: 6px;
  font-size: var(--pc-font-sm);
  color: var(--pc-text-muted);
}
.ov-uid {
  cursor: pointer;
  font-variant-numeric: tabular-nums;
  transition: color var(--pc-transition-fast);
}
.ov-uid:hover { color: var(--pc-gold); }
.ov-meta-dot { width: 3px; height: 3px; border-radius: 50%; background: var(--pc-text-dim); }
.ov-badge {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 4px 12px;
  border-radius: var(--pc-radius-full);
  font-size: var(--pc-font-xs);
  font-weight: 600;
  white-space: nowrap;
  background: var(--pc-surface-4);
  color: var(--pc-text-muted);
  cursor: pointer;
  transition: filter var(--pc-transition-fast), box-shadow var(--pc-transition-fast);
}
.ov-badge:hover {
  filter: brightness(1.08);
  box-shadow: 0 0 0 1px var(--pc-border-gold);
}
.ov-badge__arrow { opacity: .6; }
.ov-badge.is-pending { background: rgba(var(--pc-gold-rgb), .15); color: var(--pc-gold); }
.ov-badge.is-passed { background: var(--pc-up-soft); color: var(--pc-up); }
.ov-hero__actions {
  position: relative;
  display: flex;
  align-items: center;
  gap: var(--pc-space-xs);
  flex-shrink: 0;
}

/* ── 卡片网格 ── */
.ov-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--pc-space-md);
  align-items: start;
}
.ov-card {
  background: var(--pc-surface);
  border: 1px solid var(--pc-border);
  border-radius: var(--pc-radius-lg);
  overflow: hidden;
}
.ov-card__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--pc-space-sm);
  padding: var(--pc-space-md) var(--pc-space-lg);
  border-bottom: 1px solid var(--pc-border-light);
}
.ov-card__head h3 {
  margin: 0;
  font-size: var(--pc-font-md);
  font-weight: 600;
  color: var(--pc-text-bright);
}
.ov-link {
  display: inline-flex;
  align-items: center;
  gap: 2px;
  font-size: var(--pc-font-sm);
  color: var(--pc-text-muted);
  text-decoration: none;
  transition: color var(--pc-transition-fast);
}
.ov-link:hover { color: var(--pc-gold); }

/* ── 安全项列表 ── */
.ov-list { display: flex; flex-direction: column; }
.ov-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--pc-space-sm);
  padding: 13px var(--pc-space-lg);
  border-bottom: 1px solid var(--pc-border-light);
  cursor: pointer;
  transition: background var(--pc-transition-fast);
}
.ov-row:hover { background: var(--pc-surface-hover); }
.ov-row__label {
  display: flex;
  align-items: center;
  gap: var(--pc-space-xs);
  font-size: var(--pc-font-md);
  color: var(--pc-text);
}
.ov-row__icon { font-size: 15px; color: var(--pc-gold); }
.ov-row__state {
  font-size: var(--pc-font-sm);
  color: var(--pc-up);
}
.ov-row__state.is-off { color: var(--pc-text-dim); }
.ov-card__foot {
  margin: 0;
  padding: var(--pc-space-sm) var(--pc-space-lg);
  font-size: var(--pc-font-sm);
  color: var(--pc-text-dim);
  background: var(--pc-surface-2);
}

/* ── 邀请统计 ── */
.ov-stats {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 1px;
  background: var(--pc-border-light);
}
.ov-stat {
  display: flex;
  flex-direction: column;
  gap: 6px;
  padding: var(--pc-space-lg);
  background: var(--pc-surface);
}
.ov-stat span { font-size: var(--pc-font-sm); color: var(--pc-text-muted); }
.ov-stat b {
  font-size: var(--pc-font-2xl);
  font-weight: 600;
  color: var(--pc-text-bright);
  font-variant-numeric: tabular-nums;
  line-height: 1.1;
}
.ov-stat b.is-gold { color: var(--pc-gold); }
.ov-code {
  display: flex;
  align-items: center;
  gap: var(--pc-space-sm);
  padding: var(--pc-space-md) var(--pc-space-lg);
  border-top: 1px solid var(--pc-border-light);
}
.ov-code__label { font-size: var(--pc-font-md); color: var(--pc-text-muted); }
.ov-code__value {
  flex: 1;
  min-width: 0;
  font-size: var(--pc-font-md);
  letter-spacing: .08em;
  color: var(--pc-gold);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

@media (max-width: 1160px) {
  .ov-grid { grid-template-columns: 1fr; }
}
@media (max-width: 720px) {
  .ov-hero { flex-direction: column; align-items: stretch; }
  .ov-hero__actions { justify-content: flex-start; }
  .ov-stats { grid-template-columns: 1fr; }
}
</style>

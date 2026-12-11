<template>
  <div class="fixed-page">
    <PageHeader :title="t('investmentFixedDetail.title')" :breadcrumbs="crumbs">
      <template #actions>
        <t-button theme="primary" @click="goEarn">
          <template #icon><t-icon name="chart-pie" /></template>
          {{ t('investmentCommon.earn') }}
        </t-button>
      </template>
    </PageHeader>

    <DataState
      :loading="loading"
      :error="error"
      :empty="!loading && !error && !detail"
      :empty-text="t('investmentCommon.loadFail')"
      :min-height="loading || error || !detail ? '360px' : '0'"
      @retry="load"
    >
      <div class="fd-layout">
        <div class="fd-main">
          <!-- 持仓概览 -->
          <section class="fd-hero">
            <div class="fd-hero__glow"></div>
            <div class="fd-hero__main">
              <div class="fd-hero__coin">
                <CurrencyLogo :code="detail?.assetCode || ''" :size="40" />
                <div>
                  <div class="fd-hero__code">
                    {{ detail?.assetCode }}
                    <span class="fd-hero__tag">{{ t('investmentCommon.fixedTermDays', { n: detail?.lockDays ?? 0 }) }}</span>
                  </div>
                  <div class="fd-hero__label">{{ t('investmentCommon.subscribeAmount') }}</div>
                </div>
              </div>
              <div class="fd-hero__value">{{ fmt(detail?.principal) }}<i>{{ detail?.assetCode }}</i></div>
            </div>
            <div class="fd-hero__stats">
              <div class="fd-stat">
                <span class="fd-stat__label">{{ t('investmentCommon.confirmedEarnings') }}</span>
                <b class="fd-stat__value fd-stat__value--gold">+{{ fmt(detail?.confirmedInterest) }}</b>
              </div>
              <div class="fd-stat">
                <span class="fd-stat__label">{{ t('investmentCommon.estimatedTotalEarnings') }}</span>
                <b class="fd-stat__value">{{ fmt(detail?.estimatedTotalInterest) }}</b>
              </div>
              <div class="fd-stat">
                <span class="fd-stat__label">{{ t('investmentCommon.apy') }}</span>
                <b class="fd-stat__value">{{ fmt(detail?.annualRate, 2) }}%</b>
              </div>
            </div>
            <div class="fd-progress">
              <div class="fd-progress__bar"><i :style="{ width: `${accrual.percent}%` }"></i></div>
              <div class="fd-progress__meta">
                <span>{{ t('investmentFixedDetail.progress') }}</span>
                <b>{{ progressText }}</b>
              </div>
            </div>
          </section>

          <!-- 持仓进程 -->
          <section class="fd-card">
            <header class="fd-card__head"><h3>{{ t('investmentCommon.subscribeOverview') }}</h3></header>
            <ol class="fd-steps">
              <li
                v-for="(step, i) in steps"
                :key="step.key"
                class="fd-step"
                :class="{ 'is-done': step.done, 'is-current': step.current }"
              >
                <span class="fd-step__dot"></span>
                <span v-if="i < steps.length - 1" class="fd-step__line"></span>
                <span class="fd-step__label">{{ step.label }}</span>
                <span class="fd-step__date">{{ step.date || '—' }}</span>
              </li>
            </ol>
          </section>

          <!-- 收益与规则 -->
          <section class="fd-card">
            <header class="fd-card__head"><h3>{{ t('investmentFixedDetail.ruleTitle') }}</h3></header>
            <div class="fd-grid">
              <div><span>{{ t('investmentCommon.productType') }}</span><b>{{ t('investmentFixedDetail.productTypeValue') }}</b></div>
              <div><span>{{ t('investmentCommon.term') }}</span><b>{{ t('investmentCommon.days', { n: detail?.lockDays ?? 0 }) }}</b></div>
              <div><span>{{ t('investmentCommon.apy') }}</span><b class="gold">{{ fmt(detail?.annualRate, 2) }}%</b></div>
              <div><span>{{ t('investmentCommon.redemptionMethod') }}</span><b>{{ redeemType }}</b></div>
              <div><span>{{ t('investmentCommon.confirmedEarnings') }}</span><b class="gold">+{{ fmt(detail?.confirmedInterest) }} {{ detail?.assetCode }}</b></div>
              <div><span>{{ t('investmentCommon.estimatedTotalEarnings') }}</span><b>{{ fmt(detail?.estimatedTotalInterest) }} {{ detail?.assetCode }}</b></div>
            </div>
          </section>
        </div>

        <aside class="fd-side">
          <div class="fd-panel">
            <div class="fd-panel__label">{{ t('investmentCommon.maturityDate') }}</div>
            <div class="fd-panel__value">{{ detail?.maturityDate || '—' }}</div>
            <div class="fd-panel__badge" :class="{ 'is-muted': accrual.phase === 'matured' }">
              {{ accrual.phase === 'matured' ? t('investmentFixedDetail.matured') : t('investmentFixedDetail.remaining', { n: accrual.remaining }) }}
            </div>
            <div class="fd-panel__rows">
              <div><span>{{ t('investmentFixedDetail.arrivalAmount') }}</span><b class="gold">{{ fmt(arrivalAmount) }} {{ detail?.assetCode }}</b></div>
              <div><span>{{ t('investmentCommon.subscribeAmount') }}</span><b>{{ fmt(detail?.principal) }} {{ detail?.assetCode }}</b></div>
              <div><span>{{ t('investmentCommon.estimatedTotalEarnings') }}</span><b class="gold">+{{ fmt(detail?.estimatedTotalInterest) }} {{ detail?.assetCode }}</b></div>
              <div><span>{{ t('investmentCommon.arrivalDate') }}</span><b>{{ detail?.arrivalDate || '—' }}</b></div>
            </div>
            <t-button theme="primary" block size="large" :disabled="!detail?.productEnabled" @click="goSubscribe">
              {{ t('investmentCommon.goSubscribe') }}
            </t-button>
            <t-button variant="outline" block size="large" class="fd-panel__second" @click="goEarn">
              {{ t('investmentCommon.earn') }}
            </t-button>
            <p class="fd-panel__risk">{{ t('investmentCommon.riskDisclaimer') }}</p>
          </div>
        </aside>
      </div>
    </DataState>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { useI18n } from 'vue-i18n';
import { MessagePlugin } from 'tdesign-vue-next';

import { apiData } from '@/api/http';
import { investmentApi } from '@/api/modules';
import CurrencyLogo from '@/components/CurrencyLogo.vue';
import DataState from '@/components/DataState.vue';
import PageHeader from '@/components/PageHeader.vue';
import { useDictItemText } from '@/utils/dictItem';
import { formatNum } from '@/utils/format';

const { t } = useI18n();
const route = useRoute();
const router = useRouter();
const dictText = useDictItemText();

const detail = ref<any>(null);
const loading = ref(true);
const error = ref(false);

const crumbs = computed(() => [
  { label: t('investmentOverview.navTitle'), to: { name: 'investmentOverview' } },
  { label: t('investmentFixedDetail.title') },
]);

const redeemType = computed(() => dictText('investmentRedeemType', '1', t('investmentFixedDetail.redeemAtMaturity')));

const arrivalAmount = computed(() => Number(detail.value?.principal || 0) + Number(detail.value?.estimatedTotalInterest || 0));

function startOfToday() {
  const now = new Date();
  return new Date(now.getFullYear(), now.getMonth(), now.getDate());
}

function parseDay(value?: string) {
  if (!value) return null;
  const date = new Date(`${value}T00:00:00`);
  return Number.isNaN(date.getTime()) ? null : date;
}

function diffDays(from: Date, to: Date) {
  return Math.round((to.getTime() - from.getTime()) / 86400000);
}

/** 计息阶段：pending 未起息 / accruing 计息中 / matured 已到期 */
const accrual = computed(() => {
  const total = Number(detail.value?.lockDays || 0);
  const valueDate = parseDay(detail.value?.valueDate);
  const maturityDate = parseDay(detail.value?.maturityDate);
  const today = startOfToday();
  if (!total || !valueDate || !maturityDate) {
    return { phase: 'accruing', elapsed: 0, total, remaining: 0, percent: 0 };
  }
  const started = diffDays(valueDate, today) >= 0;
  const matured = diffDays(maturityDate, today) > 0;
  const elapsed = Math.min(total, Math.max(0, diffDays(valueDate, today) + 1));
  return {
    phase: !started ? 'pending' : (matured ? 'matured' : 'accruing'),
    elapsed,
    total,
    remaining: Math.max(0, diffDays(today, maturityDate)),
    percent: Math.round((elapsed / total) * 100),
  };
});

const progressText = computed(() => {
  if (accrual.value.phase === 'pending') return t('investmentFixedDetail.notStarted');
  if (accrual.value.phase === 'matured') return t('investmentFixedDetail.matured');
  return t('investmentFixedDetail.elapsed', { elapsed: accrual.value.elapsed, total: accrual.value.total });
});

const steps = computed(() => {
  const today = startOfToday();
  const list = [
    { key: 'invest', label: t('investmentCommon.subscribeDate'), date: detail.value?.investTime || '' },
    { key: 'value', label: t('investmentCommon.valueDate'), date: detail.value?.valueDate || '' },
    { key: 'maturity', label: t('investmentCommon.maturityDate'), date: detail.value?.maturityDate || '' },
    { key: 'arrival', label: t('investmentCommon.arrivalDate'), date: detail.value?.arrivalDate || '' },
  ];
  const doneFlags = list.map((step) => {
    const date = parseDay(step.date);
    return !!date && date.getTime() <= today.getTime();
  });
  const lastDone = doneFlags.lastIndexOf(true);
  return list.map((step, i) => ({ ...step, done: doneFlags[i], current: i === lastDone }));
});

function fmt(value?: unknown, scale?: number) {
  return formatNum(value, scale);
}

function goSubscribe() {
  if (!detail.value?.productEnabled) {
    MessagePlugin.warning(t('investmentCommon.productDisabled'));
    return;
  }
  if (!detail.value?.productId) {
    MessagePlugin.warning(t('investmentCommon.productInvalid'));
    return;
  }
  router.push({ name: 'investmentProductDetail', query: { id: detail.value.productId } });
}

function goEarn() {
  router.push({ name: 'investment' });
}

async function load() {
  const positionId = String(route.query.positionId || '');
  loading.value = true;
  error.value = false;
  if (!positionId) {
    detail.value = null;
    loading.value = false;
    error.value = true;
    return;
  }
  try {
    detail.value = await apiData(investmentApi.findFixedPositionDetail(positionId));
  } catch {
    detail.value = null;
    error.value = true;
  } finally {
    loading.value = false;
  }
}

onMounted(load);
</script>

<style scoped>
.fixed-page { max-width: 1200px; margin: 0 auto; padding: var(--pc-page-gap) var(--pc-space-lg) var(--pc-space-xl); }
.fd-layout {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 380px;
  gap: var(--pc-space-lg);
  align-items: start;
}
.fd-main { display: flex; flex-direction: column; gap: var(--pc-space-md); min-width: 0; }
.fd-side { position: sticky; top: calc(var(--pc-header-height) + var(--pc-space-md)); }

/* ── 持仓概览 ── */
.fd-hero {
  position: relative;
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto;
  align-items: end;
  gap: var(--pc-space-lg) var(--pc-space-2xl);
  overflow: hidden;
  padding: var(--pc-space-xl) var(--pc-space-2xl);
  background: var(--pc-surface);
  border: 1px solid var(--pc-border-gold);
  border-radius: var(--pc-radius-lg);
}
.fd-hero__glow {
  position: absolute;
  top: -140px;
  right: -100px;
  width: 320px;
  height: 320px;
  border-radius: 50%;
  background: radial-gradient(circle, rgba(var(--pc-gold-rgb), 0.16), transparent 70%);
  pointer-events: none;
}
.fd-hero__main { position: relative; display: flex; flex-direction: column; gap: var(--pc-space-md); min-width: 0; }
.fd-hero__coin { display: flex; align-items: center; gap: var(--pc-space-sm); }
.fd-hero__code { display: flex; align-items: center; gap: var(--pc-space-xs); font-size: var(--pc-font-lg); font-weight: 600; color: var(--pc-text-bright); }
.fd-hero__tag {
  padding: 1px 8px;
  border-radius: var(--pc-radius-xs);
  background: rgba(var(--pc-gold-rgb), 0.12);
  color: var(--pc-gold);
  font-size: var(--pc-font-xs);
  font-weight: 500;
}
.fd-hero__label { margin-top: 4px; font-size: var(--pc-font-xs); color: var(--pc-text-muted); letter-spacing: 0.03em; }
.fd-hero__value {
  font-size: 34px;
  line-height: 1.1;
  font-weight: 700;
  color: var(--pc-text-bright);
  letter-spacing: -0.02em;
  font-variant-numeric: tabular-nums;
}
.fd-hero__value i { margin-left: 6px; font-size: var(--pc-font-sm); font-style: normal; font-weight: 500; color: var(--pc-text-muted); }
.fd-hero__stats { position: relative; display: flex; gap: var(--pc-space-xl); }
.fd-stat { display: flex; flex-direction: column; gap: var(--pc-space-xs); }
.fd-stat__label { font-size: var(--pc-font-xs); color: var(--pc-text-dim); letter-spacing: 0.03em; }
.fd-stat__value { font-size: var(--pc-font-lg); font-weight: 600; color: var(--pc-text-secondary); font-variant-numeric: tabular-nums; }
.fd-stat__value--gold { color: var(--pc-gold); }

/* ── 计息进度 ── */
.fd-progress { position: relative; grid-column: 1 / -1; display: flex; flex-direction: column; gap: 6px; }
.fd-progress__bar { height: 5px; overflow: hidden; border-radius: var(--pc-radius-full); background: var(--pc-surface-4); }
.fd-progress__bar i { display: block; height: 100%; border-radius: var(--pc-radius-full); background: linear-gradient(90deg, rgba(var(--pc-gold-rgb), 0.55), var(--pc-gold)); }
.fd-progress__meta { display: flex; align-items: center; justify-content: space-between; gap: var(--pc-space-sm); font-size: var(--pc-font-xs); color: var(--pc-text-dim); }
.fd-progress__meta b { color: var(--pc-text-secondary); font-weight: 600; font-variant-numeric: tabular-nums; }

/* ── 卡片 ── */
.fd-card {
  padding: var(--pc-space-lg);
  background: var(--pc-surface);
  border: 1px solid var(--pc-border);
  border-radius: var(--pc-radius-lg);
}
.fd-card__head h3 { margin: 0 0 var(--pc-space-lg); font-size: var(--pc-font-lg); font-weight: 600; color: var(--pc-text-bright); }

/* ── 时间轴 ── */
.fd-steps { display: flex; margin: 0; padding: 0; list-style: none; }
.fd-step { position: relative; flex: 1; display: flex; flex-direction: column; gap: 5px; padding-right: var(--pc-space-md); }
.fd-step__dot {
  width: 10px;
  height: 10px;
  border-radius: 50%;
  background: var(--pc-surface-4);
  border: 1px solid var(--pc-border-strong);
}
.fd-step.is-done .fd-step__dot { background: var(--pc-gold); border-color: var(--pc-gold); }
.fd-step.is-current .fd-step__dot { box-shadow: 0 0 0 4px rgba(var(--pc-gold-rgb), 0.16); }
.fd-step__line { position: absolute; top: 5px; left: 16px; right: 0; height: 1px; background: var(--pc-border); }
.fd-step.is-done .fd-step__line { background: linear-gradient(90deg, rgba(var(--pc-gold-rgb), 0.6), rgba(var(--pc-gold-rgb), 0.15)); }
.fd-step__label { margin-top: 4px; font-size: var(--pc-font-sm); color: var(--pc-text-muted); }
.fd-step.is-current .fd-step__label { color: var(--pc-gold); font-weight: 600; }
.fd-step__date { font-size: var(--pc-font-sm); color: var(--pc-text-secondary); font-variant-numeric: tabular-nums; }
.fd-step:last-child { padding-right: 0; }

/* ── 收益与规则 ── */
.fd-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(240px, 1fr)); gap: var(--pc-space-sm) var(--pc-space-2xl); }
.fd-grid > div { display: flex; align-items: center; justify-content: space-between; gap: var(--pc-space-sm); padding: 10px 0; border-bottom: 1px solid var(--pc-border); font-size: var(--pc-font-base); }
.fd-grid span { color: var(--pc-text-muted); }
.fd-grid b { color: var(--pc-text-secondary); font-weight: 600; font-variant-numeric: tabular-nums; text-align: right; }

/* ── 右侧面板 ── */
.fd-panel {
  padding: var(--pc-space-lg);
  background: var(--pc-surface);
  border: 1px solid var(--pc-border-gold);
  border-radius: var(--pc-radius-lg);
}
.fd-panel__label { font-size: var(--pc-font-xs); color: var(--pc-text-dim); letter-spacing: 0.03em; }
.fd-panel__value {
  margin-top: 6px;
  font-size: 30px;
  font-weight: 700;
  color: var(--pc-text-bright);
  letter-spacing: -0.02em;
  font-variant-numeric: tabular-nums;
}
.fd-panel__badge {
  display: inline-flex;
  align-items: center;
  margin-top: var(--pc-space-xs);
  padding: 2px 10px;
  border-radius: var(--pc-radius-full);
  background: rgba(var(--pc-gold-rgb), 0.12);
  color: var(--pc-gold);
  font-size: var(--pc-font-xs);
  font-weight: 600;
}
.fd-panel__badge.is-muted { background: var(--pc-surface-3); color: var(--pc-text-muted); }
.fd-panel__rows {
  display: flex;
  flex-direction: column;
  gap: var(--pc-space-xs);
  margin: var(--pc-space-md) 0;
  padding: var(--pc-space-sm) 0;
  border-top: 1px solid var(--pc-border);
  border-bottom: 1px solid var(--pc-border);
}
.fd-panel__rows > div { display: flex; justify-content: space-between; gap: var(--pc-space-sm); font-size: var(--pc-font-sm); color: var(--pc-text-muted); }
.fd-panel__rows b { color: var(--pc-text-secondary); font-weight: 600; font-variant-numeric: tabular-nums; }
.fd-panel__second { margin-top: var(--pc-space-xs); }
.fd-panel__risk { margin: var(--pc-space-sm) 0 0; font-size: var(--pc-font-xs); line-height: 1.6; color: var(--pc-text-dim); }

.gold { color: var(--pc-gold); }

@media (max-width: 1100px) {
  .fd-layout { grid-template-columns: 1fr; }
  .fd-side { position: static; }
  .fd-hero { grid-template-columns: 1fr; align-items: flex-start; }
  .fd-hero__stats { flex-wrap: wrap; gap: var(--pc-space-lg); }
  .fd-steps { flex-direction: column; gap: var(--pc-space-md); }
  .fd-step { padding-right: 0; }
  .fd-step__line { display: none; }
}
</style>

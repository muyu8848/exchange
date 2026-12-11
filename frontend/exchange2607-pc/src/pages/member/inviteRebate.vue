<template>
  <div class="inv-page">
    <PageHeader :title="t('account.invite.title')" :description="t('inviteRebate.heroSub')">
      <template #actions>
        <t-button theme="primary" :disabled="!inviteLink" @click="copy(inviteLink)">
          <template #icon><t-icon name="link" /></template>
          {{ t('account.invite.copyLink') }}
        </t-button>
      </template>
    </PageHeader>

    <!-- 邀请信息 -->
    <section class="inv-hero">
      <div class="inv-hero__glow"></div>

      <div class="inv-hero__left">
        <div>
          <p class="inv-rate-label">{{ t('rebateCommon.rebateRate') }}</p>
          <div class="inv-rate">{{ rateText }}</div>
        </div>

        <div class="inv-code-row">
          <div class="inv-code-box">
            <span class="inv-code-label">{{ t('inviteRebate.myInviteCode') }}</span>
            <b class="inv-code">{{ inviteCode || '—' }}</b>
          </div>
          <button type="button" class="inv-icon-btn" :disabled="!inviteCode" :title="t('common.copy')" @click="copy(inviteCode)">
            <t-icon name="copy" />
          </button>
        </div>

        <div class="inv-link-row">
          <span class="inv-link-label">{{ t('inviteRebate.inviteLink') }}</span>
          <span class="inv-link">{{ inviteLink || '—' }}</span>
          <button type="button" class="inv-icon-btn" :disabled="!inviteLink" :title="t('common.copy')" @click="copy(inviteLink)">
            <t-icon name="copy" />
          </button>
        </div>

        <div class="inv-actions">
          <t-button theme="primary" size="small" :disabled="!inviteLink" @click="share">
            <template #icon><t-icon name="share" /></template>
            {{ t('account.invite.share') }}
          </t-button>
        </div>
      </div>

      <div class="inv-hero__qr">
        <div class="inv-qr-wrap" :class="{ 'is-empty': !inviteLink }">
          <img v-if="inviteLink" :src="qrCodeImageUrl(inviteLink, 320)" class="inv-qr" alt="" @click="qrVisible = true" />
          <div v-else class="inv-qr inv-qr--empty">—</div>
        </div>
        <span>{{ t('account.invite.qrCaption') }}</span>
      </div>
    </section>

    <!-- 概览数据 -->
    <section class="inv-stats">
      <div class="inv-stat">
        <span>{{ t('account.invite.statFriends') }}</span>
        <b>{{ overview?.directCount ?? 0 }}</b>
      </div>
      <div class="inv-stat">
        <span>{{ t('account.invite.statToday') }}</span>
        <b class="is-up">+{{ overview?.todayNewDirect ?? 0 }}</b>
      </div>
      <div class="inv-stat">
        <span>{{ t('account.invite.statRate') }}</span>
        <b class="is-gold">{{ rateText }}</b>
      </div>
    </section>

    <!-- 数据列表 -->
    <section class="inv-card">
      <header class="inv-card__head">
        <div class="inv-tabs" role="tablist">
          <button
            v-for="tab in tabOptions"
            :key="tab.value"
            type="button"
            role="tab"
            class="inv-tab"
            :class="{ 'is-active': activeTab === tab.value }"
            :aria-selected="activeTab === tab.value"
            @click="switchTab(tab.value)"
          >
            {{ tab.label }}
          </button>
        </div>
        <span class="inv-total">
          {{ activeTab === 'friends'
            ? t('account.invite.totalFriends', { count: friendTotal })
            : t('account.invite.totalRecords', { count: recordTotal }) }}
        </span>
      </header>

      <div v-show="activeTab === 'records'" class="inv-toolbar">
        <t-select v-model="assetCode" :options="assetOptions" :placeholder="t('common.allCoin')" clearable style="width: 140px" @change="refreshRecords" />
        <t-select v-model="bizType" :options="bizOptions" :placeholder="t('common.allType')" clearable style="width: 150px" @change="refreshRecords" />
        <DateRangeFilter v-model="dateRange" :default-quick="30" @change="refreshRecords" />
      </div>

      <t-table
        v-if="activeTab === 'friends'"
        :data="friendRecords"
        :columns="friendColumns"
        row-key="uid"
        table-layout="auto"
        :loading="friendLoading"
        :pagination="{ pageSize: friendPageSize, total: friendTotal, current: friendPageNum }"
        @page-change="onFriendPageChange"
      >
        <template #empty>
          <div class="inv-empty">
            <t-icon name="gift" size="28px" />
            <p>{{ t('inviteFriends.empty') }}</p>
            <t-button size="small" variant="outline" :disabled="!inviteLink" @click="copy(inviteLink)">
              {{ t('account.invite.copyLink') }}
            </t-button>
          </div>
        </template>
        <template #index="{ row }">{{ (friendPageNum - 1) * friendPageSize + friendRecords.indexOf(row) + 1 }}</template>
        <template #uid="{ row }"><span class="inv-copy" @click="copy(row.uid)">{{ row.uid }}</span></template>
        <template #createDate="{ row }">{{ dateOf(row.createDate) }}</template>
      </t-table>

      <t-table
        v-else
        :data="records"
        :columns="recordColumns"
        row-key="id"
        table-layout="auto"
        :loading="recordLoading"
        :empty="t('rebateRecord.empty')"
        :pagination="{ pageSize: recordPageSize, total: recordTotal, current: recordPageNum }"
        @page-change="onRecordPageChange"
      >
        <template #amount="{ row }"><span class="inv-amount">+{{ formatNum(row.amount) }} {{ row.assetCode || '' }}</span></template>
        <template #sourceMemberUid="{ row }">{{ row.sourceMemberUid != null ? String(row.sourceMemberUid) : '—' }}</template>
        <template #bizType="{ row }">
          <t-tag size="small" variant="outline">{{ dictText('rebateBizType', row.bizType, row.bizTypeName || row.bizType || '') || '—' }}</t-tag>
        </template>
        <template #createTime="{ row }">{{ row.createTimeShort || stripSeconds(row.createTime) }}</template>
      </t-table>
    </section>

    <!-- 返佣规则 -->
    <section class="inv-rules">
      <header class="inv-rules__head">
        <h3>{{ t('inviteRebate.ruleTitle') }}</h3>
        <p>{{ t('inviteRebate.ruleDesc', { rate: rateText }) }}</p>
      </header>
      <ol class="inv-steps">
        <li v-for="(step, index) in steps" :key="step.title" class="inv-step">
          <span class="inv-step__index">{{ index + 1 }}</span>
          <div class="inv-step__body">
            <b>{{ t(step.title) }}</b>
            <p>{{ t(step.desc, { rate: rateText }) }}</p>
          </div>
        </li>
      </ol>
    </section>

    <t-dialog v-model:visible="qrVisible" :header="t('inviteRebate.qrTitle')" :footer="false">
      <div class="inv-qr-large"><img :src="qrCodeImageUrl(inviteLink, 300)" alt="" /></div>
    </t-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { useI18n } from 'vue-i18n';
import { MessagePlugin } from 'tdesign-vue-next';
import type { PrimaryTableCol } from 'tdesign-vue-next';

import { apiData } from '@/api/http';
import { commonApi, dictApi, rebateRecordApi, settingApi, teamApi } from '@/api/modules';
import { useMemberStore } from '@/store';
import { copyText, lastNDays, qrCodeImageUrl, stripSeconds } from '@/utils/app';
import { useDictItemText } from '@/utils/dictItem';
import { formatNum } from '@/utils/format';
import DateRangeFilter from '@/components/DateRangeFilter.vue';
import PageHeader from '@/components/PageHeader.vue';

type InviteTab = 'friends' | 'records';

const { t } = useI18n();
const route = useRoute();
const router = useRouter();
const dictText = useDictItemText();
const memberStore = useMemberStore();

/* ── 邀请信息 ── */
const inviteCode = ref('');
const h5Url = ref('');
const rebateRate = ref<number | null>(null);
const qrVisible = ref(false);

const inviteLink = computed(() => {
  if (!inviteCode.value || !h5Url.value) return '';
  const base = h5Url.value.replace(/\/+$/, '');
  return `${base}/subPages/auth/register?inviteCode=${inviteCode.value}`;
});
const rateText = computed(() => {
  if (rebateRate.value == null) return '—';
  const value = Number(rebateRate.value) * 100;
  return `${Number(value.toFixed(2))}%`;
});
const steps = [
  { title: 'account.invite.step1Title', desc: 'inviteRebate.intro1' },
  { title: 'account.invite.step2Title', desc: 'inviteRebate.intro2' },
  { title: 'account.invite.step3Title', desc: 'inviteRebate.intro3' },
];

/* ── tab ── */
const tabOptions = computed(() => [
  { value: 'friends' as InviteTab, label: t('account.invite.tabFriends') },
  { value: 'records' as InviteTab, label: t('account.invite.tabRecords') },
]);
const isInviteTab = (value: unknown): value is InviteTab => value === 'friends' || value === 'records';
const initialTab = route.query.tab;
const activeTab = ref<InviteTab>(isInviteTab(initialTab) ? initialTab : 'friends');

watch(() => route.query.tab, (value) => {
  if (isInviteTab(value)) activeTab.value = value;
});

function switchTab(value: InviteTab) {
  if (activeTab.value === value) return;
  activeTab.value = value;
  router.replace({ query: { ...route.query, tab: value } });
}

/* ── 好友 ── */
const overview = ref<{ directCount?: number; todayNewDirect?: number } | null>(null);
const friendRecords = ref<any[]>([]);
const friendPageNum = ref(1);
const friendPageSize = 15;
const friendTotal = ref(0);
const friendLoading = ref(false);

const friendColumns = computed<PrimaryTableCol[]>(() => [
  { colKey: 'index', title: '#', cell: 'index' },
  { colKey: 'nickName', title: t('rebateCommon.myFriends') },
  { colKey: 'uid', title: t('rebateRecord.sourceMember'), cell: 'uid' },
  { colKey: 'createDate', title: t('secondContractCommon.openTime'), cell: 'createDate' },
]);

function dateOf(value?: string) { return value ? value.split(' ')[0] : '—'; }
function onFriendPageChange(pageInfo: { current: number }) {
  friendPageNum.value = pageInfo.current;
  loadFriends();
}

async function loadFriends() {
  friendLoading.value = true;
  try {
    const [res, ov] = await Promise.all([
      apiData(teamApi.getDirectMembers({ pageNum: friendPageNum.value, pageSize: friendPageSize })),
      apiData(teamApi.getDirectOverview()),
    ]);
    friendRecords.value = res?.content || [];
    friendTotal.value = res?.total ?? 0;
    overview.value = ov;
  } catch {
    friendRecords.value = [];
    friendTotal.value = 0;
  } finally {
    friendLoading.value = false;
  }
}

/* ── 返佣记录 ── */
const assetCode = ref<string>('');
const bizType = ref<string>('');
const dateRange = ref<string[]>([]);
const currencies = ref<any[]>([]);
const bizTypes = ref<any[]>([]);
const records = ref<any[]>([]);
const recordPageNum = ref(1);
const recordPageSize = 15;
const recordTotal = ref(0);
const recordLoading = ref(false);
const recordsInited = ref(false);

const assetOptions = computed(() => currencies.value.map((item) => ({
  label: item.currencyCode,
  value: item.currencyCode,
})));
const bizOptions = computed(() => bizTypes.value.map((item) => ({
  label: dictText('rebateBizType', item.dictItemCode, item.dictItemName),
  value: item.dictItemCode,
})));
const recordColumns = computed<PrimaryTableCol[]>(() => [
  { colKey: 'assetCode', title: t('investmentOverview.tabCurrency') },
  { colKey: 'amount', title: t('secondContractCommon.amount'), cell: 'amount', align: 'right' },
  { colKey: 'sourceMemberUid', title: t('rebateRecord.sourceMember'), cell: 'sourceMemberUid' },
  { colKey: 'bizType', title: t('rebateRecord.bizType'), cell: 'bizType' },
  { colKey: 'createTime', title: t('common.time'), cell: 'createTime' },
]);

function onRecordPageChange(pageInfo: { current: number }) {
  recordPageNum.value = pageInfo.current;
  loadRecords();
}
function refreshRecords() {
  recordPageNum.value = 1;
  loadRecords();
}

async function loadRecords() {
  recordLoading.value = true;
  try {
    if (!recordsInited.value) {
      const range = lastNDays(30);
      dateRange.value = [range.start.slice(0, 10), range.end.slice(0, 10)];
      const [cs, types] = await Promise.all([
        apiData(commonApi.findAllCurrency()),
        apiData(dictApi.findDictItemInCache('rebateBizType')),
      ]);
      currencies.value = (cs as any[]) || [];
      bizTypes.value = (types as any[]) || [];
      recordsInited.value = true;
    }
    const params: Record<string, unknown> = { pageNum: recordPageNum.value, pageSize: recordPageSize };
    if (assetCode.value) params.assetCode = assetCode.value;
    if (bizType.value) params.bizType = bizType.value;
    if (dateRange.value?.length === 2) {
      params.timeStart = `${dateRange.value[0]} 00:00:00`;
      params.timeEnd = `${dateRange.value[1]} 23:59:59`;
    }
    const res = await apiData(rebateRecordApi.findByPage(params));
    records.value = res?.content || [];
    recordTotal.value = res?.total ?? 0;
  } catch {
    records.value = [];
    recordTotal.value = 0;
  } finally {
    recordLoading.value = false;
  }
}

// 放在所有数据声明之后：immediate 会在 setup 阶段同步执行，早于此处会命中 const 的暂时性死区
watch(activeTab, (tab) => {
  if (tab === 'friends') loadFriends();
  if (tab === 'records') loadRecords();
}, { immediate: true });

/* ── 公共 ── */
function copy(value: string) {
  if (!value) return;
  copyText(value);
  MessagePlugin.success(t('common.copied'));
}

async function share() {
  if (!inviteLink.value) return;
  if (typeof navigator !== 'undefined' && navigator.share) {
    try {
      await navigator.share({ title: t('account.invite.title'), url: inviteLink.value });
      return;
    } catch (err) {
      // 用户主动取消不提示；其它失败（如浏览器不支持该上下文）降级为复制
      if ((err as DOMException)?.name === 'AbortError') return;
    }
  }
  copy(inviteLink.value);
}

onMounted(async () => {
  try { inviteCode.value = (await memberStore.ensureMemberInfo()).inviteCode || ''; }
  catch { inviteCode.value = ''; }
  try { h5Url.value = (await apiData(settingApi.getH5Url())) || ''; }
  catch { h5Url.value = ''; }
  try { rebateRate.value = await apiData(rebateRecordApi.getRebateRate()); }
  catch { rebateRate.value = null; }
});
</script>

<style scoped>
.inv-page { display: flex; flex-direction: column; gap: var(--pc-space-md); }

/* ── 邀请信息 ── */
.inv-hero {
  position: relative;
  overflow: hidden;
  display: grid;
  grid-template-columns: minmax(0, 1fr) 180px;
  gap: var(--pc-space-xl);
  padding: var(--pc-space-lg) var(--pc-space-xl);
  background: var(--pc-gradient-hero);
  border: 1px solid var(--pc-border-gold);
  border-radius: var(--pc-radius-lg);
}
.inv-hero__glow {
  position: absolute;
  inset: 0;
  pointer-events: none;
  background: radial-gradient(70% 90% at 100% 0%, rgba(var(--pc-gold-rgb), .12), transparent 70%);
}
.inv-hero__left {
  position: relative;
  display: flex;
  flex-direction: column;
  gap: var(--pc-space-md);
  min-width: 0;
}
.inv-rate-label {
  margin: 0 0 6px;
  font-size: var(--pc-font-sm);
  color: var(--pc-text-muted);
}
.inv-rate {
  font-size: var(--pc-font-3xl);
  font-weight: 600;
  line-height: 1;
  letter-spacing: -.01em;
  color: var(--pc-gold);
  font-variant-numeric: tabular-nums;
}
.inv-code-row { display: flex; align-items: center; gap: var(--pc-space-xs); }
.inv-code-box {
  display: flex;
  align-items: center;
  gap: var(--pc-space-sm);
  padding: 8px 14px;
  border-radius: var(--pc-radius-md);
  background: rgba(var(--pc-gold-rgb), .08);
  border: 1px dashed var(--pc-border-gold);
}
.inv-code-label { font-size: var(--pc-font-xs); color: var(--pc-text-muted); }
.inv-code {
  font-family: ui-monospace, SFMono-Regular, Menlo, monospace;
  font-size: var(--pc-font-lg);
  letter-spacing: .1em;
  color: var(--pc-gold);
}
.inv-icon-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 28px;
  height: 28px;
  border-radius: var(--pc-radius-sm);
  border: 1px solid var(--pc-border);
  background: var(--pc-surface-2);
  color: var(--pc-text-muted);
  cursor: pointer;
  transition: color var(--pc-transition-fast), border-color var(--pc-transition-fast);
}
.inv-icon-btn:hover:not(:disabled) { color: var(--pc-gold); border-color: var(--pc-border-gold); }
.inv-icon-btn:disabled { opacity: .4; cursor: not-allowed; }
.inv-link-row { display: flex; align-items: center; gap: var(--pc-space-xs); min-width: 0; }
.inv-link-label { flex-shrink: 0; font-size: var(--pc-font-sm); color: var(--pc-text-muted); }
.inv-link {
  flex: 1;
  min-width: 0;
  font-size: var(--pc-font-base);
  color: var(--pc-text-secondary);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.inv-actions { display: flex; align-items: center; gap: var(--pc-space-xs); }
.inv-hero__qr {
  position: relative;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: var(--pc-space-xs);
}
.inv-qr-wrap {
  padding: 10px;
  background: #fff;
  border-radius: var(--pc-radius-md);
  box-shadow: var(--pc-shadow-md);
  transition: transform var(--pc-transition), box-shadow var(--pc-transition);
}
.inv-qr-wrap:hover { transform: translateY(-2px); box-shadow: var(--pc-shadow-lg); }
.inv-qr-wrap.is-empty { background: var(--pc-surface-3); box-shadow: none; }
.inv-qr { display: block; width: 140px; height: 140px; cursor: zoom-in; }
.inv-qr--empty {
  display: flex;
  align-items: center;
  justify-content: center;
  color: var(--pc-text-dim);
  cursor: default;
}
.inv-hero__qr > span { font-size: var(--pc-font-xs); color: var(--pc-text-dim); }

/* ── 概览数据 ── */
.inv-stats {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 1px;
  background: var(--pc-border-light);
  border: 1px solid var(--pc-border);
  border-radius: var(--pc-radius-lg);
  overflow: hidden;
}
.inv-stat {
  display: flex;
  flex-direction: column;
  gap: 6px;
  padding: var(--pc-space-md) var(--pc-space-lg);
  background: var(--pc-surface);
}
.inv-stat span { font-size: var(--pc-font-sm); color: var(--pc-text-muted); }
.inv-stat b {
  font-size: var(--pc-font-2xl);
  font-weight: 600;
  line-height: 1.1;
  color: var(--pc-text-bright);
  font-variant-numeric: tabular-nums;
}
.inv-stat b.is-up { color: var(--pc-up); }
.inv-stat b.is-gold { color: var(--pc-gold); }

/* ── 列表卡片 ── */
.inv-card {
  background: var(--pc-surface);
  border: 1px solid var(--pc-border);
  border-radius: var(--pc-radius-lg);
  overflow: hidden;
}
.inv-card__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--pc-space-md);
  padding: 0 var(--pc-space-lg);
  background: var(--pc-surface-2);
  border-bottom: 1px solid var(--pc-border-light);
}
.inv-tabs { display: flex; gap: var(--pc-space-xl); }
.inv-tab {
  position: relative;
  padding: 14px 0;
  border: 0;
  background: transparent;
  color: var(--pc-text-muted);
  font-size: var(--pc-font-md);
  font-weight: 500;
  cursor: pointer;
  transition: color var(--pc-transition-fast);
}
.inv-tab:hover { color: var(--pc-text-bright); }
.inv-tab.is-active { color: var(--pc-gold); }
.inv-tab.is-active::after {
  content: '';
  position: absolute;
  left: 0;
  right: 0;
  bottom: -1px;
  height: 2px;
  border-radius: 1px;
  background: var(--pc-gold);
}
.inv-total { font-size: var(--pc-font-sm); color: var(--pc-text-dim); font-variant-numeric: tabular-nums; }
.inv-toolbar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: var(--pc-space-sm);
  padding: var(--pc-space-sm) var(--pc-space-lg);
  border-bottom: 1px solid var(--pc-border-light);
}
.inv-card :deep(.t-table th) { height: 44px; }
.inv-card :deep(.t-table td) { height: 56px; }
.inv-amount { color: var(--pc-up); font-variant-numeric: tabular-nums; }
.inv-copy { cursor: pointer; color: var(--pc-gold); font-variant-numeric: tabular-nums; }
.inv-empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: var(--pc-space-sm);
  padding: var(--pc-space-xl) 0;
  color: var(--pc-text-dim);
  font-size: var(--pc-font-base);
}
.inv-empty :deep(.t-icon) { color: var(--pc-text-dim); }

/* ── 返佣规则 ── */
.inv-rules {
  padding: var(--pc-space-lg);
  background: var(--pc-surface);
  border: 1px solid var(--pc-border);
  border-radius: var(--pc-radius-lg);
}
.inv-rules__head {
  display: flex;
  align-items: baseline;
  flex-wrap: wrap;
  gap: var(--pc-space-sm);
  margin-bottom: var(--pc-space-md);
  padding-bottom: var(--pc-space-md);
  border-bottom: 1px solid var(--pc-border-light);
}
.inv-rules__head h3 {
  margin: 0;
  font-size: var(--pc-font-md);
  font-weight: 600;
  color: var(--pc-text-bright);
}
.inv-rules__head p {
  margin: 0;
  font-size: var(--pc-font-sm);
  color: var(--pc-text-muted);
}
.inv-steps {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: var(--pc-space-lg);
  margin: 0;
  padding: 0;
  list-style: none;
}
.inv-step { display: flex; gap: var(--pc-space-sm); }
.inv-step__index {
  flex-shrink: 0;
  width: 24px;
  height: 24px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: var(--pc-font-sm);
  font-weight: 600;
  color: var(--pc-bg);
  background: linear-gradient(135deg, var(--pc-gold), var(--pc-gold-deep));
}
.inv-step__body { min-width: 0; }
.inv-step__body b { display: block; margin-bottom: 4px; font-size: var(--pc-font-md); font-weight: 600; color: var(--pc-text); }
.inv-step__body p { margin: 0; font-size: var(--pc-font-sm); line-height: 1.7; color: var(--pc-text-muted); }

.inv-qr-large { display: flex; justify-content: center; padding: var(--pc-space-sm); }

@media (max-width: 960px) {
  .inv-hero { grid-template-columns: 1fr; }
  .inv-hero__qr { align-items: flex-start; }
  .inv-steps { grid-template-columns: 1fr; gap: var(--pc-space-md); }
}
@media (max-width: 720px) {
  .inv-stats { grid-template-columns: 1fr; }
}
</style>

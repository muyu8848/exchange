<template>
  <t-dialog
    v-model:visible="innerVisible"
    :header="t('c2cAppeal.title')"
    width="600px"
    placement="center"
    :confirm-btn="{ content: confirmText, disabled: !canSubmit, loading: submitting }"
    :cancel-btn="t('common.close')"
    @confirm="submit"
  >
    <div class="appeal-body">
      <div class="notice">
        <div v-for="i in 3" :key="i">
          • {{ i === 3 ? t('c2cAppeal.notice3', { minutes: appealIntervalMinutes }) : t(`c2cAppeal.notice${i}`) }}
        </div>
      </div>

      <div v-if="loading" class="skeleton">
        <div v-for="i in 3" :key="i" class="skeleton__line" />
      </div>

      <div v-else-if="loadError" class="state">
        <div class="state__title">{{ t('c2cAppeal.loadFail') }}</div>
        <div class="state__desc">{{ t('c2cAppeal.loadFailDesc') }}</div>
        <t-button variant="outline" size="small" @click="loadData">{{ t('common.reload') }}</t-button>
      </div>

      <template v-else>
        <div class="summary">
          <div class="summary__head">
            <span class="role-badge">{{ isBuyer ? t('c2cAppeal.roleBuyer') : t('c2cAppeal.roleSeller') }}</span>
            <span class="summary__status">{{ statusText }}</span>
          </div>
          <div class="summary__amount">
            <b>{{ order?.fiatAmount ?? '--' }}</b><span>{{ order?.fiatCode || '' }}</span>
          </div>
          <div class="summary__grid">
            <div>
              <span class="summary__label">{{ t('c2cAppeal.tradeAmount') }}</span>
              <b>{{ order?.amount ?? '--' }} {{ order?.assetCode || '' }}</b>
            </div>
            <div>
              <span class="summary__label">{{ t('c2cCommon.trader') }}</span>
              <b>{{ counterparty }}</b>
            </div>
            <div class="full">
              <span class="summary__label">{{ t('c2cCommon.orderNo') }}</span>
              <b class="copyable" @click="copyOrderNo">{{ order?.orderNo || orderId }} <small>{{ t('common.copy') }}</small></b>
            </div>
          </div>
        </div>

        <div class="section-title">{{ t('c2cAppeal.reasonLabel') }}</div>
        <div v-if="!reasons.length" class="empty-hint">{{ t('common.noData') }}</div>
        <div class="reason-list">
          <button
            v-for="item in reasons"
            :key="item.code"
            type="button"
            :class="{ active: selected === item.code }"
            @click="selected = item.code"
          >
            <span class="radio" :class="{ checked: selected === item.code }" />
            <span class="reason-body">
              <span class="reason-name">{{ item.name }}</span>
              <span v-if="item.hint" class="reason-hint">{{ item.hint }}</span>
            </span>
          </button>
        </div>
      </template>
    </div>
  </t-dialog>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue';
import { useI18n } from 'vue-i18n';
import { MessagePlugin } from 'tdesign-vue-next';

import { apiData } from '@/api/http';
import { c2cApi, dictApi, settingApi } from '@/api/modules';
import { useDictItemText } from '@/utils/dictItem';
import { copyText } from '@/utils/app';

const props = defineProps<{
  visible: boolean;
  orderId: string;
  order: any;
  isBuyer: boolean;
}>();

const emit = defineEmits<{
  (e: 'update:visible', value: boolean): void;
  (e: 'done'): void;
}>();

const { t } = useI18n();
const dictText = useDictItemText();

/** 申诉理由补充说明：用显式映射，避免动态拼 key 拼错 */
const APPEAL_HINT_KEYS: Record<string, string> = {
  OVER_PAID: 'c2cAppeal.hintOverPaid',
  BUYER_UNPAID: 'c2cAppeal.hintBuyerUnpaid',
  NON_OWNER_ACCOUNT: 'c2cAppeal.hintNonOwnerAccount',
};

const selected = ref('');
const submitting = ref(false);
const loading = ref(false);
const loadError = ref(false);
const appealTypeDict = ref<{ dictItemCode: string; dictItemName: string }[]>([]);
const allowedCodes = ref<string[]>([]);
const appealIntervalMinutes = ref(5);

const innerVisible = computed({
  get: () => props.visible,
  set: (value: boolean) => emit('update:visible', value),
});
const reasons = computed(() => appealTypeDict.value
  .filter((item) => allowedCodes.value.includes(item.dictItemCode))
  .map((item) => ({
    code: item.dictItemCode,
    name: dictText('c2cAppealType', item.dictItemCode, item.dictItemName),
    hint: APPEAL_HINT_KEYS[item.dictItemCode] ? t(APPEAL_HINT_KEYS[item.dictItemCode]) : '',
  })));
const statusText = computed(() => dictText('c2cOrderStatus', props.order?.status, props.order?.statusName));
const counterparty = computed(() => (props.isBuyer
  ? props.order?.sellerNickName || t('c2cCommon.seller')
  : props.order?.buyerNickName || t('c2cCommon.buyer')));
const canSubmit = computed(() => !!selected.value && !submitting.value && !loading.value && !loadError.value);
const confirmText = computed(() => {
  if (submitting.value) return t('common.submitting');
  return selected.value ? t('c2cAppeal.submit') : t('c2cAppeal.selectReason');
});

watch(() => props.visible, (visible) => {
  if (!visible) return;
  selected.value = '';
  void loadData();
});

async function loadData() {
  if (!props.orderId) {
    loading.value = false;
    loadError.value = true;
    return;
  }
  loading.value = true;
  loadError.value = false;
  try {
    const [types, allowed, setting] = await Promise.all([
      apiData(dictApi.findDictItemInCache('c2cAppealType')),
      apiData(c2cApi.getAllowedAppealTypes(props.orderId)),
      apiData(settingApi.getC2cSetting()).catch(() => null),
    ]);
    appealTypeDict.value = (types as any[]) || [];
    allowedCodes.value = (allowed as string[]) || [];
    const minutes = Number((setting as any)?.appealIntervalMinutes);
    appealIntervalMinutes.value = minutes > 0 ? minutes : 5;
  } catch {
    loadError.value = true;
  } finally {
    loading.value = false;
  }
}

async function copyOrderNo() {
  const value = String(props.order?.orderNo || props.orderId || '');
  if (!value) return;
  await copyText(value);
  MessagePlugin.success(t('common.copied'));
}

async function submit() {
  if (!canSubmit.value) return;
  submitting.value = true;
  try {
    await apiData(c2cApi.initiateAppeal({ orderId: props.orderId, appealType: selected.value }));
    MessagePlugin.success(t('c2cAppeal.submitted'));
    innerVisible.value = false;
    emit('done');
  } catch {
    // apiData 已弹出后端错误提示（如申诉间隔限制），此处仅避免未处理的 Promise rejection
  } finally {
    submitting.value = false;
  }
}
</script>

<style scoped>
.appeal-body { max-height: 56vh; overflow-y: auto; }
.notice {
  padding: 12px 14px;
  margin-bottom: 16px;
  border-radius: 8px;
  background: rgba(var(--pc-gold-rgb), 0.06);
  border: 1px solid var(--pc-border-light);
  font-size: 12px;
  color: var(--pc-text-muted);
  line-height: 1.9;
}
.skeleton { display: flex; flex-direction: column; gap: 12px; }
.skeleton__line {
  height: 14px;
  border-radius: 6px;
  background: linear-gradient(90deg, var(--pc-surface-2) 25%, var(--pc-surface-3) 50%, var(--pc-surface-2) 75%);
  background-size: 200% 100%;
  animation: appeal-shimmer 1.4s infinite;
}
@keyframes appeal-shimmer {
  0% { background-position: 100% 0; }
  100% { background-position: -100% 0; }
}
.state {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 10px;
  padding: 32px 16px;
  text-align: center;
}
.state__title { font-size: 14px; color: var(--pc-text); }
.state__desc { font-size: 12px; color: var(--pc-text-dim); }
.summary {
  padding: 14px 16px;
  border: 1px solid var(--pc-border);
  border-radius: 10px;
  background: var(--pc-surface-3);
}
.summary__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 10px;
}
.role-badge {
  padding: 2px 10px;
  border-radius: 999px;
  font-size: 11px;
  color: var(--pc-gold);
  background: rgba(var(--pc-gold-rgb), 0.1);
  border: 1px solid var(--pc-border-gold);
}
.summary__status { font-size: 12px; color: var(--pc-text-muted); }
.summary__amount {
  display: flex;
  align-items: baseline;
  gap: 6px;
  margin-bottom: 12px;
}
.summary__amount b {
  font-size: 26px;
  font-weight: 600;
  color: var(--pc-text-bright);
  letter-spacing: -0.01em;
}
.summary__amount span { font-size: 13px; color: var(--pc-text-secondary); }
.summary__grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 10px 16px;
  padding-top: 10px;
  border-top: 1px solid var(--pc-border-light);
}
.summary__grid > div { display: flex; flex-direction: column; gap: 4px; font-size: 13px; }
.summary__grid > div.full { grid-column: 1 / -1; }
.summary__grid b { color: var(--pc-text); font-weight: 500; }
.summary__label { font-size: 11px; color: var(--pc-text-dim); }
.copyable { cursor: pointer; word-break: break-all; }
.copyable small { margin-left: 6px; color: var(--pc-gold); font-size: 11px; }
.section-title {
  margin: 18px 0 10px;
  font-size: 13px;
  font-weight: 600;
  color: var(--pc-gold);
}
.empty-hint { padding: 16px 0; font-size: 13px; color: var(--pc-text-dim); }
.reason-list { display: flex; flex-direction: column; gap: 10px; }
.reason-list button {
  display: flex;
  align-items: flex-start;
  gap: 10px;
  padding: 12px 14px;
  border: 1px solid var(--pc-border);
  background: var(--pc-surface-3);
  color: var(--pc-text);
  border-radius: 8px;
  cursor: pointer;
  text-align: left;
  transition: border-color var(--pc-transition-fast), background var(--pc-transition-fast);
}
.reason-list button:hover { border-color: var(--pc-border-gold); }
.reason-list button.active {
  border-color: var(--pc-gold);
  background: rgba(var(--pc-gold-rgb), 0.06);
}
.radio {
  flex-shrink: 0;
  width: 14px;
  height: 14px;
  margin-top: 3px;
  border-radius: 50%;
  border: 1.5px solid var(--pc-text-dim);
  box-sizing: border-box;
  transition: border-color var(--pc-transition-fast);
}
.radio.checked {
  border-color: var(--pc-gold);
  background: radial-gradient(circle, var(--pc-gold) 0%, var(--pc-gold) 38%, transparent 42%);
}
.reason-body { display: flex; flex-direction: column; gap: 4px; min-width: 0; }
.reason-name { font-size: 13px; color: var(--pc-text); }
.reason-hint { font-size: 12px; color: var(--pc-text-dim); }
</style>

<template>
  <div>
    <PageHeader
      :title="t('realName.title')"
      :description="status === '3' ? '' : t('realName.formDesc')"
      :breadcrumbs="breadcrumbs"
    />

    <div v-if="status !== '3'" class="steps-bar">
      <div class="pc-steps">
        <div
          class="pc-steps__item"
          :class="{ 'is-active': activeStep === 1, 'is-done': activeStep > 1 }"
        >
          <span class="pc-steps__no">
            <t-icon v-if="activeStep > 1" name="check" />
            <template v-else>1</template>
          </span>
          {{ t('realName.stepSubmit') }}
        </div>
        <span class="pc-steps__line" />
        <div
          class="pc-steps__item"
          :class="{ 'is-active': activeStep === 2, 'is-done': activeStep > 2 }"
        >
          <span class="pc-steps__no">
            <t-icon v-if="activeStep > 2" name="check" />
            <template v-else>2</template>
          </span>
          {{ t('realName.stepReview') }}
        </div>
        <span class="pc-steps__line" />
        <div class="pc-steps__item" :class="{ 'is-active': activeStep === 3 }">
          <span class="pc-steps__no">3</span>
          {{ t('realName.stepDone') }}
        </div>
      </div>
    </div>

    <t-loading v-if="pageLoading" size="large" class="loading" />

    <div v-else class="pc-form-layout">
      <section class="pc-form-card">
        <header class="pc-form-card__head">
          <span class="pc-form-card__title">
            <t-icon name="user" />
            {{ status === '3' || status === '2' ? t('realName.cardTitle') : t('realName.formTitle') }}
          </span>
          <span class="pc-form-status" :class="badgeClass">{{ badgeText }}</span>
        </header>

        <!-- 审核中 -->
        <div v-if="status === '2'" class="pc-form-card__body">
          <div class="state-box">
            <t-icon name="time-filled" class="state-box__icon pending" />
            <p class="state-box__title">{{ statusName || t('realName.title') }}</p>
            <p class="state-box__desc">{{ t('realName.pendingDesc') }}</p>
          </div>
          <div class="info-list">
            <div class="info-row">
              <span class="info-row__label">{{ t('realName.name') }}</span>
              <span class="info-row__value">{{ authInfo.realName || '--' }}</span>
            </div>
            <div class="info-row">
              <span class="info-row__label">{{ t('realName.idTypeLabel') }}</span>
              <span class="info-row__value">{{ idTypeText || '--' }}</span>
            </div>
            <div class="info-row">
              <span class="info-row__label">{{ t('realName.submitTime') }}</span>
              <span class="info-row__value">{{ authInfo.createTime || '--' }}</span>
            </div>
          </div>
          <p class="pc-field-hint">{{ t('realName.pendingTip') }}</p>
        </div>

        <!-- 已通过 -->
        <div v-else-if="status === '3'" class="pc-form-card__body">
          <div class="state-box">
            <t-icon name="check-circle-filled" class="state-box__icon passed" />
            <p class="state-box__title">{{ t('realName.passedDesc') }}</p>
          </div>
          <div class="info-list">
            <div class="info-row">
              <span class="info-row__label">{{ t('realName.name') }}</span>
              <span class="info-row__value">{{ authInfo.realName || '--' }}</span>
            </div>
            <div class="info-row">
              <span class="info-row__label">{{ t('realName.idTypeLabel') }}</span>
              <span class="info-row__value">{{ idTypeText || '--' }}</span>
            </div>
            <div class="info-row">
              <span class="info-row__label">{{ t('realName.idNumberMasked') }}</span>
              <span class="info-row__value">{{ authInfo.idNumberMasked || '--' }}</span>
            </div>
            <div class="info-row">
              <span class="info-row__label">{{ t('realName.authStatus') }}</span>
              <span class="info-row__value">{{ statusName || '--' }}</span>
            </div>
            <div class="info-row">
              <span class="info-row__label">{{ t('realName.authTime') }}</span>
              <span class="info-row__value">{{ authInfo.passedTime || '--' }}</span>
            </div>
          </div>
        </div>

        <!-- 未通过 -->
        <div v-else-if="isRejected && !showForm" class="pc-form-card__body">
          <div class="reject-box">
            <div class="reject-box__head">
              <t-icon name="close-circle-filled" class="reject-box__icon" />
              <span>{{ t('realName.rejectedTitle') }}</span>
            </div>
            <p class="reject-box__desc">{{ t('realName.rejectedDesc') }}</p>
            <div class="info-row">
              <span class="info-row__label">{{ t('realName.rejectReason') }}</span>
              <span class="info-row__value">{{ authInfo.failReason || '--' }}</span>
            </div>
            <div class="info-row">
              <span class="info-row__label">{{ t('realName.rejectTime') }}</span>
              <span class="info-row__value">{{ authInfo.createTime || '--' }}</span>
            </div>
          </div>
        </div>

        <!-- 提交资料 -->
        <div v-else class="pc-form-card__body">
          <t-form label-align="top">
            <div class="section-title">{{ t('realName.basicInfo') }}</div>
            <div class="pc-form-grid">
              <t-form-item :label="t('realName.idTypeLabel')">
                <t-select :value="idType" :options="idTypeOptions" @change="onIdTypeChange" />
              </t-form-item>
              <t-form-item :label="t('realName.realNameLabel')">
                <t-input v-model="realName" :placeholder="t('realName.namePlaceholder')" :maxlength="20" clearable />
              </t-form-item>
              <t-form-item :label="t('realName.idNumberLabel')">
                <t-input
                  v-model="idNumber"
                  :placeholder="t('realName.idNumberPlaceholder')"
                  :maxlength="idType === 'idCard' ? 18 : 32"
                  clearable
                />
              </t-form-item>
              <t-form-item v-if="needExpiry" :label="t('realName.expiryDateLabel')">
                <t-date-picker
                  v-model="expiryDate"
                  :placeholder="t('realName.expiryDatePlaceholder')"
                  value-type="YYYY-MM-DD"
                  style="width: 100%"
                />
              </t-form-item>
            </div>

            <div class="section-title">{{ t('realName.idPhoto') }}</div>
            <p class="photo-tip">{{ t('realName.photoTip') }}</p>
            <div class="upload-grid">
              <UploadTile
                v-model="pic1Preview"
                :label="t(`realName.idType.${idType}.frontLabel`)"
                :hint="t(`realName.idType.${idType}.frontHint`)"
                :disabled="submitting"
                @preview="openPreview"
                @error="onUploadError"
              />
              <UploadTile
                v-if="needBackSide"
                v-model="pic2Preview"
                :label="t(`realName.idType.${idType}.backLabel`)"
                :hint="t(`realName.idType.${idType}.backHint`)"
                :disabled="submitting"
                @preview="openPreview"
                @error="onUploadError"
              />
            </div>
            <p class="warning-tip">{{ t('realName.warningTip') }}</p>
          </t-form>
        </div>

        <footer class="pc-form-card__actions">
          <t-button variant="outline" @click="router.push('/account/security')">
            {{ t('account.security.backToSecurity') }}
          </t-button>
          <t-button
            v-if="isRejected && !showForm"
            theme="primary"
            @click="showForm = true"
          >
            {{ t('realName.resubmit') }}
          </t-button>
          <t-button
            v-else-if="status !== '2' && status !== '3'"
            theme="primary"
            :loading="submitting"
            :disabled="!canSubmit"
            @click="submit"
          >
            {{ submitting ? t('common.submitting') : t('realName.submit') }}
          </t-button>
        </footer>
      </section>

      <SecurityTipsCard :title="t('realName.tipsTitle')" :items="tips" />
    </div>

    <t-dialog v-model:visible="previewVisible" :header="t('realName.previewImage')" :footer="false" width="560px">
      <div class="image-preview">
        <img :src="previewUrl" alt="" />
      </div>
    </t-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue';
import { useRouter } from 'vue-router';
import { useI18n } from 'vue-i18n';
import { MessagePlugin } from 'tdesign-vue-next';

import { apiData } from '@/api/http';
import { memberApi } from '@/api/modules';
import type { MyAuthenticationInfo } from '@/api/types';
import { useMemberStore } from '@/store';
import { isValidRealName } from '@/utils/app';
import { securityCrumbs } from '@/config/accountNav';
import PageHeader from '@/components/PageHeader.vue';
import SecurityTipsCard from '@/components/SecurityTipsCard.vue';
import UploadTile from '@/components/UploadTile.vue';

const { t, te } = useI18n();
const router = useRouter();
const memberStore = useMemberStore();

const breadcrumbs = computed(() => securityCrumbs(t, t('realName.title')));

const pageLoading = ref(true);
const submitting = ref(false);
const showForm = ref(false);
const authInfo = ref<Partial<MyAuthenticationInfo>>({});
const idType = ref<'idCard' | 'passport' | 'driverLicense'>('idCard');
const realName = ref('');
const idNumber = ref('');
const expiryDate = ref('');
const pic1Preview = ref('');
const pic2Preview = ref('');
const previewVisible = ref(false);
const previewUrl = ref('');

const status = computed(() => String(authInfo.value.status || ''));
const statusName = computed(() => authInfo.value.statusName || '');
const isRejected = computed(() => !!authInfo.value.failReason && status.value !== '2' && status.value !== '3');
const needExpiry = computed(() => idType.value !== 'idCard');
const needBackSide = computed(() => idType.value !== 'passport');
const activeStep = computed(() => {
  if (status.value === '3') return 3;
  if (status.value === '2') return 2;
  return 1;
});
const badgeText = computed(() => {
  if (status.value === '3') return t('realName.badgePassed');
  if (status.value === '2') return t('realName.badgePending');
  if (isRejected.value) return t('realName.badgeRejected');
  return t('realName.badgeNone');
});
const badgeClass = computed(() => {
  if (status.value === '3') return 'pc-form-status--ok';
  if (status.value === '2') return 'pc-form-status--warn';
  if (isRejected.value) return 'pc-form-status--muted';
  return 'pc-form-status--muted';
});
const idTypeOptions = computed(() => [
  { label: t('dictItem.idType.idCard'), value: 'idCard' },
  { label: t('dictItem.idType.passport'), value: 'passport' },
  { label: t('dictItem.idType.driverLicense'), value: 'driverLicense' },
]);
/** 证件类型文案：优先走前端多语言字典，字典缺失时才回退后端返回的名称 */
const idTypeText = computed(() => {
  const { idType, idTypeName } = authInfo.value;
  const key = `dictItem.idType.${idType}`;
  if (idType && te(key)) return t(key);
  return idTypeName || '';
});
const canSubmit = computed(() =>
  isValidRealName(realName.value)
  && !!idNumber.value.trim()
  && (!needExpiry.value || !!expiryDate.value)
  && !!pic1Preview.value
  && (!needBackSide.value || !!pic2Preview.value)
  && !submitting.value,
);
const tips = computed(() => [1, 2, 3].map((index) => t(`realName.tip${index}`)));

onMounted(loadAuthInfo);

async function loadAuthInfo() {
  pageLoading.value = true;
  try {
    authInfo.value = (await apiData(memberApi.getMyAuthenticationInfo())) || {};
  } catch {
    authInfo.value = {};
  } finally {
    pageLoading.value = false;
  }
}

function onIdTypeChange(value: 'idCard' | 'passport' | 'driverLicense') {
  idType.value = value;
  pic2Preview.value = '';
  if (value === 'idCard') expiryDate.value = '';
}

function openPreview(url: string) {
  previewUrl.value = url;
  previewVisible.value = true;
}

function onUploadError(message: string) {
  MessagePlugin.error(message);
}

async function submit() {
  if (!canSubmit.value) return;
  if (!isValidRealName(realName.value)) {
    MessagePlugin.warning(t('realName.enterName'));
    return;
  }
  if (!idNumber.value.trim()) {
    MessagePlugin.warning(t('realName.enterIdNumber'));
    return;
  }
  if (needExpiry.value && !expiryDate.value) {
    MessagePlugin.warning(t('realName.enterExpiryDate'));
    return;
  }
  submitting.value = true;
  try {
    await apiData(memberApi.submitAuthenticationInfo({
      idType: idType.value,
      realName: realName.value.trim(),
      idNumber: idNumber.value.trim().toUpperCase(),
      identityCardPic1: pic1Preview.value,
      identityCardPic2: needBackSide.value ? pic2Preview.value : '',
      ...(needExpiry.value ? { expiryDate: expiryDate.value } : {}),
    }));
    MessagePlugin.success(t('realName.submitted'));
    showForm.value = false;
    await loadAuthInfo();
    memberStore.clearMemberInfo();
  } finally {
    submitting.value = false;
  }
}
</script>

<style scoped>
.steps-bar {
  padding: var(--pc-space-md) var(--pc-space-lg);
  margin-bottom: var(--pc-space-lg);
  background: var(--pc-surface);
  border: 1px solid var(--pc-border);
  border-radius: var(--pc-radius-lg);
}
.steps-bar .pc-steps {
  margin-bottom: 0;
}
.loading {
  display: flex;
  justify-content: center;
  padding: 80px 0;
}
.section-title {
  margin: 0 0 var(--pc-space-md);
  color: var(--pc-gold);
  font-size: var(--pc-font-sm);
  font-weight: 600;
}
.pc-form-grid + .section-title {
  margin-top: var(--pc-space-lg);
}
.photo-tip {
  margin: -8px 0 var(--pc-space-md);
  color: var(--pc-text-dim);
  font-size: var(--pc-font-xs);
}
.upload-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--pc-space-md);
}
.warning-tip {
  margin: var(--pc-space-md) 0 0;
  color: var(--pc-gold);
  font-size: var(--pc-font-xs);
}
.state-box {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;
  padding: var(--pc-space-lg) 0 var(--pc-space-xl);
  text-align: center;
}
.state-box__icon {
  font-size: 44px;
}
.state-box__icon.pending { color: var(--pc-gold); }
.state-box__icon.passed { color: var(--pc-up); }
.state-box__title {
  margin: 8px 0 0;
  font-size: var(--pc-font-lg);
  font-weight: 600;
  color: var(--pc-text-bright);
}
.state-box__desc {
  margin: 0;
  max-width: 460px;
  font-size: var(--pc-font-sm);
  line-height: 1.7;
  color: var(--pc-text-muted);
}
.info-list {
  border-top: 1px solid var(--pc-border);
}
.info-row {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: var(--pc-space-md);
  padding: 12px 0;
  border-bottom: 1px solid var(--pc-border);
  font-size: var(--pc-font-sm);
}
.info-row__label {
  color: var(--pc-text-muted);
  white-space: nowrap;
}
.info-row__value {
  color: var(--pc-text);
  text-align: right;
  word-break: break-all;
}
.reject-box__head {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: var(--pc-space-sm);
  color: var(--pc-down);
  font-size: var(--pc-font-md);
  font-weight: 600;
}
.reject-box__icon {
  font-size: 18px;
}
.reject-box__desc {
  margin: 0 0 var(--pc-space-md);
  font-size: var(--pc-font-sm);
  line-height: 1.7;
  color: var(--pc-text-muted);
}
.image-preview {
  display: flex;
  justify-content: center;
}
.image-preview img {
  max-width: 100%;
  max-height: 70vh;
  border-radius: var(--pc-radius-md);
}
@media (max-width: 720px) {
  .upload-grid {
    grid-template-columns: minmax(0, 1fr);
  }
}
</style>

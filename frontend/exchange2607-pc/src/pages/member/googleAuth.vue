<template>
  <div>
    <PageHeader
      :title="t('settings.googleAuth')"
      :description="isBound ? t('googleAuth.enabledDesc') : t('googleAuth.setupDesc')"
      :breadcrumbs="breadcrumbs"
    />

    <t-loading v-if="pageLoading" size="large" class="loading" />

    <div v-else class="pc-form-layout">
      <section class="pc-form-card">
        <header class="pc-form-card__head">
          <span class="pc-form-card__title">
            <t-icon name="secured" />
            {{ t('googleAuth.cardTitle') }}
          </span>
          <span class="pc-form-status" :class="isBound ? 'pc-form-status--ok' : 'pc-form-status--muted'">
            {{ isBound ? t('googleAuth.badgeOn') : t('googleAuth.badgeOff') }}
          </span>
        </header>

        <div v-if="isBound" class="pc-form-card__body">
          <div class="info-list">
            <div class="info-row">
              <span class="info-row__label">{{ t('googleAuth.boundAccount') }}</span>
              <span class="info-row__value">{{ memberInfo.uid || '--' }}</span>
            </div>
            <div class="info-row">
              <span class="info-row__label">{{ t('googleAuth.boundTime') }}</span>
              <span class="info-row__value">{{ memberInfo.googleAuthBindTime || '--' }}</span>
            </div>
          </div>
          <p class="pc-field-hint">{{ t('googleAuth.changeTip') }}</p>
        </div>

        <div v-else class="pc-form-card__body">
          <div class="pc-steps">
            <div class="pc-steps__item is-active">
              <span class="pc-steps__no">1</span>{{ t('googleAuth.stepScan') }}
            </div>
            <span class="pc-steps__line" />
            <div class="pc-steps__item">
              <span class="pc-steps__no">2</span>{{ t('googleAuth.stepVerify') }}
            </div>
          </div>

          <div class="setup-grid">
            <div class="setup-qr">
              <div class="qr-box">
                <img v-if="qrUrl" :src="qrUrl" width="180" height="180" alt="Google Authenticator QR" />
              </div>
              <p class="setup-qr__tip">{{ t('googleAuth.scanTip') }}</p>
            </div>

            <div class="setup-form">
              <div class="info-row">
                <span class="info-row__label">{{ t('googleAuth.accountLabel') }}</span>
                <span class="info-row__value">{{ memberInfo.uid || '--' }}</span>
              </div>

              <button type="button" class="secret-toggle" @click="secretOpen = !secretOpen">
                <span>{{ t('googleAuth.secretLabel') }}</span>
                <t-icon :name="secretOpen ? 'chevron-up' : 'chevron-down'" />
              </button>
              <div v-if="secretOpen" class="secret-box">
                <code class="secret-box__value">{{ googleSecretKey || '--' }}</code>
                <t-button size="small" variant="text" @click="copySecret">
                  <template #icon><t-icon name="copy" /></template>
                  {{ t('common.copy') }}
                </t-button>
              </div>

              <p class="pc-field-hint">{{ t('googleAuth.setupHint') }}</p>
              <OtpInput v-model="googleVerCode" />
            </div>
          </div>
        </div>

        <footer class="pc-form-card__actions">
          <t-button variant="outline" @click="goBack">{{ t('account.security.backToSecurity') }}</t-button>
          <t-button
            v-if="!isBound"
            theme="primary"
            :loading="loading"
            :disabled="googleVerCode.length !== 6"
            @click="submit"
          >
            {{ loading ? t('common.verifying') : t('common.confirmBind') }}
          </t-button>
        </footer>
      </section>

      <SecurityTipsCard :title="t('googleAuth.tipsTitle')" :items="tips" />
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue';
import { useRouter } from 'vue-router';
import { useI18n } from 'vue-i18n';
import { MessagePlugin } from 'tdesign-vue-next';

import { apiData } from '@/api/http';
import { memberApi } from '@/api/modules';
import { useMemberStore } from '@/store';
import { copyText, googleAuthOtpUrl, qrCodeImageUrl } from '@/utils/app';
import { securityCrumbs } from '@/config/accountNav';
import PageHeader from '@/components/PageHeader.vue';
import OtpInput from '@/components/OtpInput.vue';
import SecurityTipsCard from '@/components/SecurityTipsCard.vue';

const { t } = useI18n();
const router = useRouter();
const memberStore = useMemberStore();
const memberInfo = computed(() => memberStore.memberInfo);
const breadcrumbs = computed(() => securityCrumbs(t, t('settings.googleAuth')));

const pageLoading = ref(true);
const loading = ref(false);
const secretOpen = ref(false);
const googleSecretKey = ref('');
const googleVerCode = ref('');

// 验证码只保留数字：type=text 避免 number 输入框的上下箭头，并保证 v-model 始终是字符串
watch(googleVerCode, (value) => {
  const digits = String(value ?? '').replace(/\D/g, '').slice(0, 6);
  if (digits !== value) googleVerCode.value = digits;
});

const isBound = computed(() => !!memberInfo.value.googleAuthBindTime);
const qrUrl = computed(() => (googleSecretKey.value
  ? qrCodeImageUrl(googleAuthOtpUrl(String(memberInfo.value.uid || ''), googleSecretKey.value), 180)
  : ''));
const tips = computed(() => [1, 2, 3].map((index) => t(`googleAuth.tip${index}`)));

onMounted(async () => {
  try {
    await memberStore.ensureMemberInfo(true);
    if (!isBound.value) {
      googleSecretKey.value = await apiData(memberApi.generateGoogleSecretKey());
    }
  } finally {
    pageLoading.value = false;
  }
});

async function copySecret() {
  await copyText(googleSecretKey.value);
  MessagePlugin.success(t('googleAuth.keyCopied'));
}

async function submit() {
  if (loading.value || googleVerCode.value.length !== 6) return;
  loading.value = true;
  try {
    await apiData(memberApi.bindGoogleAuth({
      googleSecretKey: googleSecretKey.value,
      googleVerCode: String(googleVerCode.value ?? '').trim(),
    }));
    MessagePlugin.success(t('common.bindSuccess'));
    memberStore.refreshMemberInfo().catch(() => {});
    await new Promise((resolve) => setTimeout(resolve, 1500));
    goBack();
  } finally {
    loading.value = false;
  }
}

function goBack() {
  router.push('/account/security');
}
</script>

<style scoped>
.loading {
  display: flex;
  justify-content: center;
  padding: 80px 0;
}
.setup-grid {
  display: grid;
  grid-template-columns: 220px minmax(0, 1fr);
  gap: var(--pc-space-lg);
  align-items: start;
}
.setup-qr {
  text-align: center;
}
.qr-box {
  display: inline-flex;
  padding: 12px;
  background: #fff;
  border: 1px solid var(--pc-border);
  border-radius: var(--pc-radius-md);
}
.qr-box img {
  display: block;
  width: 180px;
  height: 180px;
}
.setup-qr__tip {
  margin: 10px 0 0;
  font-size: var(--pc-font-xs);
  line-height: 1.6;
  color: var(--pc-text-muted);
}
.setup-form {
  min-width: 0;
}
.info-list {
  margin-bottom: var(--pc-space-md);
}
.info-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--pc-space-md);
  padding: 10px 0;
  border-bottom: 1px solid var(--pc-border);
  font-size: var(--pc-font-sm);
}
.info-row__label {
  color: var(--pc-text-muted);
}
.info-row__value {
  color: var(--pc-text);
  word-break: break-all;
  text-align: right;
}
.secret-toggle {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  width: 100%;
  padding: 8px 0;
  border: none;
  background: transparent;
  color: var(--pc-gold);
  font-size: var(--pc-font-sm);
  cursor: pointer;
  text-align: left;
}
.secret-box {
  display: flex;
  align-items: center;
  gap: var(--pc-space-sm);
  padding: 8px 12px;
  margin-bottom: var(--pc-space-sm);
  background: var(--pc-surface-3);
  border: 1px solid var(--pc-border);
  border-radius: var(--pc-radius-md);
}
.secret-box__value {
  flex: 1;
  min-width: 0;
  font-family: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace;
  font-size: var(--pc-font-sm);
  color: var(--pc-text);
  word-break: break-all;
}
@media (max-width: 720px) {
  .setup-grid {
    grid-template-columns: minmax(0, 1fr);
  }
  .setup-qr {
    text-align: left;
  }
}
</style>

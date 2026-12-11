<template>
  <div class="auth-page">
    <div class="auth-card">
      <div class="auth-card__header">
        <h1>{{ t('forgetPwd.title') }}</h1>
      </div>

      <t-form :data="formData" :rules="rules" label-align="top" class="auth-form" @submit="onSubmit">
        <t-form-item :label="t('authCommon.account')" name="contact">
          <t-input v-model="formData.contact" :placeholder="t('authCommon.accountPlaceholder')" size="large" clearable>
            <template #prefix-icon>
              <AreaCodeSelect v-if="showAreaCode" v-model="phoneAreaCode" />
              <t-icon v-else name="user" />
            </template>
          </t-input>
        </t-form-item>
        <t-form-item :label="t('authCommon.code')" name="verificationCode">
          <t-input v-model="formData.verificationCode" :placeholder="t('authCommon.codePlaceholder')" size="large" clearable>
            <template #suffix>
              <button type="button" class="code-btn" :disabled="counting > 0 || sending" @click="sendCode">
                {{ counting > 0 ? t('authCommon.countdown', { n: counting }) : t('common.getCode') }}
              </button>
            </template>
          </t-input>
        </t-form-item>
        <t-form-item :label="t('forgetPwd.newPwd')" name="newLoginPwd">
          <t-input v-model="formData.newLoginPwd" type="password" :placeholder="t('forgetPwd.newPwdPlaceholder')" size="large" clearable>
            <template #prefix-icon><t-icon name="lock-on" /></template>
          </t-input>
        </t-form-item>
        <t-form-item :label="t('forgetPwd.confirmPwd')" name="confirmPwd">
          <t-input v-model="formData.confirmPwd" type="password" :placeholder="t('forgetPwd.confirmPwdPlaceholder')" size="large" clearable>
            <template #prefix-icon><t-icon name="lock-on" /></template>
          </t-input>
        </t-form-item>

        <t-button theme="primary" type="submit" size="large" block class="auth-submit" :loading="loading">
          {{ loading ? t('common.submitting') : t('forgetPwd.submit') }}
        </t-button>
      </t-form>

      <div class="auth-links">
        <router-link to="/login">{{ t('forgetPwd.backToLogin') }}</router-link>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, reactive, ref, watch } from 'vue';
import { useRouter } from 'vue-router';
import { useI18n } from 'vue-i18n';
import { MessagePlugin } from 'tdesign-vue-next';
import type { SubmitContext } from 'tdesign-vue-next';

import { apiData } from '@/api/http';
import { authApi } from '@/api/modules';
import AreaCodeSelect from '@/components/AreaCodeSelect.vue';
import { useCountdown } from '@/composables/useCountdown';

const { t } = useI18n();
const router = useRouter();
const formData = reactive({ contact: '', verificationCode: '', newLoginPwd: '', confirmPwd: '' });
const contactType = ref<'email' | 'phone'>('phone');
const phoneAreaCode = ref('86');
const showAreaCode = computed(() => !!formData.contact && !formData.contact.includes('@'));
const loading = ref(false);
const sending = ref(false);
const { counting, start: startCounting } = useCountdown();

const rules = computed(() => ({
  contact: [{ required: true, message: t('authCommon.invalidAccount'), type: 'error' as const }],
  verificationCode: [{ required: true, message: t('authCommon.codePlaceholder'), type: 'error' as const }],
  newLoginPwd: [{ required: true, message: t('forgetPwd.newPwdPlaceholder'), type: 'error' as const }],
  confirmPwd: [{ required: true, message: t('forgetPwd.confirmPwdPlaceholder'), type: 'error' as const }],
}));

watch(() => formData.contact, (val) => {
  contactType.value = val.includes('@') ? 'email' : 'phone';
});

function validContact() {
  const v = formData.contact.trim();
  return contactType.value === 'email'
    ? /^[^\s@]+@[^\s@][^\s.@]*\.[^\s@]+$/.test(v)
    : /^\d{6,12}$/.test(v);
}

async function sendCode() {
  if (!validContact()) {
    MessagePlugin.warning(t('authCommon.invalidAccount'));
    return;
  }
  sending.value = true;
  try {
    await apiData(authApi.sendForgetVerificationCode({
      contactType: contactType.value,
      contact: formData.contact.trim(),
      ...(contactType.value === 'phone' ? { phoneAreaCode: phoneAreaCode.value } : {}),
    }));
    MessagePlugin.success(t('common.codeSent'));
    startCounting();
  } finally {
    sending.value = false;
  }
}

async function onSubmit(ctx?: SubmitContext) {
  if (ctx && ctx.validateResult !== true) return;
  if (!validContact()) {
    MessagePlugin.warning(t('authCommon.invalidAccount'));
    return;
  }
  if (!formData.newLoginPwd.trim() || !formData.confirmPwd.trim()) {
    MessagePlugin.warning(t('forgetPwd.incomplete'));
    return;
  }
  if (formData.newLoginPwd !== formData.confirmPwd) {
    MessagePlugin.warning(t('common.pwdMismatch'));
    return;
  }
  loading.value = true;
  try {
    await apiData(authApi.resetPwd({
      contactType: contactType.value,
      contact: formData.contact.trim(),
      ...(contactType.value === 'phone' ? { phoneAreaCode: phoneAreaCode.value } : {}),
      verificationCode: formData.verificationCode.trim(),
      newLoginPwd: formData.newLoginPwd,
    }));
    MessagePlugin.success(t('forgetPwd.success'));
    await new Promise((resolve) => setTimeout(resolve, 1500));
    router.push('/login');
  } finally {
    loading.value = false;
  }
}
</script>

<style scoped>
.auth-page {
  min-height: calc(100vh - var(--pc-header-height));
  display: flex; align-items: center; justify-content: center;
  background: var(--pc-hero-bg);
  padding: 40px 16px;
}
.auth-card {
  width: 440px; max-width: 100%; padding: 32px 40px; border-radius: 16px;
  background: var(--pc-surface); border: 1px solid rgba(var(--pc-gold-rgb), 0.18);
}
.auth-card__header { text-align: center; margin-bottom: 24px; }
.auth-card__header h1 { margin: 0; font-size: 22px; color: var(--pc-text); }
.code-btn { border: none; background: transparent; color: var(--pc-gold); cursor: pointer; white-space: nowrap; }
.code-btn:disabled { color: var(--pc-text-dim); cursor: not-allowed; }
.auth-submit { margin-top: 12px; }
.auth-links { margin-top: 18px; text-align: center; font-size: 13px; }
.auth-links a { color: var(--pc-text-muted); text-decoration: none; }
</style>

<template>
  <div>
    <PageHeader
      :title="pageTitle"
      :description="t('updateFundPwd.heroDesc')"
      :breadcrumbs="breadcrumbs"
    />

    <div class="pc-form-layout">
      <section class="pc-form-card">
        <header class="pc-form-card__head">
          <span class="pc-form-card__title">
            <t-icon name="secured" />
            {{ pageTitle }}
          </span>
          <span class="pc-form-status" :class="isSetMode ? 'pc-form-status--muted' : 'pc-form-status--ok'">
            {{ isSetMode ? t('updateFundPwd.badgeUnset') : t('updateFundPwd.badgeSet') }}
          </span>
        </header>

        <div class="pc-form-card__body">
          <t-form label-align="top">
            <template v-if="isSetMode">
              <div v-if="availableChannels.length === 0" class="empty-channel">
                <t-icon name="error-circle-filled" class="empty-channel__icon" />
                <div>
                  <p class="empty-channel__title">{{ t('updateFundPwd.noChannelTitle') }}</p>
                  <p class="empty-channel__desc">{{ t('updateFundPwd.noChannelDesc') }}</p>
                </div>
                <t-button variant="outline" size="small" @click="router.push('/account/security')">
                  {{ t('updateFundPwd.goBind') }}
                </t-button>
              </div>

              <t-form-item v-else :label="t('updateFundPwd.verifyLabel')">
                <div class="pc-field-stack">
                  <div class="pc-seg">
                    <button
                      v-for="channel in availableChannels"
                      :key="channel"
                      type="button"
                      class="pc-seg__item"
                      :class="{ 'is-active': selectedChannel === channel }"
                      @click="selectChannel(channel)"
                    >
                      {{ channelLabel(channel) }}
                    </button>
                  </div>
                  <p class="pc-field-hint">{{ t('updateFundPwd.codeHint') }}</p>
                </div>
              </t-form-item>

              <t-form-item v-if="availableChannels.length" :label="t('bindContact.codeLabel')">
                <div class="pc-code-row">
                  <OtpInput v-model="verifyCode" />
                  <button
                    type="button"
                    class="pc-code-btn"
                    :disabled="counting > 0 || !selectedChannel"
                    @click="sendCode"
                  >
                    {{ counting > 0 ? `${counting}s` : t('common.getCode') }}
                  </button>
                </div>
              </t-form-item>
            </template>

            <t-form-item v-else :label="t('updateFundPwd.oldPwdLabel')">
              <t-input
                v-model="oldPwd"
                :maxlength="6"
                :placeholder="t('updateFundPwd.oldPwdPlaceholder')"
                clearable
              />
            </t-form-item>

            <t-form-item :label="t(isSetMode ? 'updateFundPwd.newPwdLabelSet' : 'updateFundPwd.newPwdLabelUpdate')">
              <div class="pc-field-stack">
                <t-input v-model="newPwd" :maxlength="6" :placeholder="t('updateFundPwd.newPwdPlaceholder')" clearable />
                <p class="pc-field-hint">{{ t('updateFundPwd.newPwdHint') }}</p>
              </div>
            </t-form-item>

            <t-form-item :label="t(isSetMode ? 'updateFundPwd.confirmPwdLabelSet' : 'updateFundPwd.confirmPwdLabelUpdate')">
              <div class="pc-field-stack">
                <t-input v-model="confirmPwd" :maxlength="6" :placeholder="t('updateFundPwd.confirmPwdPlaceholder')" clearable />
                <p v-if="mismatch" class="pc-field-hint is-error">{{ t('common.pwdMismatch') }}</p>
              </div>
            </t-form-item>
          </t-form>
        </div>

        <footer class="pc-form-card__actions">
          <t-button variant="outline" @click="router.push('/account/security')">
            {{ t('account.security.backToSecurity') }}
          </t-button>
          <t-button theme="primary" :loading="loading" :disabled="!canSubmit" @click="submit">
            {{ loading ? t('common.submitting') : t(isSetMode ? 'updateFundPwd.submitSet' : 'updateFundPwd.submitUpdate') }}
          </t-button>
        </footer>
      </section>

      <SecurityTipsCard :title="t('updateFundPwd.tipsTitle')" :items="tips" />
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
import { isValidFundPwd } from '@/utils/app';
import { useCountdown } from '@/composables/useCountdown';
import { securityCrumbs } from '@/config/accountNav';
import PageHeader from '@/components/PageHeader.vue';
import OtpInput from '@/components/OtpInput.vue';
import SecurityTipsCard from '@/components/SecurityTipsCard.vue';

const { t } = useI18n();
const router = useRouter();
const memberStore = useMemberStore();

const selectedChannel = ref<'phone' | 'email' | ''>('');
const verifyCode = ref('');
const oldPwd = ref('');
const newPwd = ref('');
const confirmPwd = ref('');
const loading = ref(false);
const { counting, start: startCounting, stop: stopCounting } = useCountdown();

const memberInfo = computed(() => memberStore.memberInfo);
const isSetMode = computed(() => !memberInfo.value.hasFundPwdFlag);
const pageTitle = computed(() => t(isSetMode.value ? 'updateFundPwd.heroTitleSet' : 'updateFundPwd.heroTitleUpdate'));
const breadcrumbs = computed(() => securityCrumbs(t, pageTitle.value));
const availableChannels = computed(() => {
  const channels: ('phone' | 'email')[] = [];
  if (memberInfo.value.phone) channels.push('phone');
  if (memberInfo.value.email) channels.push('email');
  return channels;
});
const mismatch = computed(() => !!confirmPwd.value && newPwd.value !== confirmPwd.value);
const canSubmit = computed(() => {
  if (!isValidFundPwd(newPwd.value) || mismatch.value || loading.value) return false;
  if (isSetMode.value) return !!selectedChannel.value && /^\d{6}$/.test(String(verifyCode.value ?? ''));
  return /^\d{6}$/.test(String(oldPwd.value ?? ''));
});
const tips = computed(() => [1, 2, 3].map((index) => t(`updateFundPwd.tip${index}`)));

onMounted(() => memberStore.ensureMemberInfo());

// 资金密码/验证码均为 6 位数字：type=text 避免 number 输入框的上下箭头，并保证 v-model 始终是字符串
[verifyCode, oldPwd, newPwd, confirmPwd].forEach((field) => {
  watch(field, (value) => {
    const digits = String(value ?? '').replace(/\D/g, '').slice(0, 6);
    if (digits !== value) field.value = digits;
  });
});

watch(availableChannels, (channels) => {
  if (channels.length && !selectedChannel.value) selectedChannel.value = channels[0];
}, { immediate: true });

function maskPhone(phone?: string) {
  const value = String(phone ?? '');
  if (!value) return '';
  return value.length > 4 ? `${value.slice(0, 3)}****${value.slice(-4)}` : value;
}

function maskEmail(email?: string) {
  const value = String(email ?? '');
  const [local, domain] = value.split('@');
  if (!domain) return value;
  const head = local.slice(0, 2);
  return `${head}***@${domain}`;
}

function channelLabel(channel: 'phone' | 'email') {
  if (channel === 'phone') return `${t('security.phone')} ${maskPhone(memberInfo.value.phone)}`;
  return `${t('security.email')} ${maskEmail(memberInfo.value.email)}`;
}

function selectChannel(channel: 'phone' | 'email') {
  selectedChannel.value = channel;
  verifyCode.value = '';
  stopCounting();
}

async function sendCode() {
  if (!selectedChannel.value) return;
  await apiData(memberApi.sendSetFundPwdCode({ contactType: selectedChannel.value }));
  MessagePlugin.success(t('common.codeSent'));
  startCounting();
}

async function submit() {
  if (!canSubmit.value) return;
  if (isSetMode.value && newPwd.value === verifyCode.value) {
    MessagePlugin.warning(t('common.pwdSameAsOld'));
    return;
  }
  if (!isSetMode.value && newPwd.value === oldPwd.value) {
    MessagePlugin.warning(t('common.pwdSameAsOld'));
    return;
  }
  loading.value = true;
  try {
    if (isSetMode.value) {
      await apiData(memberApi.setFundPwd({
        newPwd: newPwd.value,
        contactType: selectedChannel.value as string,
        verifyCode: String(verifyCode.value ?? '').trim(),
      }));
      MessagePlugin.success(t('updateFundPwd.successSet'));
    } else {
      await apiData(memberApi.updateFundPwd({ oldPwd: oldPwd.value, newPwd: newPwd.value }));
      MessagePlugin.success(t('updateFundPwd.successUpdate'));
    }
    await memberStore.refreshMemberInfo();
    await new Promise((resolve) => setTimeout(resolve, 1500));
    router.push('/account/security');
  } finally {
    loading.value = false;
  }
}
</script>

<style scoped>
.empty-channel {
  display: flex;
  align-items: center;
  gap: var(--pc-space-md);
  padding: var(--pc-space-md);
  margin-bottom: var(--pc-space-lg);
  background: var(--pc-surface-3);
  border: 1px solid var(--pc-border);
  border-radius: var(--pc-radius-md);
}
.empty-channel__icon {
  color: var(--pc-gold);
  font-size: 20px;
}
.empty-channel__title {
  margin: 0 0 2px;
  font-size: var(--pc-font-sm);
  font-weight: 600;
  color: var(--pc-text-bright);
}
.empty-channel__desc {
  margin: 0;
  font-size: var(--pc-font-xs);
  color: var(--pc-text-muted);
}
.empty-channel > div {
  flex: 1;
  min-width: 0;
}
</style>

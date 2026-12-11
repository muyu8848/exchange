<template>
  <div>
    <PageHeader
      :title="t('updateLoginPwd.title')"
      :description="t('updateLoginPwd.heroDesc')"
      :breadcrumbs="breadcrumbs"
    />

    <div class="pc-form-layout">
      <section class="pc-form-card">
        <header class="pc-form-card__head">
          <span class="pc-form-card__title">
            <t-icon name="lock-on" />
            {{ t('updateLoginPwd.cardTitle') }}
          </span>
          <span class="pc-form-status pc-form-status--warn">{{ t('updateLoginPwd.badge') }}</span>
        </header>

        <div class="pc-form-card__body">
          <div v-if="done" class="done-box">
            <t-icon name="check-circle-filled" class="done-box__icon" />
            <p class="done-box__title">{{ t('updateLoginPwd.doneTitle') }}</p>
            <p class="done-box__desc">{{ t('updateLoginPwd.doneDesc') }}</p>
          </div>

          <t-form v-else label-align="top">
            <t-form-item :label="t('updateLoginPwd.oldPwdLabel')">
              <t-input
                v-model="formData.oldPwd"
                :type="visible.oldPwd ? 'text' : 'password'"
                :placeholder="t('updateLoginPwd.oldPwdPlaceholder')"
                :maxlength="15"
                clearable
              >
                <template #suffix>
                  <button type="button" class="eye-btn" @click="visible.oldPwd = !visible.oldPwd">
                    <t-icon :name="visible.oldPwd ? 'browse' : 'browse-off'" />
                  </button>
                </template>
              </t-input>
            </t-form-item>

            <t-form-item :label="t('updateLoginPwd.newPwdLabel')">
              <div class="pc-field-stack">
                <t-input
                  v-model="formData.newPwd"
                  :type="visible.newPwd ? 'text' : 'password'"
                  :placeholder="t('updateLoginPwd.newPwdPlaceholder')"
                  :maxlength="15"
                  clearable
                >
                  <template #suffix>
                    <button type="button" class="eye-btn" @click="visible.newPwd = !visible.newPwd">
                      <t-icon :name="visible.newPwd ? 'browse' : 'browse-off'" />
                    </button>
                  </template>
                </t-input>
                <ul class="pc-check-list rule-list">
                  <li
                    v-for="rule in rules"
                    :key="rule.key"
                    class="pc-check-list__item"
                    :class="{ 'is-ok': rule.ok }"
                  >
                    <t-icon :name="rule.ok ? 'check-circle-filled' : 'circle'" />
                    {{ rule.text }}
                  </li>
                </ul>
              </div>
            </t-form-item>

            <t-form-item :label="t('updateLoginPwd.confirmPwdLabel')">
              <div class="pc-field-stack">
                <t-input
                  v-model="formData.confirmPwd"
                  :type="visible.confirmPwd ? 'text' : 'password'"
                  :placeholder="t('updateLoginPwd.confirmPwdPlaceholder')"
                  :maxlength="15"
                  clearable
                >
                  <template #suffix>
                    <button type="button" class="eye-btn" @click="visible.confirmPwd = !visible.confirmPwd">
                      <t-icon :name="visible.confirmPwd ? 'browse' : 'browse-off'" />
                    </button>
                  </template>
                </t-input>
                <p v-if="mismatch" class="pc-field-hint is-error">{{ t('common.pwdMismatch') }}</p>
              </div>
            </t-form-item>
          </t-form>
        </div>

        <footer class="pc-form-card__actions">
          <template v-if="done">
            <t-button theme="primary" @click="router.push('/login')">{{ t('updateLoginPwd.backToLogin') }}</t-button>
          </template>
          <template v-else>
            <t-button variant="outline" @click="back">{{ t('account.security.backToSecurity') }}</t-button>
            <t-button theme="primary" :loading="loading" :disabled="!canSubmit" @click="submit">
              {{ loading ? t('common.submitting') : t('updateLoginPwd.submit') }}
            </t-button>
          </template>
        </footer>
      </section>

      <SecurityTipsCard :title="t('updateLoginPwd.tipsTitle')" :items="tips" />
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, reactive, ref } from 'vue';
import { useRouter } from 'vue-router';
import { useI18n } from 'vue-i18n';
import { MessagePlugin } from 'tdesign-vue-next';

import { apiData } from '@/api/http';
import { memberApi } from '@/api/modules';
import { useUserStore, useMemberStore } from '@/store';
import { securityCrumbs } from '@/config/accountNav';
import PageHeader from '@/components/PageHeader.vue';
import SecurityTipsCard from '@/components/SecurityTipsCard.vue';

const { t } = useI18n();
const router = useRouter();
const userStore = useUserStore();
const memberStore = useMemberStore();

const breadcrumbs = computed(() => securityCrumbs(t, t('updateLoginPwd.title')));

const formData = reactive({ oldPwd: '', newPwd: '', confirmPwd: '' });
const visible = reactive({ oldPwd: false, newPwd: false, confirmPwd: false });
const loading = ref(false);
const done = ref(false);

const mismatch = computed(() => !!formData.confirmPwd && formData.newPwd !== formData.confirmPwd);
const rules = computed(() => [
  { key: 'length', ok: /^[A-Z0-9]{5,15}$/i.test(formData.newPwd), text: t('updateLoginPwd.ruleLength') },
  { key: 'chars', ok: !!formData.newPwd && /^[A-Z0-9]+$/i.test(formData.newPwd), text: t('updateLoginPwd.ruleChars') },
  { key: 'diff', ok: !!formData.newPwd && formData.newPwd !== formData.oldPwd, text: t('updateLoginPwd.ruleDiff') },
  { key: 'match', ok: !!formData.confirmPwd && formData.newPwd === formData.confirmPwd, text: t('updateLoginPwd.ruleMatch') },
]);
const canSubmit = computed(() => !loading.value && !!formData.oldPwd.trim() && rules.value.every((rule) => rule.ok));
const tips = computed(() => [1, 2, 3].map((index) => t(`updateLoginPwd.tip${index}`)));

function back() {
  router.push('/account/security');
}

async function submit() {
  if (!canSubmit.value) return;
  if (formData.newPwd === formData.oldPwd) {
    MessagePlugin.warning(t('common.pwdSameAsOld'));
    return;
  }
  loading.value = true;
  try {
    await apiData(memberApi.updateLoginPwd({ oldPwd: formData.oldPwd, newPwd: formData.newPwd }));
    MessagePlugin.success(t('updateLoginPwd.success'));
    done.value = true;
    await userStore.logout();
    memberStore.clearMemberInfo();
    await new Promise((resolve) => setTimeout(resolve, 1600));
    router.push('/login');
  } finally {
    loading.value = false;
  }
}
</script>

<style scoped>
.eye-btn {
  display: inline-flex;
  align-items: center;
  padding: 0 2px;
  border: none;
  background: transparent;
  color: var(--pc-text-dim);
  font-size: 16px;
  cursor: pointer;
  transition: color var(--pc-transition-fast);
}
.eye-btn:hover {
  color: var(--pc-gold);
}
.rule-list {
  margin-top: 10px;
}
.done-box {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;
  padding: var(--pc-space-xl) 0;
  text-align: center;
}
.done-box__icon {
  font-size: 44px;
  color: var(--pc-up);
}
.done-box__title {
  margin: 8px 0 0;
  font-size: var(--pc-font-lg);
  font-weight: 600;
  color: var(--pc-text-bright);
}
.done-box__desc {
  margin: 0;
  font-size: var(--pc-font-sm);
  color: var(--pc-text-muted);
}
</style>

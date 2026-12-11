<template>
  <div class="profile-page">
    <PageHeader :title="t('account.profile.title')" :description="t('account.profile.desc')" />

    <section class="pf-card">
      <header class="pf-card__head">
        <h3>{{ t('account.profile.basicTitle') }}</h3>
      </header>

      <div class="pf-row">
        <span class="pf-row__label">{{ t('account.profile.nickname') }}</span>
        <div class="pf-row__body">
          <span class="pf-row__value">{{ memberInfo.nickName || t('my.defaultName') }}</span>
          <t-button size="small" variant="outline" @click="openNickname">{{ t('common.modify') }}</t-button>
        </div>
      </div>

      <div class="pf-row">
        <span class="pf-row__label">{{ t('account.profile.uid') }}</span>
        <div class="pf-row__body">
          <span class="pf-row__value">{{ memberInfo.uid || '--' }}</span>
          <t-button size="small" variant="text" theme="primary" :disabled="!memberInfo.uid" @click="copyUid">
            {{ t('common.copy') }}
          </t-button>
        </div>
      </div>
    </section>

    <section class="pf-card">
      <header class="pf-card__head">
        <h3>{{ t('account.profile.langTitle') }}</h3>
      </header>

      <div class="pf-row">
        <div class="pf-row__label-group">
          <span class="pf-row__label">{{ t('account.profile.notifyLang') }}</span>
          <span class="pf-hint">{{ t('account.profile.notifyLangDesc') }}</span>
        </div>
        <t-select
          :value="memberInfo.notifyLangCode || ''"
          :options="langOptions"
          size="small"
          style="width: 150px"
          @change="onNotifyLangChange"
        />
      </div>
    </section>

    <t-dialog
      v-model:visible="nicknameVisible"
      :header="t('settings.editNickname')"
      :confirm-btn="{ content: t('settings.save'), loading: saving, disabled: !canSave }"
      :cancel-btn="t('common.close')"
      @confirm="saveNickname"
    >
      <div class="nickname-preview">{{ previewName }}</div>
      <p class="nickname-hint">{{ t('settings.nicknameHint') }}</p>
      <t-input v-model="nextNickname" :placeholder="t('settings.nicknamePlaceholder')" :maxlength="20" autofocus />
      <div class="nickname-counter">{{ nextNickname.length }}/20</div>
    </t-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue';
import { useI18n } from 'vue-i18n';
import { MessagePlugin } from 'tdesign-vue-next';

import { apiData } from '@/api/http';
import { memberApi } from '@/api/modules';
import { useMemberStore } from '@/store';
import { SUPPORTED_LANGS } from '@/locale';
import type { Lang } from '@/locale';
import { copyText } from '@/utils/app';
import PageHeader from '@/components/PageHeader.vue';

const { t } = useI18n();
const memberStore = useMemberStore();
const memberInfo = computed(() => memberStore.memberInfo);

const langName = (code: string) => (code === 'zh-CN' ? '简体中文' : code === 'zh-TW' ? '繁體中文' : 'English');
const langOptions = SUPPORTED_LANGS.map((code) => ({ label: langName(code), value: code }));

const nicknameVisible = ref(false);
const nextNickname = ref('');
const saving = ref(false);
const original = ref('');
const previewName = computed(() => nextNickname.value.trim() || t('settings.defaultName'));
const canSave = computed(() => {
  const value = nextNickname.value.trim();
  return !!value && value.length <= 20 && value !== original.value && !saving.value;
});

onMounted(() => memberStore.ensureMemberInfo());

function openNickname() {
  original.value = memberInfo.value.nickName || '';
  nextNickname.value = original.value;
  nicknameVisible.value = true;
}

async function saveNickname() {
  if (!canSave.value) return;
  saving.value = true;
  try {
    await apiData(memberApi.updateNickName(nextNickname.value.trim()));
    await memberStore.refreshMemberInfo();
    nicknameVisible.value = false;
    MessagePlugin.success(t('settings.toast.nicknameSaved'));
  } finally {
    saving.value = false;
  }
}

async function onNotifyLangChange(value: Lang) {
  await apiData(memberApi.updateNotifyLangCode(value));
  await memberStore.refreshMemberInfo();
  MessagePlugin.success(t('settings.toast.notifyLanguageSaved'));
}

function copyUid() {
  if (!memberInfo.value.uid) return;
  copyText(String(memberInfo.value.uid));
  MessagePlugin.success(t('common.copied'));
}
</script>

<style scoped>
.profile-page { display: flex; flex-direction: column; gap: var(--pc-space-md); max-width: 780px; }
.pf-card {
  background: var(--pc-surface);
  border: 1px solid var(--pc-border);
  border-radius: var(--pc-radius-lg);
  overflow: hidden;
}
.pf-card__head {
  padding: var(--pc-space-md) var(--pc-space-lg);
  border-bottom: 1px solid var(--pc-border-light);
}
.pf-card__head h3 {
  margin: 0;
  font-size: var(--pc-font-md);
  font-weight: 600;
  color: var(--pc-text-bright);
}
.pf-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--pc-space-lg);
  padding: var(--pc-space-md) var(--pc-space-lg);
  border-bottom: 1px solid var(--pc-border-light);
}
.pf-row:last-child { border-bottom: none; }
.pf-row__label { font-size: var(--pc-font-md); color: var(--pc-text-secondary); }
.pf-row__label-group { display: flex; flex-direction: column; gap: 4px; }
.pf-row__body { display: flex; align-items: center; gap: var(--pc-space-sm); }
.pf-row__value { font-size: var(--pc-font-md); color: var(--pc-text); font-variant-numeric: tabular-nums; }
.pf-hint { font-size: var(--pc-font-sm); color: var(--pc-text-dim); }
.nickname-preview { margin-bottom: 12px; font-size: var(--pc-font-md); color: var(--pc-text); }
.nickname-hint { margin: 0 0 8px; font-size: var(--pc-font-sm); color: var(--pc-text-muted); }
.nickname-counter { margin-top: 4px; text-align: right; font-size: var(--pc-font-xs); color: var(--pc-text-dim); }

@media (max-width: 720px) {
  .pf-row { flex-direction: column; align-items: flex-start; gap: var(--pc-space-xs); }
}
</style>

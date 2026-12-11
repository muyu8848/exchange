<template>
  <div class="devices-page">
    <PageHeader :title="t('loginDevices.title')" :description="t('loginDevices.desc')" :breadcrumbs="breadcrumbs">
      <template #actions>
        <span class="online">{{ sessions.length }} {{ t('loginDevices.onlineUnit') }}</span>
        <t-button v-if="hasOther" variant="outline" size="small" theme="danger" @click="confirmLogoutOthers">{{ t('loginDevices.logoutOthers') }}</t-button>
        <t-button variant="text" size="small" @click="loadData">{{ t('loginDevices.refresh') }}</t-button>
      </template>
    </PageHeader>

    <t-table
      :data="sessions"
      :columns="columns"
      row-key="id"
      table-layout="auto"
      :loading="loading"
    >
      <template #device="{ row }">
        <div class="device">
          <div class="device-icon"><t-icon :name="row.deviceType === 'APP' ? 'mobile' : 'desktop'" /></div>
          <div class="device-name">
            {{ dictText('loginDeviceType', row.deviceType, row.deviceTypeName || t('loginDevices.deviceUnknown')) }}
            <t-tag v-if="row.current" size="small" theme="primary" variant="outline">{{ t('loginDevices.current') }}</t-tag>
          </div>
        </div>
      </template>
      <template #action="{ row }">
        <t-button v-if="!row.current" size="small" variant="outline" theme="danger" @click="confirmLogout(row)">{{ t('loginDevices.logout') }}</t-button>
        <span v-else>--</span>
      </template>
      <template #empty>
        <div class="empty">
          <div>{{ t('loginDevices.empty') }}</div>
          <t-button variant="outline" size="small" @click="loadData">{{ t('loginDevices.refresh') }}</t-button>
        </div>
      </template>
    </t-table>

    <div class="tip">{{ t('loginDevices.securityTip') }}</div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue';
import { useI18n } from 'vue-i18n';
import { DialogPlugin, MessagePlugin } from 'tdesign-vue-next';
import type { PrimaryTableCol } from 'tdesign-vue-next';

import { apiData } from '@/api/http';
import { memberApi } from '@/api/modules';
import type { MemberLoginSession } from '@/api/types';
import { useDictItemText } from '@/utils/dictItem';
import { securityCrumbs } from '@/config/accountNav';
import PageHeader from '@/components/PageHeader.vue';

const { t } = useI18n();
const dictText = useDictItemText();
const breadcrumbs = computed(() => securityCrumbs(t, t('loginDevices.title')));
const sessions = ref<MemberLoginSession[]>([]);
const loading = ref(true);
const hasOther = computed(() => sessions.value.some((s) => !s.current));

const columns = computed<PrimaryTableCol[]>(() => [
  { colKey: 'deviceType', title: t('loginDevices.colDevice'), cell: 'device' },
  { colKey: 'loginTime', title: t('loginDevices.loginTime') },
  { colKey: 'ip', title: t('loginDevices.loginIp') },
  { colKey: 'action', title: '', cell: 'action', minWidth: 110, align: 'right' },
]);

async function loadData() {
  loading.value = true;
  try { sessions.value = await apiData(memberApi.findMyLoginSession()) || []; }
  catch { sessions.value = []; }
  finally { loading.value = false; }
}
function confirmLogout(item: MemberLoginSession) {
  const dialog = DialogPlugin.confirm({
    header: t('loginDevices.title'),
    body: t('loginDevices.confirmLogout'),
    onConfirm: async () => {
      await apiData(memberApi.kickoutLoginSession(item.id));
      MessagePlugin.success(t('loginDevices.logoutSuccess'));
      dialog.hide();
      await loadData();
    },
  });
}
function confirmLogoutOthers() {
  const dialog = DialogPlugin.confirm({
    header: t('loginDevices.title'),
    body: t('loginDevices.confirmLogoutOthers'),
    onConfirm: async () => {
      await apiData(memberApi.kickoutOtherLoginSession());
      MessagePlugin.success(t('loginDevices.logoutSuccess'));
      dialog.hide();
      await loadData();
    },
  });
}

onMounted(loadData);
</script>

<style scoped>
.devices-page { display: flex; flex-direction: column; gap: var(--pc-space-md); }
.online { font-size: var(--pc-font-base); color: var(--pc-text-muted); }
.device { display: flex; align-items: center; gap: 12px; }
.device-icon { width: 36px; height: 36px; border-radius: 50%; display: flex; align-items: center; justify-content: center; font-size: 18px; color: var(--pc-gold); background: rgba(var(--pc-gold-rgb), .12); flex-shrink: 0; }
.device-name { display: flex; align-items: center; gap: 8px; color: var(--pc-text); }
.empty { display: flex; flex-direction: column; align-items: center; gap: 12px; padding: 24px; color: var(--pc-text); }
.tip { margin-top: 16px; font-size: var(--pc-font-sm); color: var(--pc-text-dim); }
</style>

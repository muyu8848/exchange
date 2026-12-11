<template>
  <div>
    <PageHeader
      :title="pageTitle"
      :description="t('bindContact.desc')"
      :breadcrumbs="breadcrumbs"
    />

    <ContactBindCard type="email" @success="onSuccess" @cancel="backToSecurity" />
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue';
import { useRouter } from 'vue-router';
import { useI18n } from 'vue-i18n';

import { useMemberStore } from '@/store';
import { securityCrumbs } from '@/config/accountNav';
import PageHeader from '@/components/PageHeader.vue';
import ContactBindCard from '@/components/ContactBindCard.vue';

const { t } = useI18n();
const router = useRouter();
const memberStore = useMemberStore();

const isRebind = computed(() => !!memberStore.memberInfo.email);
const pageTitle = computed(() => t(isRebind.value ? 'bindContact.emailTitleRebind' : 'bindContact.emailTitle'));
const breadcrumbs = computed(() => securityCrumbs(t, pageTitle.value));

function backToSecurity() {
  router.push('/account/security');
}

async function onSuccess() {
  await new Promise((resolve) => setTimeout(resolve, 1200));
  backToSecurity();
}
</script>

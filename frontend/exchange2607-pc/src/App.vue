<template>
  <router-view />
</template>

<script setup lang="ts">
import { onBeforeUnmount, watch } from 'vue';

import { useUserStore } from '@/store';
import { startTradeTipPolling, stopTradeTipPolling } from '@/utils/tradeTip';

const userStore = useUserStore();

watch(() => userStore.isLoggedIn, (loggedIn) => {
  if (loggedIn) startTradeTipPolling();
  else stopTradeTipPolling();
}, { immediate: true });

onBeforeUnmount(stopTradeTipPolling);
</script>

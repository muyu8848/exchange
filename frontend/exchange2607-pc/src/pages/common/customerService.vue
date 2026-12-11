<template>
  <div class="webview-page">
    <iframe v-if="serviceUrl" :src="serviceUrl" frameborder="0" referrerpolicy="no-referrer" />
    <div v-else class="empty">{{ t('common.paramsError') }}</div>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue';
import { useRoute } from 'vue-router';
import { useI18n } from 'vue-i18n';

const { t } = useI18n();
const route = useRoute();

/** 幂等解码：兼容上游传了 0 层 / 1 层 / 2 层编码 */
function safeDecode(value: string) {
  let result = value;
  for (let i = 0; i < 2; i++) {
    try {
      const next = decodeURIComponent(result);
      if (next === result) break;
      result = next;
    } catch { break; }
  }
  return result;
}

const raw = safeDecode(String(route.query.url || ''));
const serviceUrl = ref(/^https?:\/\//i.test(raw) ? raw : '');
</script>

<style scoped>
.webview-page { height: calc(100vh - 108px); background: var(--pc-bg); border: 1px solid var(--pc-border); border-radius: 10px; overflow: hidden; }
iframe { width: 100%; height: 100%; border: 0; }
.empty { display: flex; align-items: center; justify-content: center; height: 100%; color: var(--pc-text-dim); }
</style>

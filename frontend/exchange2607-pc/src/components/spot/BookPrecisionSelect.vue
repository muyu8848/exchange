<template>
  <div class="book-precision">
    <span class="book-precision__label">{{ t('spot.bookPrecision') }}</span>
    <t-dropdown :options="dropdownOptions" trigger="click" @click="onPick">
      <button type="button" class="book-precision__trigger">
        {{ modelValue }}<t-icon name="chevron-down" />
      </button>
    </t-dropdown>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue';
import { useI18n } from 'vue-i18n';
import type { PriceGroupOption } from '@/utils/priceGroups';

const props = defineProps<{
  modelValue: string;
  options: PriceGroupOption[];
}>();

const emit = defineEmits<{
  (e: 'update:modelValue', value: string): void;
  (e: 'change', value: string): void;
}>();

const { t } = useI18n();

const dropdownOptions = computed(() => props.options.map((item) => ({ content: item.label, value: item.value })));

function onPick(item: { value?: string | number }) {
  const value = String(item?.value ?? '');
  if (!value || value === props.modelValue) return;
  emit('update:modelValue', value);
  emit('change', value);
}
</script>

<style scoped>
.book-precision {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  text-transform: none;
}
.book-precision__label {
  font-size: var(--pc-font-xs);
  color: var(--pc-text-dim);
  white-space: nowrap;
}
.book-precision__trigger {
  display: inline-flex;
  align-items: center;
  gap: 2px;
  padding: 0 5px;
  border: 1px solid var(--pc-border);
  border-radius: var(--pc-radius-xs);
  background: transparent;
  font-size: var(--pc-font-xs);
  line-height: 16px;
  color: var(--pc-text-muted);
  cursor: pointer;
}
.book-precision__trigger:hover {
  color: var(--pc-gold);
  border-color: var(--pc-gold);
}
</style>

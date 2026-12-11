<template>
  <div class="pc-layout">
    <AppHeader mode="main" />
    <main class="pc-layout__main">
      <router-view v-slot="{ Component }">
        <transition name="pc-fade" mode="out-in">
          <component :is="Component" />
        </transition>
      </router-view>
    </main>
    <AppFooter />
    <t-back-top theme="dark" size="medium" />
  </div>
</template>

<script setup lang="ts">
import AppHeader from '@/components/AppHeader.vue';
import AppFooter from '@/components/AppFooter.vue';
</script>

<style scoped>
.pc-layout {
  display: flex;
  flex-direction: column;
  min-height: 100vh;
  background: var(--pc-bg);
}
.pc-layout__main {
  flex: 1;
  min-height: 0;
}
</style>

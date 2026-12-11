<template>
  <div class="pc-auth-layout">
    <!-- 顶部通栏：游客可直接进入公开行情入口 -->
    <AppHeader mode="auth" />

    <div class="pc-auth-layout__body">
      <!-- 左侧品牌展示区 -->
      <div class="pc-auth-layout__hero">
        <div class="pc-auth-layout__hero-content">
          <div class="pc-auth-layout__brand">
            <span class="pc-auth-layout__brand-mark">E</span>
            <span class="pc-auth-layout__brand-name">EXCHANGE</span>
          </div>
          <h1 class="pc-auth-layout__title">{{ t('auth.heroTitle') }}</h1>
          <p class="pc-auth-layout__subtitle">{{ t('auth.heroSubtitle') }}</p>
          <ul class="pc-auth-layout__features">
            <li v-for="feat in features" :key="feat.key">
              <span class="pc-auth-layout__feat-icon">
                <t-icon :name="feat.icon" />
              </span>
              <div class="pc-auth-layout__feat-text">
                <strong>{{ t(feat.titleKey) }}</strong>
                <span>{{ t(feat.descKey) }}</span>
              </div>
            </li>
          </ul>
        </div>
        <!-- 背景装饰 -->
        <div class="pc-auth-layout__deco pc-auth-layout__deco--1" />
        <div class="pc-auth-layout__deco pc-auth-layout__deco--2" />
        <div class="pc-auth-layout__deco pc-auth-layout__deco--3" />
      </div>

      <!-- 右侧表单区 -->
      <div class="pc-auth-layout__panel">
        <div class="pc-auth-layout__form-area">
          <router-view v-slot="{ Component }">
            <transition name="pc-fade" mode="out-in">
              <component :is="Component" />
            </transition>
          </router-view>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { useI18n } from 'vue-i18n';
import AppHeader from '@/components/AppHeader.vue';

const { t } = useI18n();

const features = [
  { icon: 'chart-bar', titleKey: 'auth.featProTitle', descKey: 'auth.featProDesc', key: 'pro' },
  { icon: 'lock-on', titleKey: 'auth.featSecurityTitle', descKey: 'auth.featSecurityDesc', key: 'security' },
  { icon: 'earth', titleKey: 'auth.featGlobalTitle', descKey: 'auth.featGlobalDesc', key: 'global' },
];
</script>

<style scoped>
.pc-auth-layout {
  display: flex;
  flex-direction: column;
  min-height: 100vh;
  background: var(--pc-bg);
}
/* 通栏 header 之下才是左右两栏 */
.pc-auth-layout__body {
  flex: 1;
  min-height: 0;
  display: grid;
  grid-template-columns: 1fr 1fr;
}

/* ── 左侧品牌区 ── */
.pc-auth-layout__hero {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: center;
  background: var(--pc-gradient-hero);
  overflow: hidden;
  padding: var(--pc-space-2xl);
}
.pc-auth-layout__hero-content {
  position: relative;
  z-index: 2;
  max-width: 420px;
}
.pc-auth-layout__brand {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: var(--pc-space-xl);
}
.pc-auth-layout__brand-mark {
  width: 40px;
  height: 40px;
  border-radius: 10px;
  background: linear-gradient(135deg, var(--pc-gold), var(--pc-gold-deep));
  color: var(--pc-bg);
  font-weight: 800;
  font-size: 22px;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: var(--pc-shadow-gold);
}
.pc-auth-layout__brand-name {
  font-weight: 700;
  font-size: var(--pc-font-xl);
  letter-spacing: 2px;
  color: var(--pc-gold);
}
.pc-auth-layout__title {
  margin: 0 0 var(--pc-space-md);
  font-size: var(--pc-font-3xl);
  font-weight: 700;
  color: var(--pc-text-bright);
  line-height: 1.2;
}
.pc-auth-layout__subtitle {
  margin: 0 0 var(--pc-space-2xl);
  font-size: var(--pc-font-lg);
  color: var(--pc-text-muted);
  line-height: 1.7;
}
.pc-auth-layout__features {
  display: flex;
  flex-direction: column;
  gap: var(--pc-space-lg);
  margin: 0;
  padding: 0;
  list-style: none;
}
.pc-auth-layout__features li {
  display: flex;
  align-items: flex-start;
  gap: var(--pc-space-md);
}
.pc-auth-layout__feat-icon {
  width: 40px;
  height: 40px;
  flex-shrink: 0;
  border-radius: var(--pc-radius-md);
  background: var(--pc-gold-soft);
  border: 1px solid var(--pc-border-gold);
  display: flex;
  align-items: center;
  justify-content: center;
  color: var(--pc-gold);
  font-size: 20px;
}
.pc-auth-layout__feat-text {
  display: flex;
  flex-direction: column;
  gap: 2px;
}
.pc-auth-layout__feat-text strong {
  font-size: var(--pc-font-md);
  font-weight: 600;
  color: var(--pc-text-bright);
}
.pc-auth-layout__feat-text span {
  font-size: var(--pc-font-sm);
  color: var(--pc-text-muted);
}

/* ── 背景装饰光斑 ── */
.pc-auth-layout__deco {
  position: absolute;
  border-radius: 50%;
  filter: blur(80px);
  opacity: 0.3;
}
.pc-auth-layout__deco--1 {
  width: 300px;
  height: 300px;
  top: -100px;
  right: -80px;
  background: var(--pc-gold);
  opacity: 0.08;
}
.pc-auth-layout__deco--2 {
  width: 250px;
  height: 250px;
  bottom: -50px;
  left: -50px;
  background: var(--pc-gold-deep);
  opacity: 0.06;
}
.pc-auth-layout__deco--3 {
  width: 200px;
  height: 200px;
  top: 40%;
  right: 30%;
  background: var(--pc-gold-light);
  opacity: 0.04;
}

/* ── 右侧表单区 ── */
.pc-auth-layout__panel {
  display: flex;
  flex-direction: column;
}
.pc-auth-layout__form-area {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: var(--pc-space-xl) var(--pc-space-lg);
}

@media (max-width: 968px) {
  .pc-auth-layout__body {
    grid-template-columns: 1fr;
  }
  .pc-auth-layout__hero {
    display: none;
  }
}
</style>

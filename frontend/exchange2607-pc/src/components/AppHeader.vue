<template>
  <header class="pc-header" :class="{ 'pc-header--auth': mode === 'auth' }">
    <div class="pc-header__inner">
      <!-- Logo -->
      <div class="pc-brand" @click="router.push('/home')">
        <span class="pc-brand__mark">E</span>
        <span class="pc-brand__name">EXCHANGE</span>
      </div>

      <!-- 主导航：游客只展示公开入口，登录后才出现交易大厅/赚币/资产 -->
      <nav class="pc-nav">
        <router-link to="/home" class="pc-nav__item">{{ t('tabbar.home') }}</router-link>
        <router-link to="/markets" class="pc-nav__item">{{ t('tabbar.markets') }}</router-link>
        <router-link to="/spotTrade" class="pc-nav__item">{{ t('tabbar.spot') }}</router-link>
        <div class="pc-nav__group">
          <t-popup
            v-model:visible="perpMenuVisible"
            trigger="hover"
            placement="bottom-left"
            :show-arrow="false"
            overlay-class-name="pc-nav-popup"
          >
            <span class="pc-nav__item pc-nav__item--has-arrow" :class="{ 'is-open': perpMenuVisible }">
              {{ t('tabbar.perp') }}
              <t-icon name="chevron-down" class="pc-nav__caret" />
            </span>
            <template #content>
              <div class="pc-nav-dropdown">
                <router-link to="/perpTrade" class="pc-nav-dropdown__item">
                  <t-icon name="chart-bar" class="pc-nav-dropdown__icon" />
                  <span>{{ t('perpTrade.title') }}</span>
                </router-link>
                <router-link to="/secondContractTrade" class="pc-nav-dropdown__item">
                  <t-icon name="time" class="pc-nav-dropdown__icon" />
                  <span>{{ t('secondContractTrade.title') }}</span>
                </router-link>
              </div>
            </template>
          </t-popup>
        </div>
        <template v-if="!guestNav">
          <router-link to="/c2cHall" class="pc-nav__item">{{ t('c2c.tabbar.tradeHall') }}</router-link>
          <router-link to="/investment" class="pc-nav__item">{{ t('investmentCommon.earn') }}</router-link>
          <div class="pc-nav__group">
            <t-popup
              v-model:visible="assetsMenuVisible"
              trigger="hover"
              placement="bottom-left"
              :show-arrow="false"
              overlay-class-name="pc-nav-popup"
            >
              <span class="pc-nav__item pc-nav__item--has-arrow" :class="{ 'is-open': assetsMenuVisible }">
                {{ t('tabbar.assets') }}
                <t-icon name="chevron-down" class="pc-nav__caret" />
              </span>
              <template #content>
                <div class="pc-nav-dropdown">
                  <router-link to="/assets" class="pc-nav-dropdown__item">
                    <t-icon name="wallet" class="pc-nav-dropdown__icon" />
                    <span>{{ t('tabbar.assets') }}</span>
                  </router-link>
                  <router-link to="/deposit" class="pc-nav-dropdown__item">
                    <t-icon name="arrow-down" class="pc-nav-dropdown__icon" />
                    <span>{{ t('deposit.title') }}</span>
                  </router-link>
                  <router-link to="/withdraw" class="pc-nav-dropdown__item">
                    <t-icon name="arrow-up" class="pc-nav-dropdown__icon" />
                    <span>{{ t('withdraw.title') }}</span>
                  </router-link>
                  <router-link to="/assetTransfer" class="pc-nav-dropdown__item">
                    <t-icon name="swap" class="pc-nav-dropdown__icon" />
                    <span>{{ t('assetTransfer.title') }}</span>
                  </router-link>
                  <router-link to="/convert" class="pc-nav-dropdown__item">
                    <t-icon name="refresh" class="pc-nav-dropdown__icon" />
                    <span>{{ t('convert.title') }}</span>
                  </router-link>
                  <router-link to="/assetChangeLog" class="pc-nav-dropdown__item">
                    <t-icon name="view-list" class="pc-nav-dropdown__icon" />
                    <span>{{ t('assetChangeLog.title') }}</span>
                  </router-link>
                </div>
              </template>
            </t-popup>
          </div>
        </template>
      </nav>

      <!-- 右侧操作区 -->
      <div class="pc-header__right">
        <template v-if="mode === 'main'">
          <!-- 已登录：用户菜单 -->
          <t-popup
            v-if="userStore.isLoggedIn"
            trigger="hover"
            placement="bottom-right"
            :show-arrow="false"
            overlay-class-name="pc-user-popup"
          >
            <button type="button" class="pc-user-trigger">
              <span class="pc-user-avatar">{{ avatarLetter }}</span>
              <span class="pc-user-name">{{ displayName }}</span>
              <t-icon name="chevron-down" class="pc-nav__caret" />
            </button>
            <template #content>
              <div class="pc-user-dropdown">
                <router-link to="/account/overview" class="pc-user-dropdown__item">
                  <t-icon name="dashboard" class="pc-user-dropdown__icon" />
                  <span>{{ t('account.nav.overview') }}</span>
                </router-link>
                <router-link to="/account/security" class="pc-user-dropdown__item">
                  <t-icon name="lock-on" class="pc-user-dropdown__icon" />
                  <span>{{ t('account.nav.security') }}</span>
                </router-link>
                <div class="pc-user-dropdown__divider" />
                <button type="button" class="pc-user-dropdown__item pc-user-dropdown__item--danger" @click="onLogout">
                  <t-icon name="poweroff" class="pc-user-dropdown__icon" />
                  <span>{{ t('my.logout') }}</span>
                </button>
              </div>
            </template>
          </t-popup>
          <!-- 未登录：登录/注册按钮 -->
          <template v-else>
            <button type="button" class="pc-auth-btn pc-auth-btn--login" @click="router.push('/login')">
              {{ t('common.login') }}
            </button>
            <button type="button" class="pc-auth-btn pc-auth-btn--register" @click="router.push('/register')">
              {{ t('common.register') }}
            </button>
          </template>

          <!-- 已登录：消息中心入口（常驻图标 + 未读徽标） -->
          <t-tooltip v-if="userStore.isLoggedIn" :content="t('messageList.title')" placement="bottom">
            <t-badge :count="unreadCount" :max-count="99" size="small">
              <button
                type="button"
                class="pc-msg-trigger"
                :class="{ 'is-active': isMessagePage }"
                :aria-label="t('messageList.title')"
                @click="router.push({ name: 'messageList' })"
              >
                <t-icon :name="unreadCount > 0 ? 'notification-filled' : 'notification'" size="18px" />
              </button>
            </t-badge>
          </t-tooltip>
        </template>

        <!-- auth 模式：显示切换链接 -->
        <button v-else type="button" class="pc-auth-btn pc-auth-btn--login" @click="router.push(authAction.to)">
          {{ authAction.label }}
        </button>

        <!-- 资产折算货币：hover 展开，选中即生效（仅登录用户，游客无总资产可折算） -->
        <t-popup
          v-if="userStore.isLoggedIn"
          trigger="hover"
          placement="bottom-right"
          :show-arrow="false"
          overlay-class-name="pc-fiat-popup"
        >
          <button
            type="button"
            class="pc-fiat-trigger"
            :aria-label="t('displayCurrency.title')"
          >
            <t-icon name="currency-exchange" size="16px" />
            <span>{{ appStore.effectiveDisplayFiat }}</span>
            <t-icon name="chevron-down" class="pc-nav__caret" />
          </button>
          <template #content>
            <div class="pc-fiat-dropdown">
              <div class="pc-fiat-dropdown__list">
                <button
                  v-for="item in fiatOptions"
                  :key="item.fiatCode"
                  type="button"
                  :disabled="!isFiatAvailable(item)"
                  :class="{ 'is-active': item.fiatCode === appStore.effectiveDisplayFiat }"
                  @click="onFiatChange(item)"
                >
                  <span class="pc-fiat-dropdown__label">
                    <b>{{ item.fiatName || item.fiatCode }}</b>
                    <em>{{ item.fiatCode }}</em>
                  </span>
                  <span v-if="!isFiatAvailable(item)" class="pc-fiat-dropdown__tag">{{ t('displayCurrency.unsupported') }}</span>
                  <t-icon v-else-if="item.fiatCode === appStore.effectiveDisplayFiat" name="check" />
                </button>
                <p v-if="!fiatOptions.length" class="pc-fiat-dropdown__empty">{{ t('displayCurrency.empty') }}</p>
              </div>
              <p class="pc-fiat-dropdown__hint">{{ t('displayCurrency.desc') }}</p>
            </div>
          </template>
        </t-popup>

        <!-- 语言切换 -->
        <t-popup
          trigger="hover"
          placement="bottom-right"
          :show-arrow="false"
          overlay-class-name="pc-lang-popup"
        >
          <button type="button" class="pc-lang-trigger">
            <t-icon name="earth" />
            <span>{{ currentLangLabel }}</span>
            <t-icon name="chevron-down" class="pc-nav__caret" />
          </button>
          <template #content>
            <div class="pc-lang-dropdown">
              <button
                v-for="item in langOptions"
                :key="item.value"
                type="button"
                :class="{ 'is-active': item.value === currentLang }"
                @click="onLangChange(item.value)"
              >
                <span>{{ item.label }}</span>
                <t-icon v-if="item.value === currentLang" name="check" />
              </button>
            </div>
          </template>
        </t-popup>

        <!-- 主题切换：左日间 / 右夜间，并排分段 -->
        <div class="pc-theme-switch" role="group" :aria-label="t('theme.label')">
          <t-tooltip :content="t('theme.light')" placement="bottom">
            <button
              type="button"
              class="pc-theme-switch__btn"
              :class="{ 'is-active': theme === 'light' }"
              :aria-label="t('theme.light')"
              :aria-pressed="theme === 'light'"
              @click="setTheme('light')"
            >
              <t-icon name="sunny" size="18px" />
            </button>
          </t-tooltip>
          <t-tooltip :content="t('theme.dark')" placement="bottom">
            <button
              type="button"
              class="pc-theme-switch__btn"
              :class="{ 'is-active': theme === 'dark' }"
              :aria-label="t('theme.dark')"
              :aria-pressed="theme === 'dark'"
              @click="setTheme('dark')"
            >
              <t-icon name="moon" size="18px" />
            </button>
          </t-tooltip>
        </div>

        <!-- 下载 APP：悬停展示下载二维码 -->
        <t-popup
          v-if="appDownloadUrl"
          trigger="hover"
          placement="bottom-right"
          :show-arrow="false"
          overlay-class-name="pc-app-popup"
        >
          <button
            type="button"
            class="pc-app-trigger"
            :aria-label="t('appUpdate.downloadApp')"
            @click="openAppDownload"
          >
            <t-icon name="download" size="18px" />
          </button>
          <template #content>
            <div class="pc-app-card">
              <t-qrcode :value="appDownloadUrl" :size="140" type="canvas" />
              <p class="pc-app-card__hint">{{ t('appUpdate.scanToDownload') }}</p>
            </div>
          </template>
        </t-popup>
      </div>
    </div>
  </header>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { useI18n } from 'vue-i18n';

import { MessagePlugin } from 'tdesign-vue-next';

import { apiData } from '@/api/http';
import { memberNotificationApi } from '@/api/modules';
import type { C2cFiatOption } from '@/api/types';
import { setLang, SUPPORTED_LANGS } from '@/locale';
import type { Lang } from '@/locale';
import { useAppTheme } from '@/composables/useAppTheme';
import { useAppDownload } from '@/composables/useAppDownload';
import { useAppStore, useUserStore } from '@/store';
import { isFiatAvailable, loadAllFiats } from '@/utils/fiat';

const props = withDefaults(defineProps<{ mode?: 'main' | 'auth' }>(), { mode: 'main' });

const router = useRouter();
const route = useRoute();
const { t, locale } = useI18n();
const userStore = useUserStore();
const appStore = useAppStore();
const { theme, setTheme } = useAppTheme();
const { appDownloadUrl, ensureAppDownloadUrl } = useAppDownload();

const langOptions = SUPPORTED_LANGS.map((value) => ({
  label: value === 'zh-CN' ? '简体中文' : value === 'zh-TW' ? '繁體中文' : 'English',
  value,
}));
const currentLang = computed(() => locale.value as Lang);
const currentLangLabel = computed(() => langOptions.find((item) => item.value === currentLang.value)?.label ?? '');
const displayName = computed(() => userStore.memberInfo.nickName || userStore.accountId.slice(0, 6) || 'UID');
const avatarLetter = computed(() => (displayName.value || 'U').slice(0, 1).toUpperCase());
const isMessagePage = computed(() => route.name === 'messageList');

/** 游客态（未登录）：只暴露后端放行过的公开行情入口 */
const guestNav = computed(() => !userStore.isLoggedIn);

const authAction = computed(() => route.name === 'login'
  ? { label: t('common.register'), to: '/register' }
  : { label: t('common.login'), to: '/login' });

const unreadCount = ref(0);
let unreadTimer: ReturnType<typeof setInterval> | null = null;

/** 资产折算货币选项（含停用/无汇率态，按可用性置灰），来自全局缓存，首个页面请求后各页复用 */
const fiatOptions = ref<C2cFiatOption[]>([]);

/** 主导航下拉（t-popup 受控，仅用于矢标旋转与路由切换后收起） */
const perpMenuVisible = ref(false);
const assetsMenuVisible = ref(false);

async function loadUnreadCount() {
  if (props.mode !== 'main' || !userStore.isLoggedIn) { unreadCount.value = 0; return; }
  try {
    unreadCount.value = Number(await apiData(memberNotificationApi.countUnread()) || 0);
  } catch {
    unreadCount.value = 0;
  }
}

async function loadFiatOptions() {
  // 保留停用/无汇率的法币：置灰显示"暂不支持"，避免已选币种被后端停用后从列表里消失
  fiatOptions.value = await loadAllFiats();
}

function onFiatChange(item: C2cFiatOption) {
  if (!isFiatAvailable(item)) return;
  if (item.fiatCode === appStore.effectiveDisplayFiat) return;
  appStore.setDisplayFiat(item.fiatCode);
  MessagePlugin.success(t('common.saved'));
}

function onNotificationChanged() { void loadUnreadCount(); }

onMounted(() => {
  void ensureAppDownloadUrl();
  if (props.mode !== 'main') return;
  void loadUnreadCount();
  if (userStore.isLoggedIn) void loadFiatOptions();
  unreadTimer = setInterval(() => { void loadUnreadCount(); }, 20000);
  window.addEventListener('notification-changed', onNotificationChanged);
});

watch(() => userStore.isLoggedIn, (loggedIn) => {
  void loadUnreadCount();
  if (loggedIn) void loadFiatOptions();
});

watch(() => route.fullPath, () => {
  perpMenuVisible.value = false;
  assetsMenuVisible.value = false;
});

onBeforeUnmount(() => {
  if (unreadTimer) clearInterval(unreadTimer);
  window.removeEventListener('notification-changed', onNotificationChanged);
});

function onLangChange(value: Lang) {
  setLang(value);
}

/** 点击下载图标：与二维码同源，直接打开下载地址 */
function openAppDownload() {
  if (!appDownloadUrl.value) return;
  window.open(appDownloadUrl.value, '_blank', 'noopener,noreferrer');
}

async function onLogout() {
  await userStore.logout();
  router.push('/home');
}
</script>

<style scoped>
.pc-header {
  height: var(--pc-header-height);
  background: var(--pc-surface);
  border-bottom: 1px solid var(--pc-border);
  position: sticky;
  top: 0;
  z-index: var(--pc-z-header);
  backdrop-filter: blur(12px);
  background: rgba(14, 14, 18, 0.85);
}
.theme-light .pc-header {
  background: rgba(255, 255, 255, 0.9);
}
.pc-header--auth {
  backdrop-filter: none;
  background: var(--pc-surface);
}

.pc-header__inner {
  max-width: var(--pc-container-width);
  height: 100%;
  margin: 0 auto;
  padding: 0 var(--pc-space-lg);
  display: flex;
  align-items: center;
  gap: var(--pc-space-xl);
}

/* ── Logo ── */
.pc-brand {
  display: flex;
  align-items: center;
  gap: 10px;
  cursor: pointer;
  flex-shrink: 0;
}
.pc-brand__mark {
  width: 32px;
  height: 32px;
  border-radius: 8px;
  background: linear-gradient(135deg, var(--pc-gold), var(--pc-gold-deep));
  color: var(--pc-bg);
  font-weight: 800;
  font-size: 18px;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: var(--pc-shadow-sm);
}
.pc-brand__name {
  font-weight: 700;
  font-size: var(--pc-font-lg);
  letter-spacing: 1.5px;
  color: var(--pc-gold);
}

/* ── 主导航 ── */
.pc-nav {
  display: flex;
  align-items: center;
  gap: 4px;
  flex: 1;
  height: 100%;
}
.pc-nav__item {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  height: 100%;
  padding: 0 14px;
  color: var(--pc-text-muted);
  text-decoration: none;
  font-size: var(--pc-font-md);
  font-weight: 500;
  white-space: nowrap;
  cursor: pointer;
  transition: color var(--pc-transition);
  position: relative;
}
.pc-nav__item:hover {
  color: var(--pc-text-bright);
}
.pc-nav__item.router-link-active {
  color: var(--pc-gold);
}
.pc-nav__item.router-link-active::after {
  content: '';
  position: absolute;
  bottom: 0;
  left: 14px;
  right: 14px;
  height: 2px;
  background: var(--pc-gold);
  border-radius: 1px;
}
.pc-nav__item--has-arrow {
  cursor: default;
}
.pc-nav__item--has-arrow:hover {
  color: var(--pc-text-bright);
}
.pc-nav__caret {
  font-size: 12px;
  transition: transform var(--pc-transition);
}
.pc-nav__item--has-arrow.is-open .pc-nav__caret {
  transform: rotate(180deg);
}

/* ── 下拉容器（弹层内容由 t-popup 挂到 body，样式见全局 .pc-nav-popup）── */
.pc-nav__group {
  display: flex;
  align-items: center;
  height: 100%;
}

/* ── 右侧操作区 ── */
.pc-header__right {
  display: flex;
  align-items: center;
  gap: var(--pc-space-md);
  flex-shrink: 0;
}

/* ── 认证按钮 ── */
.pc-auth-btn {
  padding: 7px 18px;
  border: 1px solid transparent;
  border-radius: var(--pc-radius-sm);
  font-size: var(--pc-font-md);
  font-weight: 600;
  cursor: pointer;
  transition: all var(--pc-transition);
  white-space: nowrap;
}
.pc-auth-btn--login {
  background: transparent;
  border-color: var(--pc-border-strong);
  color: var(--pc-text-secondary);
}
.pc-auth-btn--login:hover {
  border-color: var(--pc-gold);
  color: var(--pc-gold);
}
.pc-auth-btn--register {
  background: var(--pc-gold);
  border-color: var(--pc-gold);
  color: var(--pc-bg);
}
.pc-auth-btn--register:hover {
  background: var(--pc-gold-light);
  border-color: var(--pc-gold-light);
  box-shadow: var(--pc-shadow-gold);
}

/* ── 用户菜单 ── */
.pc-user-trigger {
  display: flex;
  align-items: center;
  gap: 8px;
  height: 100%;
  padding: 0 4px 0 8px;
  border: 0;
  background: transparent;
  cursor: pointer;
  transition: opacity var(--pc-transition);
}
.pc-user-trigger:hover {
  opacity: 0.8;
}
.pc-user-avatar {
  width: 28px;
  height: 28px;
  border-radius: var(--pc-radius-full);
  background: linear-gradient(135deg, var(--pc-gold), var(--pc-gold-deep));
  color: var(--pc-bg);
  font-size: var(--pc-font-sm);
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
}
.pc-user-name {
  font-size: var(--pc-font-base);
  color: var(--pc-text-secondary);
  max-width: 120px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

/* ── 语言切换 ── */
.pc-lang-trigger {
  display: flex;
  align-items: center;
  gap: 6px;
  height: 100%;
  padding: 0 4px;
  border: 0;
  background: transparent;
  font-size: var(--pc-font-md);
  color: var(--pc-text-muted);
  cursor: pointer;
  transition: color var(--pc-transition);
  white-space: nowrap;
}
.pc-lang-trigger:hover {
  color: var(--pc-gold);
}

/* ── 资产折算货币 ── */
.pc-fiat-trigger {
  display: flex;
  align-items: center;
  gap: 6px;
  height: 100%;
  padding: 0 4px;
  border: 0;
  background: transparent;
  font-size: var(--pc-font-md);
  color: var(--pc-text-muted);
  cursor: pointer;
  transition: color var(--pc-transition);
  white-space: nowrap;
}
.pc-fiat-trigger:hover {
  color: var(--pc-gold);
}
.pc-fiat-trigger:focus-visible {
  outline: 2px solid var(--pc-gold);
  outline-offset: 2px;
}

/* ── 主题切换（日间 / 夜间 分段）── */
.pc-theme-switch {
  display: flex;
  align-items: center;
  gap: 2px;
  padding: 2px;
  border: 1px solid var(--pc-border);
  border-radius: var(--pc-radius-sm);
  background: var(--pc-surface-hover);
}
.pc-theme-switch__btn {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 26px;
  height: 26px;
  padding: 0;
  border: 0;
  border-radius: calc(var(--pc-radius-sm) - 2px);
  background: transparent;
  color: var(--pc-text-muted);
  cursor: pointer;
  transition: background var(--pc-transition-fast), color var(--pc-transition-fast);
}
.pc-theme-switch__btn:hover {
  color: var(--pc-gold);
}
.pc-theme-switch__btn.is-active {
  background: var(--pc-surface);
  color: var(--pc-gold);
  box-shadow: var(--pc-shadow-sm);
}
.pc-theme-switch__btn:focus-visible {
  outline: 2px solid var(--pc-gold);
  outline-offset: 2px;
}

/* ── 消息中心入口 ── */
.pc-msg-trigger {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 30px;
  height: 30px;
  padding: 0;
  border: 0;
  border-radius: var(--pc-radius-sm);
  background: transparent;
  color: var(--pc-text-muted);
  cursor: pointer;
  transition: background var(--pc-transition-fast), color var(--pc-transition-fast);
}
.pc-msg-trigger:hover {
  background: var(--pc-surface-hover);
  color: var(--pc-gold);
}
.pc-msg-trigger.is-active {
  background: rgba(var(--pc-gold-rgb), 0.12);
  color: var(--pc-gold);
}
.pc-msg-trigger:focus-visible {
  outline: 2px solid var(--pc-gold);
  outline-offset: 2px;
}

/* ── 下载 APP ── */
.pc-app-trigger {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 30px;
  height: 30px;
  padding: 0;
  border: 0;
  border-radius: var(--pc-radius-sm);
  background: transparent;
  color: var(--pc-text-muted);
  cursor: pointer;
  transition: background var(--pc-transition-fast), color var(--pc-transition-fast);
}
.pc-app-trigger:hover {
  background: var(--pc-surface-hover);
  color: var(--pc-gold);
}
.pc-app-trigger:focus-visible {
  outline: 2px solid var(--pc-gold);
  outline-offset: 2px;
}
</style>

<style>
/* ── 主导航下拉弹窗（全局样式）── */
.pc-nav-popup .t-popup__content {
  padding: 0;
  background: transparent;
  border: none;
  box-shadow: none;
}
.pc-nav-popup .pc-nav-dropdown {
  min-width: 180px;
  padding: 6px;
  background: var(--pc-surface);
  border: 1px solid var(--pc-border);
  border-radius: var(--pc-radius-md);
  box-shadow: var(--pc-shadow-lg);
}
.pc-nav-popup .pc-nav-dropdown__item {
  display: flex;
  align-items: center;
  gap: 10px;
  width: 100%;
  padding: 10px 12px;
  border: 0;
  border-radius: var(--pc-radius-sm);
  background: transparent;
  color: var(--pc-text-secondary);
  font-size: var(--pc-font-base);
  text-align: left;
  text-decoration: none;
  white-space: nowrap;
  cursor: pointer;
  transition: all var(--pc-transition-fast);
}
.pc-nav-popup .pc-nav-dropdown__item:hover {
  background: var(--pc-surface-hover);
  color: var(--pc-gold);
}
.pc-nav-popup .pc-nav-dropdown__icon {
  font-size: 16px;
  flex-shrink: 0;
  opacity: 0.7;
}

/* ── 语言弹窗（全局样式）── */
.pc-lang-popup .t-popup__content {
  padding: 0;
  background: transparent;
  border: none;
  box-shadow: none;
}
.pc-lang-popup .pc-lang-dropdown {
  min-width: 150px;
  padding: 6px;
  background: var(--pc-surface);
  border: 1px solid var(--pc-border);
  border-radius: var(--pc-radius-md);
  box-shadow: var(--pc-shadow-lg);
}
.pc-lang-popup .pc-lang-dropdown button {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  width: 100%;
  padding: 8px 12px;
  border: 0;
  border-radius: var(--pc-radius-sm);
  background: transparent;
  color: var(--pc-text-secondary);
  font-size: var(--pc-font-base);
  text-align: left;
  white-space: nowrap;
  cursor: pointer;
  transition: all var(--pc-transition-fast);
}
.pc-lang-popup .pc-lang-dropdown button:hover,
.pc-lang-popup .pc-lang-dropdown button.is-active {
  background: var(--pc-surface-hover);
  color: var(--pc-gold);
}

/* ── 折算货币弹窗（全局样式）── */
.pc-fiat-popup .t-popup__content {
  padding: 0;
  background: transparent;
  border: none;
  box-shadow: none;
}
.pc-fiat-popup .pc-fiat-dropdown {
  width: 240px;
  padding: 6px;
  background: var(--pc-surface);
  border: 1px solid var(--pc-border);
  border-radius: var(--pc-radius-md);
  box-shadow: var(--pc-shadow-lg);
}
.pc-fiat-popup .pc-fiat-dropdown__list {
  max-height: 300px;
  overflow-y: auto;
}
.pc-fiat-popup .pc-fiat-dropdown__list button {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  width: 100%;
  padding: 8px 12px;
  border: 0;
  border-radius: var(--pc-radius-sm);
  background: transparent;
  color: var(--pc-text-secondary);
  font-size: var(--pc-font-base);
  text-align: left;
  cursor: pointer;
  transition: all var(--pc-transition-fast);
}
.pc-fiat-popup .pc-fiat-dropdown__list button:hover:not(:disabled) {
  background: var(--pc-surface-hover);
  color: var(--pc-gold);
}
.pc-fiat-popup .pc-fiat-dropdown__list button.is-active {
  background: rgba(var(--pc-gold-rgb), 0.08);
  color: var(--pc-gold);
}
.pc-fiat-popup .pc-fiat-dropdown__list button:disabled {
  color: var(--pc-text-dim);
  cursor: not-allowed;
}
.pc-fiat-popup .pc-fiat-dropdown__label {
  display: flex;
  align-items: baseline;
  gap: 8px;
  min-width: 0;
}
.pc-fiat-popup .pc-fiat-dropdown__label b {
  font-weight: 500;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.pc-fiat-popup .pc-fiat-dropdown__label em {
  flex-shrink: 0;
  font-style: normal;
  font-size: var(--pc-font-xs);
  color: var(--pc-text-dim);
}
.pc-fiat-popup .pc-fiat-dropdown__tag {
  flex-shrink: 0;
  font-size: 11px;
  color: var(--pc-text-dim);
}
.pc-fiat-popup .pc-fiat-dropdown__empty {
  margin: 0;
  padding: 18px 12px;
  font-size: 12px;
  color: var(--pc-text-dim);
  text-align: center;
}
.pc-fiat-popup .pc-fiat-dropdown__hint {
  margin: 6px 0 0;
  padding: 8px 12px 2px;
  border-top: 1px solid var(--pc-border);
  font-size: 11px;
  line-height: 1.6;
  color: var(--pc-text-dim);
}

/* ── 下载 APP 弹窗（全局样式）── */
.pc-app-popup .t-popup__content {
  padding: 0;
  background: transparent;
  border: none;
  box-shadow: none;
}
.pc-app-popup .pc-app-card {
  display: flex;
  flex-direction: column;
  align-items: center;
  margin-top: 6px;
  padding: 12px;
  background: var(--pc-surface);
  border: 1px solid var(--pc-border);
  border-radius: var(--pc-radius-md);
  box-shadow: var(--pc-shadow-lg);
}
.pc-app-popup .pc-app-card__hint {
  margin: 8px 0 0;
  font-size: 12px;
  line-height: 1.4;
  color: var(--pc-text-muted);
  text-align: center;
  white-space: nowrap;
}

/* ── 用户菜单弹窗（全局样式）── */
.pc-user-popup .t-popup__content {
  padding: 0;
  background: transparent;
  border: none;
  box-shadow: none;
}
.pc-user-dropdown {
  min-width: 180px;
  padding: 6px;
  background: var(--pc-surface);
  border: 1px solid var(--pc-border);
  border-radius: var(--pc-radius-md);
  box-shadow: var(--pc-shadow-lg);
}
.pc-user-dropdown__item {
  display: flex;
  align-items: center;
  gap: 10px;
  width: 100%;
  padding: 10px 12px;
  border: 0;
  border-radius: var(--pc-radius-sm);
  background: transparent;
  color: var(--pc-text-secondary);
  font-size: var(--pc-font-base);
  text-align: left;
  text-decoration: none;
  white-space: nowrap;
  cursor: pointer;
  transition: all var(--pc-transition-fast);
}
.pc-user-dropdown__item:hover {
  background: var(--pc-surface-hover);
  color: var(--pc-gold);
}
.pc-user-dropdown__item--danger:hover {
  color: var(--pc-danger);
  background: var(--pc-down-soft);
}
.pc-user-dropdown__icon {
  font-size: 16px;
  flex-shrink: 0;
  opacity: 0.7;
}
.pc-user-dropdown__divider {
  height: 1px;
  background: var(--pc-border);
  margin: 4px 0;
}
</style>

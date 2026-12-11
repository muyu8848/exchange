import { computed, ref } from 'vue';

export type AppTheme = 'dark' | 'light';

const STORAGE_KEY = 'app_theme';
const theme = ref<AppTheme>('light');

/**
 * 主题切换：暗色 / 亮色
 * CSS 变量与 TDesign 品牌色覆盖已由 style/index.less 统一管理，
 * 此处仅需切换 class & data-theme 属性即可。
 */
function applyTheme(mode: AppTheme) {
  if (typeof document === 'undefined') return;
  const root = document.documentElement;
  root.classList.toggle('theme-dark', mode === 'dark');
  root.classList.toggle('theme-light', mode === 'light');
  root.setAttribute('theme-mode', mode === 'dark' ? 'dark' : 'light');
  // data-theme 用于 CSS 选择器降级
  root.setAttribute('data-theme', mode);
}

export function setAppTheme(mode: AppTheme) {
  theme.value = mode === 'dark' ? 'dark' : 'light';
  localStorage.setItem(STORAGE_KEY, theme.value);
  applyTheme(theme.value);
}

export function initAppTheme() {
  const saved = localStorage.getItem(STORAGE_KEY);
  // 默认日间模式
  setAppTheme(saved === 'dark' ? 'dark' : 'light');
}

export function useAppTheme() {
  return {
    theme: computed(() => theme.value),
    isDark: computed(() => theme.value === 'dark'),
    isLight: computed(() => theme.value === 'light'),
    setTheme: setAppTheme,
    initTheme: initAppTheme,
    toggleTheme: () => setAppTheme(theme.value === 'dark' ? 'light' : 'dark'),
  };
}

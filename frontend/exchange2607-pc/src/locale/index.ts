import { createI18n } from 'vue-i18n';
import zhCN from './zh-CN';
import zhTW from './zh-TW';
import enUS from './en-US';

const LANG_KEY = 'currentLang';
export const SUPPORTED_LANGS = ['zh-CN', 'zh-TW', 'en-US'] as const;
export type Lang = (typeof SUPPORTED_LANGS)[number];

function getInitialLang(): Lang {
  const saved = localStorage.getItem(LANG_KEY);
  return SUPPORTED_LANGS.includes(saved as Lang) ? (saved as Lang) : 'zh-CN';
}

const i18n = createI18n({
  locale: getInitialLang(),
  fallbackLocale: 'zh-CN',
  messages: { 'zh-CN': zhCN, 'zh-TW': zhTW, 'en-US': enUS },
  legacy: false,
});

export function setLang(lang: Lang) {
  i18n.global.locale.value = lang;
  localStorage.setItem(LANG_KEY, lang);
  document.documentElement.lang = lang;
}

setLang(getInitialLang());

export default i18n;

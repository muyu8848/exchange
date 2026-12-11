import { defineStore } from 'pinia';

export const useAppStore = defineStore('app', {
  state: () => ({
    displayFiatCode: 'CNY',
  }),
  getters: {
    effectiveDisplayFiat: (state) => state.displayFiatCode || 'CNY',
  },
  actions: {
    setDisplayFiat(code: string) {
      this.displayFiatCode = code;
    },
  },
  persist: {
    key: 'pc-app',
    paths: ['displayFiatCode'],
  },
});

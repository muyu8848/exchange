import { computed, ref } from 'vue';

import { apiData } from '@/api/http';
import { spotSymbolApi, perpetualApi, contractSymbolApi } from '@/api/modules';

export type MarketCategory = 'spot' | 'perp' | 'second';
export type SubTab = 'hot' | 'gain' | 'loss';

export interface MarketPair {
  symbolCode: string;
  base: string;
  quote: string;
  baseCurrencyCode?: string;
  closePrice?: string;
  chg?: string;
  openPrice?: string;
  highestPrice?: string;
  lowestPrice?: string;
  [key: string]: unknown;
}

const cache = new Map<MarketCategory, MarketPair[]>();

function splitSymbol(code: string) {
  const parts = (code || '').split(/[-/]/);
  return { base: parts[0] || '', quote: parts[1] || '' };
}

function mapRaw(list: any[]): MarketPair[] {
  return (list || []).map((item) => {
    const { base, quote } = splitSymbol(item.symbolCode);
    return {
      symbolCode: item.symbolCode,
      base,
      quote,
      baseCurrencyCode: item.baseCurrencyCode,
      closePrice: item.closePrice,
      chg: item.chg,
      openPrice: item.openPrice,
      highestPrice: item.highestPrice,
      lowestPrice: item.lowestPrice,
    };
  });
}

async function fetchRaw(category: MarketCategory): Promise<any[]> {
  if (category === 'spot') return await apiData(spotSymbolApi.findEnableSymbol());
  if (category === 'perp') return await apiData(perpetualApi.findEnableSymbols());
  return await apiData(contractSymbolApi.findEnableSymbol());
}

export function useMarkets() {
  const activeTab = ref<MarketCategory>('spot');
  const activeSubTab = ref<SubTab>('hot');
  const keyword = ref('');
  const loading = ref(false);
  const error = ref(false);
  const items = ref<MarketPair[]>([]);
  let pollTimer: ReturnType<typeof setInterval> | null = null;

  async function load(category: MarketCategory, force = false) {
    if (!force && cache.has(category)) {
      items.value = cache.get(category) || [];
      return;
    }
    loading.value = true;
    error.value = false;
    try {
      const list = mapRaw(await fetchRaw(category));
      cache.set(category, list);
      if (category === activeTab.value) items.value = list;
    } catch {
      if (cache.has(category)) items.value = cache.get(category) || [];
      else error.value = true;
    } finally {
      loading.value = false;
    }
  }

  async function refreshPrices(category: MarketCategory) {
    try {
      const list = mapRaw(await fetchRaw(category));
      if (category !== activeTab.value) return;
      const fresh = new Map(list.map((i) => [i.symbolCode, i]));
      items.value.forEach((row) => {
        const n = fresh.get(row.symbolCode);
        if (n) {
          row.closePrice = n.closePrice;
          row.chg = n.chg;
          row.highestPrice = n.highestPrice;
          row.lowestPrice = n.lowestPrice;
        }
      });
      cache.set(category, items.value);
    } catch { /* 静默 */ }
  }

  function startPolling() {
    stopPolling();
    pollTimer = setInterval(() => refreshPrices(activeTab.value), 3000);
  }

  function stopPolling() {
    if (pollTimer) clearInterval(pollTimer);
    pollTimer = null;
  }

  function switchTab(tab: MarketCategory) {
    activeTab.value = tab;
    load(tab);
  }

  const displayList = computed(() => {
    const kw = keyword.value.trim().toLowerCase();
    let list = items.value.filter((i) =>
      !kw || i.symbolCode.toLowerCase().includes(kw) || i.base.toLowerCase().includes(kw) || i.quote.toLowerCase().includes(kw),
    );
    if (activeSubTab.value === 'gain') list = [...list].sort((a, b) => (parseFloat(b.chg || '0') || 0) - (parseFloat(a.chg || '0') || 0));
    if (activeSubTab.value === 'loss') list = [...list].sort((a, b) => (parseFloat(a.chg || '0') || 0) - (parseFloat(b.chg || '0') || 0));
    return list;
  });

  return { activeTab, activeSubTab, keyword, loading, error, displayList, load, switchTab, startPolling, stopPolling, refreshPrices, cache };
}

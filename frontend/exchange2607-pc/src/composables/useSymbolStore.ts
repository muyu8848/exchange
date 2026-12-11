import { ref } from 'vue';

import { apiData } from '@/api/http';
import { spotSymbolApi, perpetualApi } from '@/api/modules';

const spotSymbols = ref<any[]>([]);
const perpSymbols = ref<any[]>([]);
const lastSpotSymbol = ref(localStorage.getItem('lastSpotSymbol') || 'BTC-USDT');
const lastPerpSymbol = ref(localStorage.getItem('lastPerpSymbol') || 'BTC-USDT');
const pendingSpotSymbol = ref('');
const pendingPerpSymbol = ref('');
const spotLoading = ref(false);
const perpLoading = ref(false);

function resolveDefault(list: any[], last: string, fallback: string) {
  if (last && list.some((i) => i.symbolCode === last)) return last;
  return list?.[0]?.symbolCode || fallback;
}

async function loadSpotSymbols(force = false) {
  if (spotLoading.value) return;
  if (spotSymbols.value.length && !force) return;
  spotLoading.value = true;
  try {
    spotSymbols.value = await apiData(spotSymbolApi.findEnableSymbol()) || [];
  } finally {
    spotLoading.value = false;
  }
}

async function loadPerpSymbols(force = false) {
  if (perpLoading.value) return;
  if (perpSymbols.value.length && !force) return;
  perpLoading.value = true;
  try {
    perpSymbols.value = await apiData(perpetualApi.findEnableSymbols()) || [];
  } finally {
    perpLoading.value = false;
  }
}

function requestSpot(symbolCode: string) {
  pendingSpotSymbol.value = symbolCode;
  lastSpotSymbol.value = symbolCode;
  localStorage.setItem('lastSpotSymbol', symbolCode);
}

function requestPerp(symbolCode: string) {
  pendingPerpSymbol.value = symbolCode;
  lastPerpSymbol.value = symbolCode;
  localStorage.setItem('lastPerpSymbol', symbolCode);
}

function consumeSpot() {
  const code = pendingSpotSymbol.value;
  pendingSpotSymbol.value = '';
  return code;
}

function consumePerp() {
  const code = pendingPerpSymbol.value;
  pendingPerpSymbol.value = '';
  return code;
}

export function useSymbolStore() {
  return {
    spotSymbols,
    perpSymbols,
    spotLoading,
    perpLoading,
    loadSpotSymbols,
    loadPerpSymbols,
    requestSpot,
    requestPerp,
    consumeSpot,
    consumePerp,
    getDefaultSpot: () => resolveDefault(spotSymbols.value, lastSpotSymbol.value, 'BTC-USDT'),
    getDefaultPerp: () => resolveDefault(perpSymbols.value, lastPerpSymbol.value, 'BTC-USDT'),
  };
}

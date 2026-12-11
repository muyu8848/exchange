import type { Router } from 'vue-router';

import type { MarketCategory } from '@/composables/useMarkets';
import { useSymbolStore } from '@/composables/useSymbolStore';

/** 行情价格：按原始值的小数位展示（最多 8 位），缺失显示 -- */
export function formatMarketPrice(value?: string | number | null): string {
  if (value === null || value === undefined || value === '') return '--';
  const text = String(value);
  const decimals = text.includes('.') ? text.split('.')[1].length : 2;
  return Number(value).toLocaleString('en-US', {
    minimumFractionDigits: Math.min(decimals, 8),
    maximumFractionDigits: 8,
  });
}

/** 行情涨跌幅：数值本身已是百分数，带正负号 */
export function formatMarketChg(value?: string | number | null): string {
  if (value === null || value === undefined || value === '') return '--';
  const v = parseFloat(String(value)) || 0;
  return `${v >= 0 ? '+' : ''}${v.toFixed(2)}%`;
}

/** 涨跌颜色 class */
export function marketChgClass(chg?: string | number | null): 'up' | 'down' | 'flat' {
  const v = parseFloat(String(chg ?? '0')) || 0;
  return v > 0 ? 'up' : v < 0 ? 'down' : 'flat';
}

/** 按市场分类跳转到对应交易页 */
export function openMarket(category: MarketCategory, symbolCode: string, router: Router): void {
  const code = String(symbolCode || '');
  if (!code) return;
  const symbolStore = useSymbolStore();
  if (category === 'spot') {
    symbolStore.requestSpot(code);
    router.push({ name: 'spotTrade', query: { symbolCode: code } });
  } else if (category === 'perp') {
    symbolStore.requestPerp(code);
    router.push({ name: 'perpTrade', query: { symbolCode: code } });
  } else {
    router.push({ name: 'secondContractTrade', query: { symbolCode: code } });
  }
}

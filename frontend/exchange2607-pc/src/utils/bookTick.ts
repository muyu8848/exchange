import type { PriceGroupOption } from './priceGroups'

const KEY_PREFIX = 'bookTick'

/** 读取交易对记忆的盘口精度 */
export function getBookTick(bizType: string, symbolCode: string): string {
  try {
    return window.localStorage.getItem(`${KEY_PREFIX}:${bizType}:${symbolCode}`) || ''
  } catch {
    return ''
  }
}

/** 记忆交易对选择的盘口精度 */
export function setBookTick(bizType: string, symbolCode: string, tick: string) {
  try {
    window.localStorage.setItem(`${KEY_PREFIX}:${bizType}:${symbolCode}`, tick)
  } catch {
    // ignore
  }
}

/** 优先使用已记忆的分组，不存在则回退到第一个选项 */
export function resolveBookTick(saved: string, options: PriceGroupOption[]): string {
  return options.some((item) => item.value === saved) ? saved : (options[0]?.value || '')
}

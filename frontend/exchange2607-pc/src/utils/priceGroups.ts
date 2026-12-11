export interface PriceGroupOption {
  /** 传给后端的 tickSize */
  value: string
  /** 下拉展示文案 */
  label: string
  /** 聚合后价格展示的小数位 */
  decimals: number
}

/** 解析交易对配置的盘口价格分组（逗号分隔、升序） */
export function parsePriceGroups(raw?: string, priceScale = 2): PriceGroupOption[] {
  const parts = (raw || '')
    .split(/[,，\s]+/)
    .map((item) => item.trim())
    .filter(Boolean)
  if (!parts.length) {
    const base = (10 ** -Math.max(priceScale, 0)).toFixed(Math.max(priceScale, 0))
    return [{ value: base, label: base, decimals: priceScale }]
  }
  return parts.map((value) => ({
    value,
    label: value,
    decimals: (value.split('.')[1] || '').length,
  }))
}

/**
 * 统一的数字/金额/时间展示格式化，避免各页面直接输出后端原始值。
 * 金额类默认千分位 + 指定位数；缺失值统一显示为「--」。
 */

const EMPTY = '--';

export function toNumber(value: unknown): number | null {
  if (value === null || value === undefined || value === '') return null;
  const n = Number(value);
  return Number.isFinite(n) ? n : null;
}

/**
 * 通用数字：千分位。
 * - 传 scale：固定小数位
 * - 不传 scale：最多 8 位并去掉末尾 0
 */
export function formatNum(value: unknown, scale?: number): string {
  const n = toNumber(value);
  if (n === null) return EMPTY;
  return n.toLocaleString('en-US', {
    minimumFractionDigits: scale ?? 0,
    maximumFractionDigits: scale ?? 8,
  });
}

/** 金额：固定小数位，默认 2 */
export function formatAmount(value: unknown, scale = 2): string {
  return formatNum(value, scale);
}

/** 价格：固定小数位，默认 2 */
export function formatPrice(value: unknown, scale = 2): string {
  return formatNum(value, scale);
}

/** 百分比：数值本身已是百分数（如 5.23 表示 5.23%），带正负号 */
export function formatPercent(value: unknown, scale = 2): string {
  const n = toNumber(value);
  if (n === null) return EMPTY;
  return `${n > 0 ? '+' : ''}${n.toFixed(scale)}%`;
}

/** 带符号数值，用于盈亏、资产变动 */
export function formatSigned(value: unknown, scale?: number): string {
  const n = toNumber(value);
  if (n === null) return EMPTY;
  const text = formatNum(Math.abs(n), scale);
  if (n === 0) return text;
  return `${n > 0 ? '+' : '-'}${text}`;
}

import type { PaymentAccount } from '@/api/types'

export interface PaymentAccountListRow {
  key: string
  label: string
  value?: string
  image?: string
}

/** 列表逐行内容：姓名 + 后端合成的 keyField 主要字段（image 以小图展示，点击放大） */
export function paymentAccountListRows(
  account: PaymentAccount | undefined | null,
  realNameLabel: string,
): PaymentAccountListRow[] {
  if (!account) return []
  const rows: PaymentAccountListRow[] = []
  if (account.realName) rows.push({ key: 'realName', label: realNameLabel, value: account.realName })
  for (const field of account.fieldLines || []) {
    if (!field.keyField || !field.value) continue
    rows.push(field.type === 'image'
      ? { key: field.label, label: field.label, image: field.value }
      : { key: field.label, label: field.label, value: field.value })
  }
  return rows
}

/** 详情弹窗/页面逐行：姓名 + 全量非 image 字段 */
export function paymentAccountDetailLines(
  account: PaymentAccount | undefined | null,
  realNameLabel: string,
) {
  if (!account) return [] as Array<{ label: string; value: string }>
  const lines: Array<{ label: string; value: string }> = []
  if (account.realName) lines.push({ label: realNameLabel, value: account.realName })
  for (const field of account.fieldLines || []) {
    if (field.type === 'image' || !field.value) continue
    lines.push({ label: field.label, value: field.value })
  }
  return lines
}

/** 理财持仓状态 → TDesign 标签主题（1=持仓中，2=已赎回） */
export function positionStatusTheme(status?: string) {
  if (status === '3') {
    return 'success';
  }
  if (status === '1' || status === '2') {
    return 'warning';
  }
  return 'default';
}

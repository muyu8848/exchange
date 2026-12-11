export function c2cOrderStatusTheme(status?: string) {
  if (status === '3' || status === '4') {
    return 'success';
  }
  if (status === '1' || status === '2') {
    return 'default';
  }
  return 'warning';
}
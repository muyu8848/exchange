export function isValidLoginPwd(value: string) {
  return /^[A-Z0-9]{5,15}$/i.test(value);
}

export function isValidFundPwd(value: string) {
  return /^\d{6}$/.test(value);
}

export function isValidRealName(value: string) {
  const v = value.trim();
  return v.length >= 2 && v.length <= 20 && /^[\u4E00-\u9FA5·]+$/.test(v);
}

export async function copyText(value: string) {
  try {
    await navigator.clipboard.writeText(value);
  } catch {
    const el = document.createElement('textarea');
    el.value = value;
    document.body.appendChild(el);
    el.select();
    document.execCommand('copy');
    document.body.removeChild(el);
  }
}

export function googleAuthOtpUrl(account: string, secret: string) {
  return `otpauth://totp/Exchange%3A${encodeURIComponent(account)}?secret=${encodeURIComponent(secret)}&issuer=Exchange`;
}

export function qrCodeImageUrl(content: string, size = 200) {
  return `https://api.qrserver.com/v1/create-qr-code/?size=${size}x${size}&data=${encodeURIComponent(content)}`;
}

export function lastNDays(days: number) {
  const fmt = (d: Date) => `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
  const formatToDay = (d: Date, part: 'start' | 'end') => {
    const date = fmt(d);
    return part === 'start' ? `${date} 00:00:00` : `${date} 23:59:59`;
  };
  const end = new Date();
  // days <= 0 视为「今天」，避免 start 落到明天导致时间区间反向
  const start = new Date();
  if (days > 0) {
    start.setDate(start.getDate() - days + 1);
  }
  return { start: formatToDay(start, 'start'), end: formatToDay(end, 'end') };
}

export function stripSeconds(value?: string) {
  return value ? value.slice(0, 16) : '—';
}

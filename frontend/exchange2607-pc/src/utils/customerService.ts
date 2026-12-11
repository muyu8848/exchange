import { apiData } from '@/api/http';
import { settingApi } from '@/api/modules';
import router from '@/router';

/** 仅允许完整 http(s) 地址，避免 iframe 加载站内相对路径 */
export function openCustomerService(url: string) {
  if (!/^https?:\/\//i.test(url)) return false;
  router.push({ name: 'customerService', query: { url } });
  return true;
}

let fetching = false;

/** 按需拉取客服链接并打开（不缓存，与 uniapp 一致） */
export async function openCustomerServiceAsync(): Promise<boolean> {
  if (fetching) return false;
  fetching = true;
  try {
    const url = await apiData(settingApi.getCustomerServiceUrl());
    return !!url && openCustomerService(url);
  } catch {
    return false;
  } finally {
    fetching = false;
  }
}

/** 按需拉取客服链接并在新标签页打开 */
export async function openCustomerServiceInNewTabAsync(): Promise<boolean> {
  if (fetching) return false;
  fetching = true;
  try {
    const url = await apiData(settingApi.getCustomerServiceUrl());
    if (!/^https?:\/\//i.test(url || '')) return false;
    window.open(url, '_blank', 'noopener,noreferrer');
    return true;
  } catch {
    return false;
  } finally {
    fetching = false;
  }
}

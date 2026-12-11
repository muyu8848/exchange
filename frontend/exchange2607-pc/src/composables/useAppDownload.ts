import { ref } from 'vue';

import { apiData } from '@/api/http';
import { settingApi } from '@/api/modules';

/** APP 下载地址：模块级单例，首次拉取后全站复用 */
const appDownloadUrl = ref('');
let loaded = false;
let loading: Promise<void> | null = null;

async function fetchAppDownloadUrl() {
  try {
    const info = await apiData(settingApi.getLatestAppInfo());
    appDownloadUrl.value = String(info?.appDownloadUrl ?? '').trim();
  } catch {
    appDownloadUrl.value = '';
  }
}

/**
 * 读取后台 SystemSetting.appDownloadUrl（客户端接口 /setting/getLatestAppInfo 已放行游客）
 * 未配置或请求失败时返回空串，调用方据此隐藏入口。
 */
export function useAppDownload() {
  function ensureAppDownloadUrl() {
    if (loaded) return Promise.resolve();
    if (loading) return loading;
    loading = fetchAppDownloadUrl().finally(() => {
      loaded = true;
      loading = null;
    });
    return loading;
  }

  return { appDownloadUrl, ensureAppDownloadUrl };
}

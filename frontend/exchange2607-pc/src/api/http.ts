import { request } from '@/utils/request';
import type { ApiResult } from './types';

/**
 * 用 admin 的 axios request 实现 uniapp 的 http 薄封装签名，
 * 使 modules.ts 可以原样复用。isTransformResponse:false 保留完整响应体给 apiData()。
 */
export function apiGet<T>(url: string, params?: Record<string, unknown>) {
  return request.get({ url, params }, { isTransformResponse: false }) as Promise<ApiResult<T>>;
}

export function apiPost<T>(url: string, data?: Record<string, unknown>) {
  return request.post({ url, data: data || {} }, { isTransformResponse: false }) as Promise<ApiResult<T>>;
}

export function apiPostJson<T>(url: string, data?: Record<string, unknown>) {
  return request.post(
    { url, data: data || {}, headers: { 'Content-Type': 'application/json;charset=UTF-8' } },
    { isTransformResponse: false },
  ) as Promise<ApiResult<T>>;
}

export async function apiData<T>(promise: Promise<ApiResult<T>>) {
  const res = await promise;
  return res.data as T;
}

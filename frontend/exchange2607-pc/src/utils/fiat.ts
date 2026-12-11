import type { C2cFiatOption } from '@/api/types'
import { commonApi } from '@/api/modules'
import { apiData } from '@/api/http'

let cachedFiats: C2cFiatOption[] | null = null

/** 法币选项（含停用态）内存缓存：头部切换器与各业务页共用，避免重复请求 */
export async function loadAllFiats(force = false) {
  if (!cachedFiats || force) {
    try {
      cachedFiats = await apiData(commonApi.findAllC2cFiat()) || []
    }
    catch {
      cachedFiats = []
    }
  }
  return cachedFiats
}

export function getAllFiats() {
  return cachedFiats || []
}

/** 可选中：启用 且 兑 USDT 汇率有效 */
export function isFiatAvailable(item: C2cFiatOption) {
  const enabled = !item.status || item.status === '1'
  return enabled && Number.isFinite(Number(item.fiatRate)) && Number(item.fiatRate) > 0
}

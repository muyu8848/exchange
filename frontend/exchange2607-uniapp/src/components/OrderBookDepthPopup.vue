<template>
  <wd-popup
    v-model="visible"
    position="bottom"
    closable
    root-portal
    :safe-area-inset-bottom="true"
    :z-index="101"
    modal-style="background: rgba(0, 0, 0, 0.6)"
    :custom-class="`obd-popup theme-${theme}`"
  >
    <view class="obd">
      <view class="obd__header">
        <text class="obd__title">{{ t('spot.depthTitle') }}</text>
      </view>

      <!-- 交易对 + 实时价 -->
      <view class="obd__head">
        <view class="obd__head-left">
          <text class="obd__pair">{{ symbolLabel }}</text>
          <text class="obd__last" :class="chgClass">{{ formatNum(price, priceScale) }}</text>
          <text class="obd__chg" :class="chgClass">{{ chgText }}</text>
        </view>
        <text class="obd__count">{{ t('spot.depthLevels', { n: DEPTH }) }}</text>
      </view>

      <!-- Buy / Sell 占比 -->
      <view class="obd__ratio">
        <view class="obd__ratio-head">
          <text class="obd__ratio-text obd__ratio-text--buy">Buy {{ buyPct }}%</text>
          <text class="obd__ratio-text obd__ratio-text--sell">Sell {{ 100 - buyPct }}%</text>
        </view>
        <view class="obd__ratio-bar">
          <view class="obd__ratio-fill obd__ratio-fill--buy" :style="{ width: `${buyPct}%` }" />
          <view class="obd__ratio-fill obd__ratio-fill--sell" :style="{ width: `${100 - buyPct}%` }" />
        </view>
      </view>

      <!-- 左买盘 / 右卖盘，共用一个滚动条 -->
      <view class="obd__table">
        <view class="obd__titles">
          <text class="obd__titles-bid">Buy</text>
          <text class="obd__titles-ask">Sell</text>
        </view>
        <view class="obd__cols">
          <view class="obd__cols-half">
            <text>{{ t('spot.price') }}</text>
            <text>{{ t('common.amount') }}</text>
          </view>
          <view class="obd__cols-half">
            <text>{{ t('spot.price') }}</text>
            <text>{{ t('common.amount') }}</text>
          </view>
        </view>
        <scroll-view scroll-y class="obd__scroll">
          <view v-for="(bidRow, i) in displayBids" :key="`r-${i}`" class="obd__row">
            <view class="obd__side obd__side--bid" @click="onSelect(bidRow.price)">
              <view class="obd__bar obd__bar--bid" :style="{ width: `${depthPct(bidRow.size)}%` }" />
              <text class="obd__price obd__price--bid">{{ formatNum(bidRow.price, tickDecimals) }}</text>
              <text class="obd__size">{{ formatSize(bidRow.size) }}</text>
            </view>
            <view class="obd__side obd__side--ask" @click="onSelect(displayAsks[i]?.price)">
              <view class="obd__bar obd__bar--ask" :style="{ width: `${depthPct(displayAsks[i]?.size)}%` }" />
              <text class="obd__price obd__price--ask">{{ formatNum(displayAsks[i]?.price, tickDecimals) }}</text>
              <text class="obd__size">{{ formatSize(displayAsks[i]?.size) }}</text>
            </view>
          </view>
        </scroll-view>
        <view v-if="loading && !displayBids.length" class="obd__loading">
          <wd-loading size="28rpx" />
        </view>
      </view>
    </view>
  </wd-popup>
</template>

<script setup lang="ts">
import { useAppTheme } from '@/composables/useAppTheme'

const { theme } = useAppTheme()
import { klineApi } from '@/api/modules'
import { apiData } from '@/api/http'
import { useI18n } from 'vue-i18n'

const DEPTH = 20
const POLL_INTERVAL = 2000

const props = withDefaults(defineProps<{
  visible: boolean
  symbolCode: string
  symbolLabel?: string
  price?: string | number
  chg?: string | number
  priceScale?: number
  amountScale?: number
  bizType?: string
  /** 盘口价格分组（tick size），为空时按原始价位展示 */
  tick?: string
}>(), {
  symbolLabel: '',
  price: undefined,
  chg: undefined,
  priceScale: 2,
  amountScale: 4,
  bizType: 'spot',
  tick: '',
})

const emit = defineEmits<{
  (e: 'update:visible', value: boolean): void
  (e: 'select', price: string): void
}>()

const { t } = useI18n()

interface OrderBookLevel { price: string; size: string }

const asks = ref<OrderBookLevel[]>([])
const bids = ref<OrderBookLevel[]>([])
const loading = ref(false)
let timer: ReturnType<typeof setInterval> | null = null

const visible = computed({
  get: () => props.visible,
  set: (v) => emit('update:visible', v),
})

/** 左侧买盘：价格降序（最优价在上） */
const displayBids = computed(() => bids.value.slice(0, DEPTH))
/** 右侧卖盘：价格升序（最优价在上） */
const displayAsks = computed(() => asks.value.slice(0, DEPTH))

/** 档位价格展示小数位：按当前价格分组计算 */
const tickDecimals = computed(() => {
  if (!props.tick)
    return props.priceScale
  const dot = props.tick.indexOf('.')
  return dot < 0 ? 0 : props.tick.length - dot - 1
})

const maxSize = computed(() => Math.max(
  1,
  ...displayBids.value.map((r) => Number(r.size) || 0),
  ...displayAsks.value.map((r) => Number(r.size) || 0),
))

const buyPct = computed(() => {
  const buy = displayBids.value.reduce((sum, r) => sum + (Number(r.size) || 0), 0)
  const sell = displayAsks.value.reduce((sum, r) => sum + (Number(r.size) || 0), 0)
  return buy + sell > 0 ? Math.round((buy / (buy + sell)) * 100) : 50
})

const chgClass = computed(() => {
  const val = Number.parseFloat(String(props.chg ?? 0)) || 0
  return val > 0 ? 'is-up' : val < 0 ? 'is-down' : ''
})

const chgText = computed(() => {
  const val = Number.parseFloat(String(props.chg ?? 0)) || 0
  return `${val > 0 ? '+' : ''}${val.toFixed(2)}%`
})

function formatNum(val?: string | number, scale = 2) {
  if (val === undefined || val === null || val === '') return '—'
  const num = typeof val === 'string' ? parseFloat(val) : val
  if (isNaN(num)) return '—'
  const parts = num.toFixed(scale).split('.')
  parts[0] = parts[0].replace(/\B(?=(\d{3})+(?!\d))/g, ',')
  return parts.join('.')
}

function formatSize(val?: string) {
  const num = parseFloat(val ?? '')
  if (isNaN(num)) return '—'
  if (num >= 1e6) return `${(num / 1e6).toFixed(2)}M`
  if (num >= 1e3) return `${(num / 1e3).toFixed(2)}K`
  return num.toFixed(props.amountScale)
}

function depthPct(size?: string) {
  const value = Number(size) || 0
  return Math.min(100, (value / maxSize.value) * 100)
}

async function loadBook() {
  if (!props.symbolCode) return
  loading.value = !asks.value.length && !bids.value.length
  try {
    const raw = await apiData(klineApi.findOrderBook(props.symbolCode, props.bizType, DEPTH, props.tick || undefined))
    const data = typeof raw === 'string' ? JSON.parse(raw) : raw
    asks.value = (data?.asks || []).map((a: string[]) => ({ price: a[0], size: a[1] }))
    bids.value = (data?.bids || []).map((b: string[]) => ({ price: b[0], size: b[1] }))
  } catch {
    // 静默，保留上一次数据
  } finally {
    loading.value = false
  }
}

function stopPolling() {
  if (timer) {
    clearInterval(timer)
    timer = null
  }
}

function startPolling() {
  stopPolling()
  loadBook()
  timer = setInterval(loadBook, POLL_INTERVAL)
}

function onSelect(price?: string) {
  if (!price) return
  emit('select', price)
  visible.value = false
}

watch(() => props.visible, (val) => {
  if (val) {
    startPolling()
  } else {
    stopPolling()
    asks.value = []
    bids.value = []
  }
})

/** 切换价格分组时立即刷新弹窗数据 */
watch(() => props.tick, () => {
  if (props.visible)
    loadBook()
})

onBeforeUnmount(stopPolling)
</script>

<style lang="scss" scoped>
@use '@/styles/theme.scss' as *;

:global(.obd-popup) {
  background: $surface-2 !important;
}

.obd {
  padding: 32rpx 28rpx calc(24rpx + env(safe-area-inset-bottom));

  &__header {
    display: flex;
    justify-content: center;
    margin-bottom: 20rpx;
  }

  &__title {
    font-size: 32rpx;
    font-weight: 600;
    color: $text-highlight;
  }

  &__head {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding-bottom: 16rpx;
  }

  &__head-left {
    display: flex;
    align-items: baseline;
    gap: 12rpx;
    min-width: 0;
  }

  &__pair {
    font-size: 26rpx;
    font-weight: 600;
    color: $text-highlight;
  }

  &__last {
    font-size: 34rpx;
    font-weight: 700;
    @include amount-text;

    &.is-up { color: $success; }
    &.is-down { color: #d08080; }
  }

  &__chg {
    font-size: 24rpx;
    @include amount-text;

    &.is-up { color: $success; }
    &.is-down { color: #d08080; }
  }

  &__count {
    flex-shrink: 0;
    font-size: 22rpx;
    color: $text-muted;
  }

  &__ratio {
    padding-bottom: 16rpx;
  }

  &__ratio-head {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 6rpx;
  }

  &__ratio-text {
    font-size: 22rpx;
    font-weight: 500;

    &--buy { color: $success; }
    &--sell { color: #d08080; }
  }

  &__ratio-bar {
    display: flex;
    height: 6rpx;
    border-radius: 3rpx;
    overflow: hidden;
    background: $surface-3;
  }

  &__ratio-fill {
    height: 100%;
    transition: width 0.3s ease;

    &--buy { background: $success; }
    &--sell { background: #d08080; }
  }

  &__table {
    position: relative;
    border: 1rpx solid $border-subtle;
    border-radius: 12rpx;
    overflow: hidden;
  }

  &__titles {
    display: flex;
    align-items: center;

    text {
      flex: 1;
      padding: 10rpx 16rpx;
      font-size: 24rpx;
      font-weight: 600;
    }
  }

  &__titles-bid {
    color: $success;
    background: $success-soft;
  }

  &__titles-ask {
    color: #d08080;
    background: rgba(208, 128, 128, 0.1);
    text-align: right;
  }

  &__cols {
    display: flex;
    align-items: center;
    border-top: 1rpx solid $border-subtle;
    border-bottom: 1rpx solid $border-subtle;
  }

  &__cols-half {
    flex: 1;
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 8rpx 16rpx;
    font-size: 20rpx;
    color: $text-muted;

    text:last-child {
      text-align: right;
    }
  }

  &__scroll {
    height: 46vh;
  }

  &__row {
    display: flex;
    align-items: stretch;
    border-bottom: 1rpx solid rgba(255, 255, 255, 0.03);

    &:last-child {
      border-bottom: 0;
    }
  }

  &__side {
    position: relative;
    flex: 1;
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 8rpx;
    padding: 10rpx 16rpx;
    overflow: hidden;
    min-width: 0;

    &--ask {
      margin-left: 8rpx;
    }
  }

  &__bar {
    position: absolute;
    top: 2rpx;
    bottom: 2rpx;
    right: 0;
    border-radius: 4rpx;
    opacity: 0.16;
    pointer-events: none;

    &--bid { background: $success; }
    &--ask { background: #d08080; }
  }

  &__price {
    position: relative;
    z-index: 1;
    flex: 1;
    min-width: 0;
    font-size: 24rpx;
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
    @include amount-text;

    &--bid { color: $success; }
    &--ask { color: #d08080; }
  }

  &__size {
    position: relative;
    z-index: 1;
    flex: 1;
    min-width: 0;
    text-align: right;
    font-size: 22rpx;
    color: $text-muted;
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
    @include amount-text;
  }

  &__loading {
    position: absolute;
    left: 0;
    right: 0;
    top: 120rpx;
    display: flex;
    justify-content: center;
  }
}
</style>

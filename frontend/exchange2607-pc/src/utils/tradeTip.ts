import { DialogPlugin } from 'tdesign-vue-next';

import { apiData } from '@/api/http';
import { memberNotificationApi } from '@/api/modules';
import type { MemberNotification } from '@/api/types';
import i18n from '@/locale';
import router from '@/router';
import { useUserStore } from '@/store';

let tradeTipTimer: ReturnType<typeof setInterval> | null = null;

// 弹窗提醒（popupFlag）目前仅由 C2C 交易提醒产生，其余市场没有成交通知
const ORDER_DETAIL_ROUTES = new Set(['c2cOrderDetail']);

function isOnOrderDetailPage() {
  return ORDER_DETAIL_ROUTES.has(String(router.currentRoute.value.name || ''));
}

function playTipSound() {
  try {
    const AudioContextClass = window.AudioContext || (window as any).webkitAudioContext;
    if (!AudioContextClass) return;
    const ctx = new AudioContextClass();
    const oscillator = ctx.createOscillator();
    const gain = ctx.createGain();
    oscillator.type = 'sine';
    oscillator.frequency.value = 880;
    gain.gain.setValueAtTime(0.0001, ctx.currentTime);
    gain.gain.exponentialRampToValueAtTime(0.12, ctx.currentTime + 0.02);
    gain.gain.exponentialRampToValueAtTime(0.0001, ctx.currentTime + 0.28);
    oscillator.connect(gain);
    gain.connect(ctx.destination);
    oscillator.start();
    oscillator.stop(ctx.currentTime + 0.3);
    oscillator.onended = () => { void ctx.close(); };
  } catch {
    // 浏览器禁止自动播放时静默忽略
  }
}

function targetRoute(popup: MemberNotification) {
  // 仅 C2C 存在弹窗提醒（提醒买家付款 / 提醒卖家确认收款），统一跳 C2C 订单详情
  return { name: 'c2cOrderDetail', query: { orderId: popup.bizId } };
}

function showTradeTipModal(popup: MemberNotification) {
  let handled = false;
  const markRead = async () => {
    if (handled || !popup.id) return;
    handled = true;
    try {
      await apiData(memberNotificationApi.markRead(popup.id));
    } catch {
      // 由 http 拦截器统一处理
    }
  };

  playTipSound();

  const dialog = DialogPlugin.confirm({
    header: i18n.global.t('tradeTip.title'),
    body: popup.content || popup.title || '',
    confirmBtn: i18n.global.t('tradeTip.goNow'),
    cancelBtn: i18n.global.t('tradeTip.cancel'),
    onConfirm: () => {
      if (popup.bizId) router.push(targetRoute(popup) as any);
      void markRead();
      dialog.destroy();
    },
    onCancel: () => {
      void markRead();
      dialog.destroy();
    },
    onClose: () => {
      void markRead();
      dialog.destroy();
    },
  });
}

async function pollTradeTip() {
  if (isOnOrderDetailPage()) return;
  try {
    const popup = await apiData(memberNotificationApi.findPendingPopup());
    if (popup) showTradeTipModal(popup);
  } catch {
    // 轮询失败静默，不影响页面
  }
}

export function stopTradeTipPolling() {
  if (tradeTipTimer) {
    clearInterval(tradeTipTimer);
    tradeTipTimer = null;
  }
}

export function startTradeTipPolling() {
  stopTradeTipPolling();
  void pollTradeTip();
  tradeTipTimer = setInterval(() => { void pollTradeTip(); }, 7000);
}

export function syncTradeTipPolling() {
  const userStore = useUserStore();
  if (userStore.isLoggedIn) startTradeTipPolling();
  else stopTradeTipPolling();
}

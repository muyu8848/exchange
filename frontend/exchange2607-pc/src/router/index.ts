import { createRouter, createWebHistory } from 'vue-router';
import type { RouteRecordRaw } from 'vue-router';

import AuthLayout from '@/layouts/AuthLayout.vue';
import MainLayout from '@/layouts/MainLayout.vue';
import AccountLayout from '@/layouts/AccountLayout.vue';

export const routes: RouteRecordRaw[] = [
  {
    path: '/',
    component: AuthLayout,
    // 根路径会先命中该记录，若不重定向会渲染 AuthLayout 的空 router-view（白屏）；其子路由不受影响
    redirect: '/home',
    children: [
      {
        path: 'login',
        name: 'login',
        component: () => import('@/pages/login/index.vue'),
        meta: { public: true, title: '登录' },
      },
      {
        path: 'register',
        name: 'register',
        component: () => import('@/pages/auth/register.vue'),
        meta: { public: true, title: '注册' },
      },
      {
        path: 'forgetPwd',
        name: 'forgetPwd',
        component: () => import('@/pages/auth/forgetPwd.vue'),
        meta: { public: true, title: '找回密码' },
      },
    ],
  },
  {
    path: '/',
    component: MainLayout,
    children: [
      { path: '', redirect: '/home' },
      {
        path: 'markets',
        name: 'markets',
        component: () => import('@/pages/markets/index.vue'),
        meta: { public: true, title: '行情' },
      },
      {
        path: 'home',
        name: 'home',
        component: () => import('@/pages/home/index.vue'),
        meta: { public: true, title: '首页' },
      },
      {
        path: 'secondContractTrade',
        name: 'secondContractTrade',
        component: () => import('@/pages/contract/index.vue'),
        meta: { public: true, title: '秒合约交易' },
      },
      {
        path: 'secondContractOrderRecord',
        name: 'secondContractOrderRecord',
        component: () => import('@/pages/contract/orderRecord.vue'),
        meta: { title: '秒合约订单' },
      },
      {
        path: 'secondContractOrderDetail',
        name: 'secondContractOrderDetail',
        component: () => import('@/pages/contract/orderDetail.vue'),
        meta: { title: '秒合约订单详情' },
      },
      {
        path: 'perpTrade',
        name: 'perpTrade',
        component: () => import('@/pages/perp/index.vue'),
        meta: { public: true, title: '永续合约交易' },
      },
      {
        path: 'perpOrderRecord',
        name: 'perpOrderRecord',
        component: () => import('@/pages/perp/orderRecord.vue'),
        meta: { title: '永续订单' },
      },
      {
        path: 'perpChart',
        name: 'perpChart',
        component: () => import('@/pages/market/perpChart.vue'),
        meta: { public: true, title: '永续行情' },
      },
      {
        path: 'spotTrade',
        name: 'spotTrade',
        component: () => import('@/pages/spot/index.vue'),
        meta: { public: true, title: '现货交易' },
      },
      {
        path: 'spotOrderRecord',
        name: 'spotOrderRecord',
        component: () => import('@/pages/spot/orderRecord.vue'),
        meta: { title: '现货订单记录' },
      },
      {
        path: 'c2cHall',
        name: 'c2cHall',
        component: () => import('@/pages/c2c/hall.vue'),
        meta: { title: 'C2C交易大厅' },
      },
      {
        path: 'c2cOrderCreate',
        name: 'c2cOrderCreate',
        component: () => import('@/pages/c2c/orderCreate.vue'),
        meta: { title: 'C2C下单' },
      },
      {
        path: 'c2cOrderDetail',
        name: 'c2cOrderDetail',
        component: () => import('@/pages/c2c/orderDetail.vue'),
        meta: { title: 'C2C订单详情' },
      },
      {
        path: 'c2cOrders',
        name: 'c2cOrders',
        component: () => import('@/pages/c2c/myOrders.vue'),
        meta: { title: 'C2C我的订单' },
      },
      {
        path: 'c2cCancelOrder',
        name: 'c2cCancelOrder',
        // 取消订单已改为订单详情页弹窗，旧链接/刷新统一兼容到详情页并自动打开弹窗
        redirect: (to) => ({
          name: 'c2cOrderDetail',
          query: { orderId: String(to.query.orderId || ''), cancel: '1' },
        }),
        meta: { title: '取消订单' },
      },
      {
        path: 'c2cInitiateAppeal',
        name: 'c2cInitiateAppeal',
        // 发起申诉已改为订单详情页弹窗，旧链接/刷新统一兼容到详情页并自动打开弹窗
        redirect: (to) => ({
          name: 'c2cOrderDetail',
          query: { orderId: String(to.query.orderId || ''), appeal: '1' },
        }),
        meta: { title: '发起申诉' },
      },
      {
        path: 'c2cTradeChat',
        name: 'c2cTradeChat',
        redirect: (to) => ({
          name: 'c2cOrderDetail',
          query: { orderId: String(to.query.orderId || ''), chat: '1' },
        }),
        meta: { title: '交易聊天' },
      },
      {
        path: 'c2cMine',
        name: 'c2cMine',
        component: () => import('@/pages/c2c/mine.vue'),
        meta: { title: 'C2C我的' },
      },
      {
        path: 'c2cMerchantProfile',
        name: 'c2cMerchantProfile',
        component: () => import('@/pages/c2c/merchantProfile.vue'),
        meta: { title: '商家主页' },
      },
      {
        path: 'c2cMyPreOrders',
        name: 'c2cMyPreOrders',
        component: () => import('@/pages/c2c/myPreOrders.vue'),
        meta: { title: '我的广告' },
      },
      {
        path: 'c2cPreOrderDetail',
        name: 'c2cPreOrderDetail',
        component: () => import('@/pages/c2c/preOrderDetail.vue'),
        meta: { title: '广告详情' },
      },
      {
        path: 'c2cPreOrderPublish',
        name: 'c2cPreOrderPublish',
        component: () => import('@/pages/c2c/preOrderPublish.vue'),
        meta: { title: '发布广告' },
      },
      {
        path: 'paymentAccountList',
        name: 'paymentAccountList',
        component: () => import('@/pages/c2c/paymentAccountList.vue'),
        meta: { title: '支付方式' },
      },
      {
        path: 'deposit',
        name: 'deposit',
        component: () => import('@/pages/wallet/deposit.vue'),
        meta: { title: '充值' },
      },
      {
        path: 'depositConfirm',
        name: 'depositConfirm',
        component: () => import('@/pages/wallet/depositConfirm.vue'),
        meta: { title: '充值确认' },
      },
      {
        path: 'depositDetail',
        name: 'depositDetail',
        component: () => import('@/pages/wallet/depositDetail.vue'),
        meta: { title: '充值详情' },
      },
      {
        path: 'depositRecord',
        name: 'depositRecord',
        component: () => import('@/pages/wallet/depositRecord.vue'),
        meta: { title: '充值记录' },
      },
      {
        path: 'withdraw',
        name: 'withdraw',
        component: () => import('@/pages/wallet/withdraw.vue'),
        meta: { title: '提币' },
      },
      {
        path: 'withdrawConfirm',
        name: 'withdrawConfirm',
        component: () => import('@/pages/wallet/withdrawConfirm.vue'),
        meta: { title: '提币确认' },
      },
      {
        path: 'withdrawDetail',
        name: 'withdrawDetail',
        component: () => import('@/pages/wallet/withdrawDetail.vue'),
        meta: { title: '提币详情' },
      },
      {
        path: 'withdrawRecord',
        name: 'withdrawRecord',
        component: () => import('@/pages/wallet/withdrawRecord.vue'),
        meta: { title: '提币记录' },
      },
      {
        path: 'assetTransfer',
        name: 'assetTransfer',
        component: () => import('@/pages/wallet/assetTransfer.vue'),
        meta: { title: '资产划转' },
      },
      {
        path: 'assetTransferRecord',
        name: 'assetTransferRecord',
        component: () => import('@/pages/wallet/assetTransferRecord.vue'),
        meta: { title: '划转记录' },
      },
      {
        path: 'assetDetail',
        name: 'assetDetail',
        component: () => import('@/pages/wallet/assetDetail.vue'),
        meta: { title: '币种资产详情' },
      },
      {
        path: 'assetChangeLog',
        name: 'assetChangeLog',
        component: () => import('@/pages/wallet/assetChangeLog.vue'),
        meta: { title: '资产变动记录' },
      },
      {
        path: 'assetChangeLogDetail',
        name: 'assetChangeLogDetail',
        // 详情改为列表页内弹窗：旧链接（含 id）重定向到列表并自动打开弹窗
        redirect: (to) => ({ name: 'assetChangeLog', query: to.query }),
      },
      {
        path: 'investment',
        name: 'investment',
        component: () => import('@/pages/investment/index.vue'),
        meta: { title: '赚币' },
      },
      {
        path: 'investmentOverview',
        name: 'investmentOverview',
        component: () => import('@/pages/investment/overview.vue'),
        meta: { title: '赚币概览' },
      },
      {
        path: 'investmentProductDetail',
        name: 'investmentProductDetail',
        component: () => import('@/pages/investment/productDetail.vue'),
        meta: { title: '产品详情' },
      },
      {
        path: 'investmentFlexibleDetail',
        name: 'investmentFlexibleDetail',
        component: () => import('@/pages/investment/flexibleDetail.vue'),
        meta: { title: '活期详情' },
      },
      {
        path: 'investmentFixedDetail',
        name: 'investmentFixedDetail',
        component: () => import('@/pages/investment/fixedDetail.vue'),
        meta: { title: '定期详情' },
      },
      {
        path: 'investmentSubscribeSuccess',
        name: 'investmentSubscribeSuccess',
        // 申购成功已改为详情页结果弹窗，旧链接与刷新统一回落到赚币概览
        redirect: { name: 'investmentOverview' },
      },
      {
        path: 'investmentOrderRecord',
        name: 'investmentOrderRecord',
        component: () => import('@/pages/investment/orderRecord.vue'),
        meta: { title: '赚币订单' },
      },
      {
        path: 'investmentInterestDetail',
        name: 'investmentInterestDetail',
        // 收益明细已改为活期详情页内的弹窗，旧链接回落到活期详情
        redirect: (to) => ({ name: 'investmentFlexibleDetail', query: to.query }),
        meta: { title: '收益明细' },
      },
      {
        path: 'investmentInterestDailyDetail',
        name: 'investmentInterestDailyDetail',
        // 单日明细已并入收益明细弹窗的二级视图
        redirect: (to) => ({ name: 'investmentFlexibleDetail', query: to.query }),
        meta: { title: '每日收益明细' },
      },
      {
        path: 'convert',
        name: 'convert',
        component: () => import('@/pages/convert/index.vue'),
        meta: { title: '闪兑' },
      },
      {
        path: 'convertRecord',
        name: 'convertRecord',
        component: () => import('@/pages/convert/record.vue'),
        meta: { title: '兑换记录' },
      },
      {
        path: 'noticeList',
        name: 'noticeList',
        component: () => import('@/pages/content/noticeList.vue'),
        meta: { title: '公告', public: true },
      },
      {
        path: 'noticeDetail',
        name: 'noticeDetail',
        component: () => import('@/pages/content/noticeDetail.vue'),
        meta: { title: '公告详情', public: true },
      },
      {
        path: 'usingHelpList',
        name: 'usingHelpList',
        component: () => import('@/pages/content/usingHelpList.vue'),
        meta: { title: '使用帮助', public: true },
      },
      {
        path: 'usingHelpDetail',
        name: 'usingHelpDetail',
        component: () => import('@/pages/content/usingHelpDetail.vue'),
        meta: { title: '帮助详情', public: true },
      },
      {
        path: 'messageList',
        name: 'messageList',
        component: () => import('@/pages/member/messageList.vue'),
        meta: { title: '消息' },
      },
      {
        path: 'customerService',
        name: 'customerService',
        component: () => import('@/pages/common/customerService.vue'),
        meta: { public: true, title: '联系客服' },
      },
      {
        path: 'customWebView',
        name: 'customWebView',
        component: () => import('@/pages/common/webView.vue'),
        meta: { public: true, title: '详情' },
      },
      {
        path: 'assets',
        name: 'assets',
        component: () => import('@/pages/assets/index.vue'),
        meta: { title: '资产' },
      },
      {
        path: 'account',
        component: AccountLayout,
        children: [
          { path: '', redirect: '/account/overview' },
          {
            path: 'overview',
            name: 'accountOverview',
            component: () => import('@/pages/member/my.vue'),
            meta: { title: '账户总览', nav: 'overview' },
          },
          {
            path: 'profile',
            name: 'accountProfile',
            component: () => import('@/pages/member/profile.vue'),
            meta: { title: '个人资料', nav: 'profile' },
          },
          {
            path: 'verify',
            name: 'accountVerify',
            component: () => import('@/pages/member/realName.vue'),
            meta: { title: '实名认证', nav: 'verify' },
          },
          {
            path: 'security',
            name: 'accountSecurity',
            component: () => import('@/pages/member/securitySettings.vue'),
            meta: { title: '安全中心', nav: 'security' },
          },
          {
            path: 'security/password',
            name: 'accountSecurityPassword',
            component: () => import('@/pages/member/updateLoginPwd.vue'),
            meta: { title: '修改登录密码', nav: 'security' },
          },
          {
            path: 'security/fund-password',
            name: 'accountSecurityFundPassword',
            component: () => import('@/pages/member/updateFundPwd.vue'),
            meta: { title: '资金密码', nav: 'security' },
          },
          {
            path: 'security/google',
            name: 'accountSecurityGoogle',
            component: () => import('@/pages/member/googleAuth.vue'),
            meta: { title: '谷歌验证器', nav: 'security' },
          },
          {
            path: 'security/phone',
            name: 'accountSecurityPhone',
            component: () => import('@/pages/member/bindPhone.vue'),
            meta: { title: '绑定手机', nav: 'security' },
          },
          {
            path: 'security/email',
            name: 'accountSecurityEmail',
            component: () => import('@/pages/member/bindEmail.vue'),
            meta: { title: '绑定邮箱', nav: 'security' },
          },
          {
            path: 'security/devices',
            name: 'accountSecurityDevices',
            component: () => import('@/pages/member/loginDevices.vue'),
            meta: { title: '登录设备', nav: 'security' },
          },
          {
            path: 'security/records',
            name: 'accountSecurityRecords',
            component: () => import('@/pages/member/loginRecord.vue'),
            meta: { title: '登录记录', nav: 'security' },
          },
          {
            path: 'invite',
            name: 'accountInvite',
            component: () => import('@/pages/member/inviteRebate.vue'),
            meta: { title: '邀请返佣', nav: 'invite' },
          },
        ],
      },
    ],
  },
  {
    path: '/:pathMatch(.*)*',
    name: 'notFound',
    redirect: '/home',
  },
];

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior() {
    return { top: 0 };
  },
});

export default router;

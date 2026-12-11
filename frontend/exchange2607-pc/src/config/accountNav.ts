export interface AccountNavItem {
  /** 侧栏高亮 key，与路由 meta.nav 对应 */
  key: string;
  /** i18n key */
  label: string;
  icon: string;
  to: string;
}

export interface AccountNavGroup {
  key: string;
  /** i18n key */
  title: string;
  items: AccountNavItem[];
}

/** 账户中心侧栏导航：侧栏与面包屑共用同一份配置 */
export const ACCOUNT_NAV: AccountNavGroup[] = [
  {
    key: 'account',
    title: 'account.nav.groupAccount',
    items: [
      { key: 'overview', label: 'account.nav.overview', icon: 'dashboard', to: '/account/overview' },
      { key: 'security', label: 'account.nav.security', icon: 'lock-on', to: '/account/security' },
      { key: 'verify', label: 'account.nav.verify', icon: 'secured', to: '/account/verify' },
      { key: 'profile', label: 'account.nav.profile', icon: 'user', to: '/account/profile' },
    ],
  },
  {
    key: 'invite',
    title: 'account.nav.groupInvite',
    items: [
      { key: 'invite', label: 'account.nav.invite', icon: 'gift', to: '/account/invite' },
    ],
  },
];

/** 账户中心的路径前缀，用于判断某条路由是否属于账户中心 */
export const ACCOUNT_PATH_PREFIX = '/account';

/** 安全中心子页统一面包屑：账户中心 / 安全中心 / 当前页 */
export function securityCrumbs(t: (key: string) => string, leaf: string) {
  return [
    { label: t('account.title'), to: '/account/overview' },
    { label: t('account.security.title'), to: '/account/security' },
    { label: leaf },
  ];
}


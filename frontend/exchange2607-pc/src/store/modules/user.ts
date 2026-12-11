import { defineStore } from 'pinia';

import { apiData } from '@/api/http';
import { authApi, memberApi } from '@/api/modules';
import type { TokenInfo, MemberInfo } from '@/api/types';

const InitMemberInfo: Partial<MemberInfo> = {};

export const useUserStore = defineStore('user', {
  state: () => ({
    tokenName: '',
    tokenValue: '',
    accountId: '',
    memberInfo: { ...InitMemberInfo } as Partial<MemberInfo>,
  }),
  getters: {
    isLoggedIn: (state) => !!state.tokenName && !!state.tokenValue,
    uploadHeaders(state): Record<string, string> {
      if (state.tokenName && state.tokenValue) {
        return { [state.tokenName]: state.tokenValue };
      }
      return {};
    },
  },
  actions: {
    setToken(token: TokenInfo) {
      this.tokenName = token.tokenName;
      this.tokenValue = token.tokenValue;
      this.accountId = token.accountId;
    },
    async login(params: {
      contactType: string;
      contact: string;
      loginType: string;
      loginPwd?: string;
      verificationCode?: string;
      phoneAreaCode?: string;
      googleVerCode?: string;
    }) {
      const token = await apiData(authApi.login(params));
      this.setToken(token);
      await this.loadMemberInfo().catch(() => {});
    },
    async loadMemberInfo() {
      const info = await apiData(memberApi.getMemberInfo());
      this.memberInfo = info;
      return info;
    },
    async logout() {
      if (this.tokenName) {
        await authApi.logout().catch(() => {});
      }
      this.tokenName = '';
      this.tokenValue = '';
      this.accountId = '';
      this.memberInfo = { ...InitMemberInfo };
    },
  },
  persist: {
    key: 'pc-user',
    paths: ['tokenName', 'tokenValue', 'accountId', 'memberInfo'],
  },
});

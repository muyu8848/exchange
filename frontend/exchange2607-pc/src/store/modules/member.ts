import { defineStore } from 'pinia';

import { apiData } from '@/api/http';
import { memberApi } from '@/api/modules';
import type { MemberInfo } from '@/api/types';
import { useUserStore } from './user';

const CACHE_TTL = 10 * 1000;

export const useMemberStore = defineStore('member', {
  state: () => ({
    memberInfo: {} as Partial<MemberInfo>,
    lastLoadedAt: 0,
  }),
  getters: {
    displayName: (state) => state.memberInfo.nickName || 'Member',
  },
  actions: {
    async ensureMemberInfo(force = false) {
      const userStore = useUserStore();
      if (!userStore.isLoggedIn) return this.memberInfo;
      const fresh = Date.now() - this.lastLoadedAt < CACHE_TTL;
      if (!force && fresh && Object.keys(this.memberInfo).length) return this.memberInfo;
      return await this.refreshMemberInfo();
    },
    async refreshMemberInfo() {
      const info = await apiData(memberApi.getMemberInfo());
      this.memberInfo = info || {};
      this.lastLoadedAt = Date.now();
      const userStore = useUserStore();
      userStore.memberInfo = this.memberInfo;
      return this.memberInfo;
    },
    clearMemberInfo() {
      this.memberInfo = {};
      this.lastLoadedAt = 0;
      const userStore = useUserStore();
      userStore.memberInfo = {};
    },
  },
});

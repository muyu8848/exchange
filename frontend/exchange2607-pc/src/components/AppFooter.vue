<template>
  <footer class="pc-footer">
    <div class="pc-footer__inner">
      <div class="pc-footer__grid">
        <!-- 品牌列 -->
        <div class="pc-footer__brand-col">
          <div class="pc-footer__brand">
            <span class="pc-footer__brand-mark">E</span>
            <span class="pc-footer__brand-name">EXCHANGE</span>
          </div>
          <p class="pc-footer__desc">{{ t('footer.desc') }}</p>
        </div>

        <!-- 交易列 -->
        <div class="pc-footer__col">
          <h4 class="pc-footer__col-title">{{ t('footer.colTrade') }}</h4>
          <router-link to="/spotTrade" class="pc-footer__link">{{ t('tabbar.spot') }}</router-link>
          <router-link to="/perpTrade" class="pc-footer__link">{{ t('perpTrade.title') }}</router-link>
          <router-link to="/secondContractTrade" class="pc-footer__link">{{ t('secondContractTrade.title') }}</router-link>
          <router-link to="/c2cHall" class="pc-footer__link">{{ t('c2c.tabbar.tradeHall') }}</router-link>
          <router-link to="/convert" class="pc-footer__link">{{ t('convert.title') }}</router-link>
        </div>

        <!-- 资产列 -->
        <div class="pc-footer__col">
          <h4 class="pc-footer__col-title">{{ t('footer.colAssets') }}</h4>
          <router-link to="/deposit" class="pc-footer__link">{{ t('deposit.title') }}</router-link>
          <router-link to="/withdraw" class="pc-footer__link">{{ t('withdraw.title') }}</router-link>
          <router-link to="/assetTransfer" class="pc-footer__link">{{ t('assetTransfer.title') }}</router-link>
          <router-link to="/assets" class="pc-footer__link">{{ t('tabbar.assets') }}</router-link>
          <router-link to="/investment" class="pc-footer__link">{{ t('investmentCommon.earn') }}</router-link>
        </div>

        <!-- 支持列 -->
        <div class="pc-footer__col">
          <h4 class="pc-footer__col-title">{{ t('footer.colSupport') }}</h4>
          <router-link to="/noticeList" class="pc-footer__link">{{ t('footer.notice') }}</router-link>
          <router-link to="/usingHelpList" class="pc-footer__link">{{ t('footer.help') }}</router-link>
          <button type="button" class="pc-footer__link" @click="openSupport">{{ t('footer.support') }}</button>
          <router-link to="/account/security" class="pc-footer__link">{{ t('footer.security') }}</router-link>
        </div>
      </div>

      <div class="pc-footer__bottom">
        <span class="pc-footer__copyright">{{ t('footer.copyright') }}</span>
        <div class="pc-footer__legal">
          <span>{{ t('footer.terms') }}</span>
          <span>{{ t('footer.privacy') }}</span>
        </div>
      </div>
      <p class="pc-footer__risk">{{ t('footer.risk') }}</p>
    </div>
  </footer>
</template>

<script setup lang="ts">
import { useI18n } from 'vue-i18n';
import { MessagePlugin } from 'tdesign-vue-next';

import { openCustomerServiceInNewTabAsync } from '@/utils/customerService';

const { t } = useI18n();

async function openSupport() {
  const ok = await openCustomerServiceInNewTabAsync();
  if (!ok) MessagePlugin.warning(t('home.supportBusy'));
}
</script>

<style scoped>
.pc-footer {
  margin-top: var(--pc-space-2xl);
  border-top: 1px solid var(--pc-border);
  background: var(--pc-surface);
}
.pc-footer__inner {
  max-width: var(--pc-container-width);
  margin: 0 auto;
  padding: var(--pc-space-xl) var(--pc-space-lg) var(--pc-space-lg);
}
.pc-footer__grid {
  display: grid;
  grid-template-columns: 1.5fr 1fr 1fr 1fr;
  gap: var(--pc-space-xl);
  padding-bottom: var(--pc-space-xl);
  border-bottom: 1px solid var(--pc-border);
}

/* 品牌列 */
.pc-footer__brand-col {
  display: flex;
  flex-direction: column;
  gap: var(--pc-space-md);
}
.pc-footer__brand {
  display: flex;
  align-items: center;
  gap: 8px;
}
.pc-footer__brand-mark {
  width: 28px;
  height: 28px;
  border-radius: 6px;
  background: linear-gradient(135deg, var(--pc-gold), var(--pc-gold-deep));
  color: var(--pc-bg);
  font-weight: 800;
  font-size: 15px;
  display: flex;
  align-items: center;
  justify-content: center;
}
.pc-footer__brand-name {
  font-weight: 700;
  font-size: var(--pc-font-lg);
  letter-spacing: 1px;
  color: var(--pc-gold);
}
.pc-footer__desc {
  font-size: var(--pc-font-sm);
  color: var(--pc-text-dim);
  line-height: 1.7;
  max-width: 280px;
}

/* 链接列 */
.pc-footer__col {
  display: flex;
  flex-direction: column;
  gap: var(--pc-space-sm);
}
.pc-footer__col-title {
  margin: 0 0 var(--pc-space-xs);
  font-size: var(--pc-font-sm);
  font-weight: 600;
  color: var(--pc-text-bright);
  text-transform: uppercase;
  letter-spacing: 0.04em;
}
.pc-footer__link {
  padding: 0;
  border: 0;
  background: transparent;
  color: var(--pc-text-muted);
  font-size: var(--pc-font-base);
  text-decoration: none;
  cursor: pointer;
  transition: color var(--pc-transition);
  text-align: left;
  width: fit-content;
}
.pc-footer__link:hover {
  color: var(--pc-gold);
}

/* 底部 */
.pc-footer__bottom {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--pc-space-md);
  padding: var(--pc-space-md) 0;
  flex-wrap: wrap;
}
.pc-footer__copyright {
  font-size: var(--pc-font-sm);
  color: var(--pc-text-dim);
}
.pc-footer__legal {
  display: flex;
  gap: var(--pc-space-lg);
  font-size: var(--pc-font-sm);
  color: var(--pc-text-dim);
}
.pc-footer__legal span {
  cursor: pointer;
  transition: color var(--pc-transition);
}
.pc-footer__legal span:hover {
  color: var(--pc-gold);
}
.pc-footer__risk {
  margin: 0;
  font-size: var(--pc-font-xs);
  line-height: 1.7;
  color: var(--pc-text-dim);
}

@media (max-width: 768px) {
  .pc-footer__grid {
    grid-template-columns: 1fr 1fr;
    gap: var(--pc-space-lg);
  }
  .pc-footer__brand-col {
    grid-column: 1 / -1;
  }
  .pc-footer__bottom {
    flex-direction: column;
    align-items: flex-start;
  }
}
</style>

import router from '@/router';
import { useUserStore } from '@/store';
import { resetUnauthorizedHandled } from '@/utils/request';

router.beforeEach((to, from, next) => {
  const userStore = useUserStore();
  const isPublic = to.meta.public === true;

  if (!userStore.isLoggedIn) {
    resetUnauthorizedHandled();
    if (isPublic) {
      next();
    } else {
      next({ path: '/login', query: { redirect: encodeURIComponent(to.fullPath) } });
    }
    return;
  }

  if (to.path === '/login') {
    next({ path: '/home' });
    return;
  }
  next();
});

const BRAND = 'EXCHANGE';

router.afterEach((to) => {
  const title = typeof to.meta.title === 'string' ? to.meta.title : '';
  document.title = title ? `${title} · ${BRAND}` : BRAND;
});

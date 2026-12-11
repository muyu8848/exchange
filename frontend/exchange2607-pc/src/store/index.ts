import { createPinia } from 'pinia';
import { createPersistedState } from 'pinia-plugin-persistedstate';

const store = createPinia();
store.use(createPersistedState());

export { store };
export * from './modules/user';
export * from './modules/member';
export * from './modules/app';

export default store;

import { computed, ref, watch } from 'vue';
import { MessagePlugin } from 'tdesign-vue-next';
import { useI18n } from 'vue-i18n';

import { apiData } from '@/api/http';
import { memberApi } from '@/api/modules';
import { useMemberStore } from '@/store';
import { useCountdown } from './useCountdown';

export function useBindContact(contactType: 'email' | 'phone') {
  const { t } = useI18n();
  const memberStore = useMemberStore();
  const isPhone = contactType === 'phone';

  const contact = ref('');
  const phoneAreaCode = ref('86');
  const code = ref('');
  const oldCode = ref('');
  const sending = ref(false);
  const submitting = ref(false);
  const sendingOld = ref(false);
  const { counting: newCounting, start: startNewCounting } = useCountdown();
  const { counting: oldCounting, start: startOldCounting } = useCountdown();
  const contactText = () => String(contact.value ?? '').trim();
  const codeText = () => String(code.value ?? '').trim();
  const oldCodeText = () => String(oldCode.value ?? '').trim();

  // 输入框统一用 text 类型（避免 number 的上下箭头），这里兜底保证值始终是字符串
  [code, oldCode].forEach((field) => {
    watch(field, (value) => {
      const digits = String(value ?? '').replace(/\D/g, '').slice(0, 6);
      if (digits !== value) field.value = digits;
    });
  });
  // 手机号只保留数字；邮箱不做过滤
  if (isPhone) {
    watch(contact, (value) => {
      const digits = String(value ?? '').replace(/\D/g, '').slice(0, 12);
      if (digits !== value) contact.value = digits;
    });
  }

  const isRebind = computed(() => {
    const info = memberStore.memberInfo;
    return isPhone ? !!info.phone : !!info.email;
  });
  const oldContactDisplay = computed(() => {
    const info = memberStore.memberInfo;
    return isPhone ? `+${info.phoneAreaCode || '86'} ${info.phone || ''}`.trim() : info.email || '';
  });

  function validContact() {
    const v = contactText();
    return isPhone ? /^\d{6,12}$/.test(v) : /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(v);
  }

  async function sendCode() {
    if (!validContact()) {
      MessagePlugin.warning(t(isPhone ? 'bindContact.invalidPhone' : 'bindContact.invalidEmail'));
      return;
    }
    sending.value = true;
    try {
      await apiData(memberApi.sendBindVerificationCode({
        contactType,
        contact: contactText(),
        ...(isPhone ? { phoneAreaCode: phoneAreaCode.value } : {}),
      }));
      MessagePlugin.success(t('common.codeSent'));
      startNewCounting();
    } finally {
      sending.value = false;
    }
  }

  async function sendOldCode() {
    const old = oldContactDisplay.value;
    if (!old) {
      MessagePlugin.warning(t('bindContact.noOldContact'));
      return;
    }
    sendingOld.value = true;
    try {
      await apiData(memberApi.sendRebindVerificationCode({
        contactType,
        contact: old.replace(/^\+\d+\s*/, ''),
        ...(isPhone ? { phoneAreaCode: memberStore.memberInfo.phoneAreaCode || '86' } : {}),
      }));
      MessagePlugin.success(t('common.codeSent'));
      startOldCounting();
    } finally {
      sendingOld.value = false;
    }
  }

  async function submit() {
    if (!validContact()) {
      MessagePlugin.warning(t(isPhone ? 'bindContact.invalidPhone' : 'bindContact.invalidEmail'));
      return false;
    }
    if (!/^\d{6}$/.test(codeText())) {
      MessagePlugin.warning(t('bindContact.invalidCode'));
      return false;
    }
    const base = {
      contactType,
      contact: contactText(),
      ...(isPhone ? { phoneAreaCode: phoneAreaCode.value } : {}),
      verificationCode: codeText(),
    };
    submitting.value = true;
    try {
      if (isRebind.value) {
        if (!/^\d{6}$/.test(oldCodeText())) {
          MessagePlugin.warning(t('bindContact.invalidOldCode'));
          return false;
        }
        await apiData(memberApi.changeBindContact({ ...base, oldVerificationCode: oldCodeText() }));
      } else {
        await apiData(memberApi.bindContact(base));
      }
      await memberStore.refreshMemberInfo();
      MessagePlugin.success(t('common.bindSuccess'));
      return true;
    } finally {
      submitting.value = false;
    }
  }

  return {
    contact,
    phoneAreaCode,
    code,
    oldCode,
    sending,
    submitting,
    sendingOld,
    newCounting,
    oldCounting,
    isRebind,
    oldContactDisplay,
    validContact,
    sendCode,
    sendOldCode,
    submit,
  };
}

import { useUserStore } from '@/store';

export function getUploadHeaders(): Record<string, string> {
  const userStore = useUserStore();
  if (!userStore.tokenName || !userStore.tokenValue) return {};
  return { [userStore.tokenName]: userStore.tokenValue };
}

export function parseUploadUrl(responseData: string | any): string {
  const json = typeof responseData === 'string' ? JSON.parse(responseData) : responseData;
  if (json.code === 200 && Array.isArray(json.data) && json.data.length > 0) {
    return json.data[0];
  }
  throw new Error(json.msg || '上传失败');
}

const STORAGE_UPLOAD_URL = '/api/storage/upload';

export function uploadOneFile(file: File): Promise<string> {
  const form = new FormData();
  form.append('files', file);
  return fetch(STORAGE_UPLOAD_URL, {
    method: 'POST',
    headers: getUploadHeaders(),
    body: form,
  }).then((res) => res.json()).then(parseUploadUrl);
}

export function chooseAndUploadImage(count = 1): Promise<string[]> {
  return new Promise((resolve, reject) => {
    const input = document.createElement('input');
    input.type = 'file';
    input.accept = 'image/*';
    input.multiple = count > 1;
    input.onchange = async () => {
      try {
        const files = Array.from(input.files || []).slice(0, count);
        const urls: string[] = [];
        for (const file of files) urls.push(await uploadOneFile(file));
        resolve(urls);
      } catch (e) { reject(e); }
    };
    input.oncancel = () => reject(new Error('cancelled'));
    input.click();
  });
}

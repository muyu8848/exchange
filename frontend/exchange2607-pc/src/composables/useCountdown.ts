import { onUnmounted, ref } from 'vue';

export function useCountdown() {
  const counting = ref(0);
  let timer: ReturnType<typeof setInterval> | null = null;

  function start(seconds = 60) {
    stop();
    counting.value = seconds;
    timer = setInterval(() => {
      counting.value -= 1;
      if (counting.value <= 0) stop();
    }, 1000);
  }

  function stop() {
    if (timer) clearInterval(timer);
    timer = null;
    counting.value = 0;
  }

  onUnmounted(stop);

  return { counting, start, stop };
}

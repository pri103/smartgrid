import { Toast } from '../types';

type ToastListener = (toast: Omit<Toast, 'id'>) => void;
const listeners: ToastListener[] = [];

export const toastBus = {
  subscribe(listener: ToastListener) {
    listeners.push(listener);
    return () => {
      const idx = listeners.indexOf(listener);
      if (idx !== -1) listeners.splice(idx, 1);
    };
  },
  emit(toast: Omit<Toast, 'id'>) {
    listeners.forEach((fn) => fn(toast));
  },
  success(message: string) {
    this.emit({ message, type: 'success' });
  },
  error(message: string) {
    this.emit({ message, type: 'error' });
  },
  warning(message: string) {
    this.emit({ message, type: 'warning' });
  },
  info(message: string) {
    this.emit({ message, type: 'info' });
  }
};

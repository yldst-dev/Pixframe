import React from 'react';
import ReactDOM from 'react-dom/client';
import { Analytics } from '@vercel/analytics/react';
import { Capacitor } from '@capacitor/core';
import { StatusBar, Style } from '@capacitor/status-bar';
import ToastHost from './components/ui/toast-host';
import { initializeSafeStorage } from './utils/safe-storage';
import { isAnalyticsEnabled } from './analytics';

import './index.css';
import './fonts';
import './update-latest-version';

const renderApp = async () => {
  const { default: Router } = await import('./router');

  ReactDOM.createRoot(document.getElementById('root')!).render(
    <React.StrictMode>
      <Router />
      <ToastHost />
      {isAnalyticsEnabled && <Analytics />}
    </React.StrictMode>
  );
};

const bootstrap = async () => {
  try {
    if (Capacitor.isNativePlatform()) {
      document.body.classList.add('native-app');
      await StatusBar.setOverlaysWebView({ overlay: true });
      await StatusBar.setStyle({ style: Style.Light });
    } else {
      document.body.classList.remove('native-app');
    }
    await initializeSafeStorage();
    await import('./locales');
  } catch (error) {
    console.error('Failed to initialize safe storage', error);
    await import('./locales');
  }
  await renderApp();
};

void bootstrap();

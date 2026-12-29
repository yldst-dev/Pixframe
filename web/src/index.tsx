import React from 'react';
import ReactDOM from 'react-dom/client';
import { Analytics } from '@vercel/analytics/react';
import Router from './router';
import { isAnalyticsEnabled } from './analytics';

import './index.css';
import './locales';
import './fonts';
import './update-latest-version';

ReactDOM.createRoot(document.getElementById('root')!).render(
  <React.StrictMode>
    <Router />
    {isAnalyticsEnabled && <Analytics />}
  </React.StrictMode>
);

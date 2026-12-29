import { useEffect } from 'react';
import { BrowserRouter, Route, Routes } from 'react-router-dom';
import TermAndConditionsPage from './pages/term-and-conditions';
import PrivacyPolicyPage from './pages/privacy-policy';
import SponsorsPage from './pages/sponsors';
import LabPage from './pages/lab/page';
import MetadataPage from './pages/metadata/page';
import MobileLayout from './components/mobile-layout';

const Router = () => {
  useEffect(() => {
    const isDev = (import.meta as ImportMeta & { env?: { DEV?: boolean } }).env?.DEV === true;
    if (!isDev) return;
    const isMobile = /Android|webOS|iPhone|iPad|iPod|BlackBerry|IEMobile|Opera Mini/i.test(navigator.userAgent) || window.innerWidth < 1024;

    if (!isMobile && window.location.port === '5174') {
      const targetUrl = new URL(window.location.href);
      targetUrl.port = '5173';
      window.location.href = targetUrl.toString();
    }
  }, []);

  return (
    <BrowserRouter>
      <Routes>
        <Route path="/" element={<MobileLayout />} />
        <Route path="/privacy_policy.html" element={<PrivacyPolicyPage />} />
        <Route path="/term_and_conditions.html" element={<TermAndConditionsPage />} />
        <Route path="/sponsors" element={<SponsorsPage />} />
        <Route path="/lab" element={<LabPage />} />
        <Route path="/metadata" element={<MetadataPage />} />
      </Routes>
    </BrowserRouter>
  );
};

export default Router;

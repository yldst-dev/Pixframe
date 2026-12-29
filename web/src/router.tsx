import { useSyncExternalStore } from 'react';
import { BrowserRouter, Route, Routes } from 'react-router-dom';
import TermAndConditionsPage from './pages/term-and-conditions';
import PrivacyPolicyPage from './pages/privacy-policy';
import SponsorsPage from './pages/sponsors';
import LabPage from './pages/lab/page';
import LandingPage from './pages/landing';
import MetadataPage from './pages/metadata/page';
import DesktopLayout from './components/desktop-layout';
import MobileLayout from './components/mobile-layout';
import ToastHost from './components/ui/toast-host';

const DESKTOP_QUERY = '(min-width: 1024px)';

const subscribeToDesktopQuery = (onChange: () => void) => {
  const mediaQuery = window.matchMedia(DESKTOP_QUERY);
  mediaQuery.addEventListener('change', onChange);
  return () => mediaQuery.removeEventListener('change', onChange);
};

const getIsDesktop = () => window.matchMedia(DESKTOP_QUERY).matches;

const Router = () => {
  const isDesktop = useSyncExternalStore(subscribeToDesktopQuery, getIsDesktop, () => true);

  return (
    <BrowserRouter>
      <Routes>
        <Route path="/" element={<LandingPage />} />
        <Route path="/app" element={isDesktop ? <DesktopLayout /> : <MobileLayout />} />
        <Route path="/privacy_policy.html" element={<PrivacyPolicyPage />} />
        <Route path="/term_and_conditions.html" element={<TermAndConditionsPage />} />
        <Route path="/sponsors" element={<SponsorsPage />} />
        <Route path="/lab" element={<LabPage />} />
        <Route path="/metadata" element={<MetadataPage />} />
      </Routes>
      <ToastHost />
    </BrowserRouter>
  );
};

export default Router;

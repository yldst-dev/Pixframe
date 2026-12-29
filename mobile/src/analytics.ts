import { Capacitor } from '@capacitor/core';

const GA_MEASUREMENT_ID = 'G-DGLD1E89C7';
const CLOUDFLARE_BEACON_TOKEN = 'ebef0c4c12f74e948a3ec4ac774853cd';

declare global {
  interface Window {
    dataLayer?: unknown[];
    doNotTrack?: string;
  }
}

function appendScript(src: string, attributes: Record<string, string> = {}): void {
  const script = document.createElement('script');
  script.src = src;
  script.async = true;
  script.referrerPolicy = 'strict-origin-when-cross-origin';
  Object.entries(attributes).forEach(([name, value]) => script.setAttribute(name, value));
  document.head.appendChild(script);
}

function loadGoogleAnalytics(): void {
  const dataLayer = (window.dataLayer = window.dataLayer ?? []);

  function gtag(..._args: unknown[]): void {
    dataLayer.push(arguments);
  }

  gtag('js', new Date());
  gtag('config', GA_MEASUREMENT_ID);
  appendScript(`https://www.googletagmanager.com/gtag/js?id=${GA_MEASUREMENT_ID}`);
}

function loadCloudflareBeacon(): void {
  appendScript('https://static.cloudflareinsights.com/beacon.min.js', { 'data-cf-beacon': JSON.stringify({ token: CLOUDFLARE_BEACON_TOKEN }) });
}

function isLocalOrigin(): boolean {
  if (typeof window === 'undefined') return true;
  const { protocol, hostname } = window.location;
  return (protocol !== 'http:' && protocol !== 'https:') || hostname === 'localhost' || hostname === '127.0.0.1' || hostname === '[::1]';
}

function hasPrivacyOptOut(): boolean {
  if (typeof window === 'undefined' || typeof navigator === 'undefined') return true;
  const nav = navigator as Navigator & { globalPrivacyControl?: boolean };
  return nav.doNotTrack === '1' || window.doNotTrack === '1' || nav.globalPrivacyControl === true;
}

export const isAnalyticsEnabled = !Capacitor.isNativePlatform() && !isLocalOrigin() && !hasPrivacyOptOut();

if (isAnalyticsEnabled) {
  loadGoogleAnalytics();
  loadCloudflareBeacon();
}

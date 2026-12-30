import type { ClientPlatform, MobileDownloadPlatform, ShowcaseSceneId } from '../domain/entities';

export interface ClientPlatformSignal {
  readonly userAgent: string;
  readonly platform?: string;
  readonly maxTouchPoints?: number;
  readonly uaDataPlatform?: string;
}

export const detectClientPlatform = (signal: ClientPlatformSignal): ClientPlatform => {
  const uaPlatform = signal.uaDataPlatform?.trim().toLowerCase() ?? '';
  const ua = signal.userAgent.toLowerCase();
  const navPlatform = signal.platform?.trim().toLowerCase() ?? '';

  if (uaPlatform === 'android' || ua.includes('android')) {
    return 'android';
  }

  if (
    uaPlatform === 'ios' ||
    /iphone|ipad|ipod/.test(ua) ||
    ((navPlatform === 'macintel' || ua.includes('macintosh')) && (signal.maxTouchPoints ?? 0) > 1)
  ) {
    return 'ios';
  }

  if (uaPlatform === 'macos' || navPlatform.includes('mac') || ua.includes('mac os x')) {
    return 'macos';
  }

  return 'desktop';
};

export const detectBrowserClientPlatform = (): ClientPlatform => {
  if (typeof navigator === 'undefined') {
    return 'desktop';
  }

  const nav = navigator as Navigator & {
    userAgentData?: {
      platform?: string;
    };
  };

  return detectClientPlatform({
    userAgent: navigator.userAgent ?? '',
    platform: navigator.platform,
    maxTouchPoints: navigator.maxTouchPoints,
    uaDataPlatform: nav.userAgentData?.platform,
  });
};

export const resolveDefaultDownloadPlatform = (clientPlatform: ClientPlatform): MobileDownloadPlatform =>
  clientPlatform === 'ios' || clientPlatform === 'macos' ? 'ios' : 'android';

export const resolveDefaultShowcaseScene = (clientPlatform: ClientPlatform): ShowcaseSceneId => {
  if (clientPlatform === 'android') return 'android';
  if (clientPlatform === 'ios') return 'ios';
  return 'ios';
};

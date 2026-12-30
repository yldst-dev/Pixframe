import type { LandingAction, ShowcaseScene } from '../domain/entities';
import type { LandingRepositoryPort } from '../domain/ports';

export const PIXFRAME_APP_ROUTE = '/app';
export const PIXFRAME_REPOSITORY_URL = 'https://github.com/yldst-dev/Pixframe';
export const PIXFRAME_RELEASES_URL = `${PIXFRAME_REPOSITORY_URL}/releases`;
export const PIXFRAME_APK_DOWNLOAD_URL = `${PIXFRAME_RELEASES_URL}/latest/download/Pixframe-android.apk`;

const LANDING_ACTIONS: readonly LandingAction[] = [
  {
    id: 'open-app',
    href: PIXFRAME_APP_ROUTE,
    kind: 'internal',
    emphasis: 'primary',
    labelKey: 'landing.open-app',
    fallbackLabel: 'Open PixFrame',
  },
  {
    id: 'download-apk',
    href: PIXFRAME_APK_DOWNLOAD_URL,
    kind: 'download',
    emphasis: 'secondary',
    labelKey: 'landing.download-apk',
    fallbackLabel: 'Download App (APK)',
    downloadFileName: 'Pixframe-android.apk',
  },
];

const SHOWCASE_SCENES: readonly ShowcaseScene[] = [
  {
    id: 'light-frame',
    imageSrc: '/images/landing/light-frame.jpg',
    labelKey: 'landing.scene-light',
    fallbackLabel: 'White frame',
    altKey: 'landing.scene-light-alt',
    fallbackAlt: 'White gallery photo frame with brushed aluminum rangefinder camera',
  },
  {
    id: 'dark-frame',
    imageSrc: '/images/landing/dark-frame.jpg',
    labelKey: 'landing.scene-dark',
    fallbackLabel: 'Dark frame',
    altKey: 'landing.scene-dark-alt',
    fallbackAlt: 'Matte black gallery photo frame with anodized prime lens',
  },
];

export class StaticLandingRepository implements LandingRepositoryPort {
  getActions(): readonly LandingAction[] {
    return LANDING_ACTIONS;
  }

  getScenes(): readonly ShowcaseScene[] {
    return SHOWCASE_SCENES;
  }

  getRepositoryUrl(): string {
    return PIXFRAME_REPOSITORY_URL;
  }

  getReleasesUrl(): string {
    return PIXFRAME_RELEASES_URL;
  }
}

export const defaultLandingRepository: LandingRepositoryPort = new StaticLandingRepository();

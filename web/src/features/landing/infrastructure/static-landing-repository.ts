import type { ShowcaseScene } from '../domain/entities';
import type { LandingRepositoryPort } from '../domain/ports';

export const PIXFRAME_APP_ROUTE = '/app';
export const PIXFRAME_REPOSITORY_URL = 'https://github.com/yldst-dev/Pixframe';
export const PIXFRAME_RELEASES_URL = `${PIXFRAME_REPOSITORY_URL}/releases`;
export const PIXFRAME_APK_DOWNLOAD_URL = `${PIXFRAME_RELEASES_URL}/latest/download/Pixframe-android.apk`;
export const PIXFRAME_IPA_DOWNLOAD_URL = `${PIXFRAME_RELEASES_URL}/latest/download/Pixframe-altstore.ipa`;
export const PIXFRAME_ALTSTORE_SOURCE_URL = `${PIXFRAME_RELEASES_URL}/latest/download/altstore-source.json`;

const SHOWCASE_SCENES: readonly ShowcaseScene[] = [
  {
    id: 'ios',
    imageSrc: '/images/landing/showcase-ios.png',
    labelKey: 'landing.scene-ios',
    fallbackLabel: 'iOS App',
    altKey: 'landing.scene-ios-alt',
    fallbackAlt: 'PixFrame iOS Liquid Glass app screens showing dark home, Sony EXIF Strap frame, and dark frame toggle',
  },
  {
    id: 'android',
    imageSrc: '/images/landing/showcase-android.png',
    labelKey: 'landing.scene-android',
    fallbackLabel: 'Android App',
    altKey: 'landing.scene-android-alt',
    fallbackAlt: 'PixFrame native Android app screens showing home, foldable two-pane editor, and update modal',
  },
  {
    id: 'web',
    imageSrc: '/images/landing/showcase-web.png',
    labelKey: 'landing.scene-web',
    fallbackLabel: 'Web Studio',
    altKey: 'landing.scene-web-alt',
    fallbackAlt: 'PixFrame desktop web workspace showing Fujifilm EXIF Strap frame editor',
  },
];

export class StaticLandingRepository implements LandingRepositoryPort {
  getAppRoute(): string {
    return PIXFRAME_APP_ROUTE;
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

  getDefaultApkUrl(): string {
    return PIXFRAME_APK_DOWNLOAD_URL;
  }

  getDefaultIpaUrl(): string {
    return PIXFRAME_IPA_DOWNLOAD_URL;
  }

  getAltStoreSourceUrl(): string {
    return PIXFRAME_ALTSTORE_SOURCE_URL;
  }
}

export const defaultLandingRepository: LandingRepositoryPort = new StaticLandingRepository();

export type ClientPlatform = 'android' | 'ios' | 'macos' | 'desktop';

export type MobileDownloadPlatform = 'android' | 'ios';

export type ShowcaseSceneId = 'ios' | 'android' | 'web';

export interface ShowcaseScene {
  readonly id: ShowcaseSceneId;
  readonly imageSrc: string;
  readonly labelKey: string;
  readonly fallbackLabel: string;
  readonly altKey: string;
  readonly fallbackAlt: string;
}

export interface LandingLanguageOption {
  readonly code: string;
  readonly label: string;
}

export interface RawReleaseRecord {
  readonly tag: string;
  readonly releaseUrl: string;
  readonly apkFileName: string;
  readonly apkDownloadUrl: string;
  readonly apkAssetDigest?: string;
  readonly apkBodySha256?: string;
  readonly apkChecksumFileUrl?: string;
  readonly ipaFileName: string;
  readonly ipaDownloadUrl?: string;
  readonly ipaAssetDigest?: string;
  readonly altStoreSourceUrl?: string;
}

export interface ReleaseArtifactChecksum {
  readonly platform: MobileDownloadPlatform;
  readonly version: string;
  readonly tag: string;
  readonly fileName: string;
  readonly sha256: string | null;
  readonly downloadUrl: string;
  readonly checksumFileUrl: string;
  readonly releaseUrl: string;
  readonly altStoreSourceUrl?: string;
}

export interface LatestReleaseArtifacts {
  readonly version: string;
  readonly tag: string;
  readonly releaseUrl: string;
  readonly android: ReleaseArtifactChecksum;
  readonly ios: ReleaseArtifactChecksum;
}

export type ReleaseDownloadState =
  | { readonly status: 'loading' }
  | { readonly status: 'ready'; readonly release: LatestReleaseArtifacts }
  | { readonly status: 'unavailable'; readonly fallbackUrl: string };

export interface PlatformDownloadOption {
  readonly platform: MobileDownloadPlatform;
  readonly href: string;
  readonly fileName: string;
  readonly labelKey: string;
  readonly fallbackLabel: string;
}

export interface LandingContent {
  readonly appRoute: string;
  readonly scenes: readonly ShowcaseScene[];
  readonly activeScene: ShowcaseScene;
  readonly repositoryUrl: string;
  readonly releasesUrl: string;
  readonly defaultApkUrl: string;
  readonly defaultIpaUrl: string;
  readonly altStoreSourceUrl: string;
}

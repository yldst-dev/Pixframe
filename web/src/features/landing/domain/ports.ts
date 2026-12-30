import type { RawReleaseRecord, ShowcaseScene } from './entities';

export interface LandingRepositoryPort {
  getAppRoute(): string;
  getScenes(): readonly ShowcaseScene[];
  getRepositoryUrl(): string;
  getReleasesUrl(): string;
  getDefaultApkUrl(): string;
  getDefaultIpaUrl(): string;
  getAltStoreSourceUrl(): string;
}

export interface ReleaseGatewayPort {
  fetchLatestRelease(signal?: AbortSignal): Promise<RawReleaseRecord | null>;
}

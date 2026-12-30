import type { LandingAction, RawApkReleaseRecord, ShowcaseScene } from './entities';

export interface LandingRepositoryPort {
  getActions(): readonly LandingAction[];
  getScenes(): readonly ShowcaseScene[];
  getRepositoryUrl(): string;
  getReleasesUrl(): string;
}

export interface ApkReleaseGatewayPort {
  fetchLatestApkRelease(signal?: AbortSignal): Promise<RawApkReleaseRecord | null>;
}

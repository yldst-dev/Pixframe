import type { RawApkReleaseRecord } from '../domain/entities';
import type { ApkReleaseGatewayPort } from '../domain/ports';
import { PIXFRAME_APK_DOWNLOAD_URL, PIXFRAME_RELEASES_URL } from './static-landing-repository';

const GITHUB_LATEST_RELEASE_API = 'https://api.github.com/repos/yldst-dev/Pixframe/releases/latest';
const APK_ASSET_NAME = 'Pixframe-android.apk';
const APK_CHECKSUM_ASSET_NAME = 'Pixframe-android.apk.sha256';
const CACHE_STORAGE_KEY = 'pixframe.latestApkRelease.v1';
const CACHE_TTL_MS = 60 * 1000;
const BODY_SHA256_PATTERN = /APK\s+SHA-256:\s*`?([0-9a-f]{64})`?/i;

interface GitHubReleaseAsset {
  readonly name?: unknown;
  readonly digest?: unknown;
  readonly browser_download_url?: unknown;
}

interface GitHubReleasePayload {
  readonly tag_name?: unknown;
  readonly html_url?: unknown;
  readonly body?: unknown;
  readonly assets?: unknown;
}

interface CachedReleaseEntry {
  readonly cachedAt: number;
  readonly record: RawApkReleaseRecord;
}

const TRUSTED_RELEASE_PREFIX = 'https://github.com/yldst-dev/Pixframe/';

let memoryCache: CachedReleaseEntry | null = null;

const isTrustedReleaseUrl = (value: unknown): value is string => typeof value === 'string' && value.startsWith(TRUSTED_RELEASE_PREFIX);

const isValidCachedRecord = (value: unknown): value is RawApkReleaseRecord => {
  if (!value || typeof value !== 'object') return false;
  const candidate = value as Partial<RawApkReleaseRecord>;
  return (
    typeof candidate.tag === 'string' &&
    candidate.tag.trim().length > 0 &&
    typeof candidate.fileName === 'string' &&
    isTrustedReleaseUrl(candidate.downloadUrl) &&
    isTrustedReleaseUrl(candidate.releaseUrl)
  );
};

const readCachedRecord = (): RawApkReleaseRecord | null => {
  const now = Date.now();
  if (memoryCache && now - memoryCache.cachedAt < CACHE_TTL_MS) {
    return memoryCache.record;
  }

  try {
    if (typeof sessionStorage === 'undefined') return null;
    const raw = sessionStorage.getItem(CACHE_STORAGE_KEY);
    if (!raw) return null;
    const parsed = JSON.parse(raw) as Partial<CachedReleaseEntry>;
    if (typeof parsed.cachedAt === 'number' && now - parsed.cachedAt < CACHE_TTL_MS && isValidCachedRecord(parsed.record)) {
      memoryCache = { cachedAt: parsed.cachedAt, record: parsed.record };
      return parsed.record;
    }
  } catch {
    return null;
  }

  return null;
};

const writeCachedRecord = (record: RawApkReleaseRecord): void => {
  const entry: CachedReleaseEntry = { cachedAt: Date.now(), record };
  memoryCache = entry;

  try {
    if (typeof sessionStorage !== 'undefined') {
      sessionStorage.setItem(CACHE_STORAGE_KEY, JSON.stringify(entry));
    }
  } catch {
    return;
  }
};

const parseGitHubReleasePayload = (payload: GitHubReleasePayload): RawApkReleaseRecord | null => {
  const tag = typeof payload.tag_name === 'string' ? payload.tag_name.trim() : '';
  const assets = Array.isArray(payload.assets) ? (payload.assets as GitHubReleaseAsset[]) : [];
  const apkAsset = assets.find((asset) => asset.name === APK_ASSET_NAME);
  if (!tag || !apkAsset) {
    return null;
  }

  const checksumAsset = assets.find((asset) => asset.name === APK_CHECKSUM_ASSET_NAME);
  const bodyText = typeof payload.body === 'string' ? payload.body : '';
  const bodyMatch = BODY_SHA256_PATTERN.exec(bodyText);

  return {
    tag,
    fileName: APK_ASSET_NAME,
    assetDigest: typeof apkAsset.digest === 'string' ? apkAsset.digest : undefined,
    bodySha256: bodyMatch?.[1],
    downloadUrl: isTrustedReleaseUrl(apkAsset.browser_download_url) ? apkAsset.browser_download_url : PIXFRAME_APK_DOWNLOAD_URL,
    checksumFileUrl: isTrustedReleaseUrl(checksumAsset?.browser_download_url) ? checksumAsset.browser_download_url : undefined,
    releaseUrl: isTrustedReleaseUrl(payload.html_url) ? payload.html_url : PIXFRAME_RELEASES_URL,
  };
};

export class GitHubApkReleaseGateway implements ApkReleaseGatewayPort {
  async fetchLatestApkRelease(signal?: AbortSignal): Promise<RawApkReleaseRecord | null> {
    const cached = readCachedRecord();
    if (cached) {
      return cached;
    }

    const response = await fetch(GITHUB_LATEST_RELEASE_API, {
      headers: { Accept: 'application/vnd.github+json' },
      signal,
    });
    if (!response.ok) {
      return null;
    }

    const payload = (await response.json()) as GitHubReleasePayload;
    const record = parseGitHubReleasePayload(payload);
    if (record) {
      writeCachedRecord(record);
    }
    return record;
  }
}

export const defaultApkReleaseGateway: ApkReleaseGatewayPort = new GitHubApkReleaseGateway();

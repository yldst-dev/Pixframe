import type { RawReleaseRecord } from '../domain/entities';
import type { ReleaseGatewayPort } from '../domain/ports';
import {
  PIXFRAME_ALTSTORE_SOURCE_URL,
  PIXFRAME_APK_DOWNLOAD_URL,
  PIXFRAME_IPA_DOWNLOAD_URL,
  PIXFRAME_RELEASES_URL,
} from './static-landing-repository';

const GITHUB_LATEST_RELEASE_API = 'https://api.github.com/repos/yldst-dev/Pixframe/releases/latest';
const APK_ASSET_NAME = 'Pixframe-android.apk';
const APK_CHECKSUM_ASSET_NAME = 'Pixframe-android.apk.sha256';
const IPA_ASSET_NAME = 'Pixframe-altstore.ipa';
const ALTSTORE_ASSET_NAME = 'altstore-source.json';
const CACHE_STORAGE_KEY = 'pixframe.latestRelease.v2';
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
  readonly record: RawReleaseRecord;
}

const TRUSTED_RELEASE_PREFIX = 'https://github.com/yldst-dev/Pixframe/';

let memoryCache: CachedReleaseEntry | null = null;

const isTrustedReleaseUrl = (value: unknown): value is string => typeof value === 'string' && value.startsWith(TRUSTED_RELEASE_PREFIX);

const isValidCachedRecord = (value: unknown): value is RawReleaseRecord => {
  if (!value || typeof value !== 'object') return false;
  const candidate = value as Partial<RawReleaseRecord>;
  return (
    typeof candidate.tag === 'string' &&
    candidate.tag.trim().length > 0 &&
    typeof candidate.apkFileName === 'string' &&
    isTrustedReleaseUrl(candidate.apkDownloadUrl) &&
    isTrustedReleaseUrl(candidate.releaseUrl)
  );
};

const readCachedRecord = (): RawReleaseRecord | null => {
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

const writeCachedRecord = (record: RawReleaseRecord): void => {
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

const parseGitHubReleasePayload = (payload: GitHubReleasePayload): RawReleaseRecord | null => {
  const tag = typeof payload.tag_name === 'string' ? payload.tag_name.trim() : '';
  const assets = Array.isArray(payload.assets) ? (payload.assets as GitHubReleaseAsset[]) : [];
  const apkAsset = assets.find((asset) => asset.name === APK_ASSET_NAME);
  const ipaAsset = assets.find((asset) => asset.name === IPA_ASSET_NAME);
  if (!tag || (!apkAsset && !ipaAsset)) {
    return null;
  }

  const checksumAsset = assets.find((asset) => asset.name === APK_CHECKSUM_ASSET_NAME);
  const altStoreAsset = assets.find((asset) => asset.name === ALTSTORE_ASSET_NAME);
  const bodyText = typeof payload.body === 'string' ? payload.body : '';
  const bodyMatch = BODY_SHA256_PATTERN.exec(bodyText);

  return {
    tag,
    releaseUrl: isTrustedReleaseUrl(payload.html_url) ? payload.html_url : PIXFRAME_RELEASES_URL,
    apkFileName: APK_ASSET_NAME,
    apkDownloadUrl: isTrustedReleaseUrl(apkAsset?.browser_download_url) ? apkAsset.browser_download_url : PIXFRAME_APK_DOWNLOAD_URL,
    apkAssetDigest: typeof apkAsset?.digest === 'string' ? apkAsset.digest : undefined,
    apkBodySha256: bodyMatch?.[1],
    apkChecksumFileUrl: isTrustedReleaseUrl(checksumAsset?.browser_download_url) ? checksumAsset.browser_download_url : undefined,
    ipaFileName: IPA_ASSET_NAME,
    ipaDownloadUrl: isTrustedReleaseUrl(ipaAsset?.browser_download_url) ? ipaAsset.browser_download_url : PIXFRAME_IPA_DOWNLOAD_URL,
    ipaAssetDigest: typeof ipaAsset?.digest === 'string' ? ipaAsset.digest : undefined,
    altStoreSourceUrl: isTrustedReleaseUrl(altStoreAsset?.browser_download_url) ? altStoreAsset.browser_download_url : PIXFRAME_ALTSTORE_SOURCE_URL,
  };
};

export class GitHubReleaseGateway implements ReleaseGatewayPort {
  async fetchLatestRelease(signal?: AbortSignal): Promise<RawReleaseRecord | null> {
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

export const defaultReleaseGateway: ReleaseGatewayPort = new GitHubReleaseGateway();

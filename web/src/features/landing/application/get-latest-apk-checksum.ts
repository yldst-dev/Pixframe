import type { LatestReleaseArtifacts, RawReleaseRecord } from '../domain/entities';
import type { ReleaseGatewayPort } from '../domain/ports';

const SHA256_HEX_PATTERN = /^[0-9a-f]{64}$/i;

export const normalizeSha256Hex = (raw: string | undefined): string | null => {
  if (!raw) return null;
  const trimmed = raw.trim();
  const candidate = trimmed.toLowerCase().startsWith('sha256:') ? trimmed.slice('sha256:'.length).trim() : trimmed;
  return SHA256_HEX_PATTERN.test(candidate) ? candidate.toLowerCase() : null;
};

export const verifyAndBuildReleaseArtifacts = (record: RawReleaseRecord | null, fallbackIpaUrl: string, fallbackAltStoreUrl: string): LatestReleaseArtifacts | null => {
  if (!record) return null;

  const tag = record.tag.trim();
  if (!tag) return null;
  const version = tag.replace(/^v/i, '');

  const apkAssetHash = normalizeSha256Hex(record.apkAssetDigest);
  const apkBodyHash = normalizeSha256Hex(record.apkBodySha256);
  const verifiedApkSha256 = apkAssetHash && apkBodyHash && apkAssetHash !== apkBodyHash ? null : (apkAssetHash ?? apkBodyHash);
  const verifiedIpaSha256 = normalizeSha256Hex(record.ipaAssetDigest);

  return {
    version,
    tag,
    releaseUrl: record.releaseUrl,
    android: {
      platform: 'android',
      version,
      tag,
      fileName: record.apkFileName,
      sha256: verifiedApkSha256,
      downloadUrl: record.apkDownloadUrl,
      checksumFileUrl: record.apkChecksumFileUrl || record.releaseUrl,
      releaseUrl: record.releaseUrl,
    },
    ios: {
      platform: 'ios',
      version,
      tag,
      fileName: record.ipaFileName,
      sha256: verifiedIpaSha256,
      downloadUrl: record.ipaDownloadUrl || fallbackIpaUrl,
      checksumFileUrl: record.releaseUrl,
      releaseUrl: record.releaseUrl,
      altStoreSourceUrl: record.altStoreSourceUrl || fallbackAltStoreUrl,
    },
  };
};

export const loadLatestReleaseArtifacts = async (
  gateway: ReleaseGatewayPort,
  fallbackIpaUrl: string,
  fallbackAltStoreUrl: string,
  signal?: AbortSignal
): Promise<LatestReleaseArtifacts | null> => {
  const record = await gateway.fetchLatestRelease(signal);
  return verifyAndBuildReleaseArtifacts(record, fallbackIpaUrl, fallbackAltStoreUrl);
};

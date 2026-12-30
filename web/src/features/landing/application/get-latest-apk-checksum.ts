import type { ApkReleaseChecksum, RawApkReleaseRecord } from '../domain/entities';
import type { ApkReleaseGatewayPort } from '../domain/ports';

const SHA256_HEX_PATTERN = /^[0-9a-f]{64}$/i;

export const normalizeSha256Hex = (raw: string | undefined): string | null => {
  if (!raw) return null;
  const trimmed = raw.trim();
  const candidate = trimmed.toLowerCase().startsWith('sha256:') ? trimmed.slice('sha256:'.length).trim() : trimmed;
  return SHA256_HEX_PATTERN.test(candidate) ? candidate.toLowerCase() : null;
};

export const verifyAndBuildApkChecksum = (record: RawApkReleaseRecord | null): ApkReleaseChecksum | null => {
  if (!record) return null;

  const assetHash = normalizeSha256Hex(record.assetDigest);
  const bodyHash = normalizeSha256Hex(record.bodySha256);

  if (assetHash && bodyHash && assetHash !== bodyHash) {
    return null;
  }

  const verifiedSha256 = assetHash ?? bodyHash;
  if (!verifiedSha256) {
    return null;
  }

  const tag = record.tag.trim();
  if (!tag) {
    return null;
  }
  const version = tag.replace(/^v/i, '');

  return {
    version,
    tag,
    fileName: record.fileName,
    sha256: verifiedSha256,
    downloadUrl: record.downloadUrl,
    checksumFileUrl: record.checksumFileUrl || record.releaseUrl,
    releaseUrl: record.releaseUrl,
  };
};

export const loadLatestApkChecksum = async (gateway: ApkReleaseGatewayPort, signal?: AbortSignal): Promise<ApkReleaseChecksum | null> => {
  const record = await gateway.fetchLatestApkRelease(signal);
  return verifyAndBuildApkChecksum(record);
};

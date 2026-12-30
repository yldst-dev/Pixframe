import { createHash } from 'node:crypto';
import { readFileSync, statSync, writeFileSync } from 'node:fs';
import { basename } from 'node:path';

const [apkPath, sha256FilePath, tag, version, jsonOutputPath] = process.argv.slice(2);

if (!apkPath || !sha256FilePath || !tag || !version || !jsonOutputPath) {
  throw new Error('Usage: node scripts/generate-apk-checksum.mjs <apkPath> <sha256FilePath> <tag> <version> <jsonOutputPath>');
}

const SHA256_HEX = /^[0-9a-f]{64}$/;
const apkBuffer = readFileSync(apkPath);
const computedSha256 = createHash('sha256').update(apkBuffer).digest('hex').toLowerCase();
const expectedRaw = readFileSync(sha256FilePath, 'utf8').trim().split(/\s+/)[0]?.toLowerCase() ?? '';

if (!SHA256_HEX.test(expectedRaw)) {
  throw new Error(`Invalid build-time SHA-256 file content in ${sha256FilePath}`);
}

if (computedSha256 !== expectedRaw) {
  throw new Error(`APK integrity verification failed: expected ${expectedRaw}, got ${computedSha256}`);
}

const fileName = basename(apkPath);
writeFileSync(sha256FilePath, `${computedSha256}  ${fileName}\n`, 'utf8');

const manifest = {
  fileName,
  version,
  tag,
  sha256: computedSha256,
  size: statSync(apkPath).size,
  releasedAt: new Date().toISOString(),
};

writeFileSync(jsonOutputPath, `${JSON.stringify(manifest, null, 2)}\n`, 'utf8');
console.log(`Verified ${fileName} SHA-256: ${computedSha256}`);

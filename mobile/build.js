import { readFileSync, writeFileSync } from 'fs';
import { execFileSync } from 'child_process';
import { createHash, randomUUID } from 'crypto';

const packageJson = readFileSync('package.json', 'utf8');
const version = JSON.parse(packageJson).version;

const bundleId = randomUUID();
execFileSync('zip', ['-r', `./${bundleId}.zip`, '.'], { cwd: 'dist' });

const checksum = createHash('sha256').update(readFileSync(`dist/${bundleId}.zip`)).digest('hex');

writeFileSync(
  'dist/version.json',
  JSON.stringify({
    version,
    url: `https://exif-frame.yldst.cam/${bundleId}.zip`,
    checksum,
  })
);

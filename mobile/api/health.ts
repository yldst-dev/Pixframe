import { timingSafeEqual } from 'node:crypto';

interface HealthRequest {
  method?: string;
  headers: Record<string, string | string[] | undefined>;
}

interface HealthResponse {
  setHeader(name: string, value: string): unknown;
  status(code: number): HealthResponse;
  json(body: unknown): unknown;
}

const startTime = Date.now();

function isAuthorized(provided: string | string[] | undefined, expected: string): boolean {
  if (typeof provided !== 'string') return false;

  const providedBuffer = Buffer.from(provided);
  const expectedBuffer = Buffer.from(expected);
  return providedBuffer.length === expectedBuffer.length && timingSafeEqual(providedBuffer, expectedBuffer);
}

export default function handler(req: HealthRequest, res: HealthResponse) {
  res.setHeader('Cache-Control', 'no-store');

  if (req.method !== 'GET' && req.method !== 'HEAD') {
    res.setHeader('Allow', 'GET, HEAD');
    return res.status(405).json({ error: 'Method Not Allowed' });
  }

  const expectedSecret = process.env.HEALTH_SECRET;

  if (!expectedSecret) {
    return res.status(200).json({ status: 'ok' });
  }

  if (!isAuthorized(req.headers['x-health-secret'], expectedSecret)) {
    return res.status(401).json({ error: 'Unauthorized' });
  }

  const uptimeMs = Date.now() - startTime;

  return res.status(200).json({
    status: 'ok',
    service: 'pixframe-mobile',
    uptime: Math.floor(uptimeMs / 1000),
    timestamp: new Date().toISOString(),
  });
}

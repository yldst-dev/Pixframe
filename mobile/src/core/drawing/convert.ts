import { resolveExportFormat } from '../export/format';
import { exportRenderedCanvas } from '../export/rendered-export';
import { ExportMimeType } from '../export/types';

interface ConvertOption {
  type: ExportMimeType;
  quality: number;
}

export default async function convert(canvas: HTMLCanvasElement, options: ConvertOption): Promise<Blob> {
  const format = resolveExportFormat(options.type === 'image/jpeg');
  const result = await exportRenderedCanvas(canvas, {
    format,
    quality: options.quality,
  });
  return result.blob;
}

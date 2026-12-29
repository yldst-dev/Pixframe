import { ExportFormat } from './types';

export const resolveExportFormat = (exportToJpeg: boolean): ExportFormat => {
  const useJpeg = exportToJpeg;
  return {
    extension: useJpeg ? 'jpg' : 'png',
    mimeType: useJpeg ? 'image/jpeg' : 'image/png',
    useJpeg,
  };
};

export const resolveJpegQuality = (value: number): number => {
  if (!Number.isFinite(value)) {
    return 0.95;
  }

  const normalized = value > 1 ? value / 100 : value;
  return Math.min(1, Math.max(0.1, normalized));
};

const stripControlChars = (value: string): string =>
  Array.from(value)
    .filter((char) => char.charCodeAt(0) >= 0x20 && char.charCodeAt(0) !== 0x7f)
    .join('');

export const sanitizeFileNameSegment = (value: string, fallback = 'photo'): string => {
  const leaf = value.split(/[\\/]/).pop() ?? '';
  const cleaned = stripControlChars(leaf)
    .replace(/[<>:"|?*]/g, '_')
    .replace(/^\.+/, '')
    .trim();
  return cleaned || fallback;
};

export const buildThemedFileName = (originalName: string, themeName: string, extension: string): string => {
  const safeOriginal = sanitizeFileNameSegment(originalName, 'photo');
  const baseFileName = safeOriginal.replace(/\.[^/.]+$/, '') || 'photo';
  const safeTheme = sanitizeFileNameSegment(themeName, 'frame');
  const safeExtension = sanitizeFileNameSegment(extension, 'jpg').replace(/^\.+/, '');
  return `${baseFileName}_${safeTheme}.${safeExtension}`;
};

import Photo from '../photo';
import download from '../file-system/download';
import { Store } from '../../store';
import { ThemeFunc } from '../drawing/theme';
import { ThemeOption, ThemeOptionInput } from '../../pages/theme/types/theme-option';
import { exportPhotosSequentially } from './sequential-photo-export';
import { resolveThemeOptions } from './theme-options';
import { DEFAULT_MAX_PART_BYTES, IndexedPartFile, RangeProgress, writeZipParts } from './zip-parts';
import { ZipWriter } from './zip';

export interface DownloadAllProgress {
  current: number;
  total: number;
  currentFileName: string;
}

export interface DownloadAllOptions {
  photos: Photo[];
  store: Store;
  theme: { name: string; func: ThemeFunc; options: ThemeOption[] };
  themeOptionOverrides: ThemeOptionInput;
  signal?: AbortSignal;
  onProgress?: (progress: DownloadAllProgress) => void;
  maxPartBytes?: number;
}

export interface DownloadAllResult {
  exportedCount: number;
  failed: { name: string; message: string }[];
  partCount: number;
  cancelled: boolean;
}

const pause = (ms: number): Promise<void> => new Promise((resolve) => setTimeout(resolve, ms));

export const downloadAllPhotos = async (options: DownloadAllOptions): Promise<DownloadAllResult> => {
  const { photos, store, theme, themeOptionOverrides, signal, onProgress, maxPartBytes = DEFAULT_MAX_PART_BYTES } = options;

  if (photos.length === 0) {
    return { exportedCount: 0, failed: [], partCount: 0, cancelled: false };
  }

  const themeOptions = resolveThemeOptions(theme.options, themeOptionOverrides);
  const themeSlug = theme.name.replace(/\s+/g, '_').toLowerCase();
  const failedByIndex = new Map<number, { name: string; message: string }>();

  async function* renderRange(start: number, end: number, progress: RangeProgress): AsyncGenerator<IndexedPartFile> {
    let yieldedCount = 0;
    let failedCount = 0;

    try {
      for await (const file of exportPhotosSequentially({
        onError: (photo, error) => {
          failedByIndex.set(start + yieldedCount + failedCount, { name: photo.file.name, message: error instanceof Error ? error.message : 'Unknown error' });
          failedCount += 1;
        },
        onProgress: (exportProgress) => {
          onProgress?.({ current: progress.offset + exportProgress.current, total: progress.total, currentFileName: exportProgress.currentFileName });
        },
        photos: photos.slice(start, end),
        signal,
        store,
        themeFunc: theme.func,
        themeName: theme.name,
        themeOptions,
      })) {
        yieldedCount += 1;
        yield { file, photoIndex: start + yieldedCount + failedCount - 1 };
      }
    } catch (error) {
      if (failedCount < end - start) {
        throw error;
      }
    }
  }

  const result = await writeZipParts({
    total: photos.length,
    maxPartBytes,
    renderRange,
    createZip: () => new ZipWriter(),
    pause,
    signal,
    savePart: async ({ blob, partNumber, partCount, exportedTotal }) => {
      const baseName = `exif_frames_${themeSlug}_${exportedTotal}photos`;
      await download(partCount === 1 ? `${baseName}.zip` : `${baseName}_part${partNumber}of${partCount}.zip`, blob);
    },
  });

  const failed = [...failedByIndex.entries()].sort(([a], [b]) => a - b).map(([, failure]) => failure);

  if (!result.cancelled && result.exportedCount === 0 && failed.length > 0) {
    throw new Error(`Failed to export any of ${photos.length} photo(s)`);
  }

  return { exportedCount: result.exportedCount, failed, partCount: result.partCount, cancelled: result.cancelled };
};

import Photo from '../photo';
import render from '../drawing/render';
import free from '../drawing/free';
import { Store } from '../../store';
import { ThemeFunc } from '../drawing/theme';
import { ThemeOptionInput } from '../../pages/theme/types/theme-option';
import { buildThemedFileName, resolveExportFormat } from './format';
import { EncodedExportFile, ExportProgress } from './types';
import { exportRenderedCanvas } from './rendered-export';

interface SequentialPhotoExportOptions {
  onError?: (photo: Photo, error: unknown) => void;
  onProgress?: (progress: ExportProgress) => void;
  photos: Photo[];
  signal?: AbortSignal;
  store: Store;
  themeFunc: ThemeFunc;
  themeName: string;
  themeOptions: ThemeOptionInput;
}

export async function* exportPhotosSequentially(options: SequentialPhotoExportOptions): AsyncGenerator<EncodedExportFile> {
  const { onError, onProgress, photos, signal, store, themeFunc, themeName, themeOptions } = options;
  const exportFormat = resolveExportFormat(store.exportToJpeg);
  const normalizedThemeName = themeName.replace(/\s+/g, '_').toLowerCase();
  let failedCount = 0;

  for (let index = 0; index < photos.length; index += 1) {
    if (signal?.aborted) {
      return;
    }

    const photo = photos[index];

    onProgress?.({
      current: index + 1,
      currentFileName: photo.file.name,
      failedCount,
      total: photos.length,
    });

    let canvas: HTMLCanvasElement | null = null;
    let encoded: EncodedExportFile;

    try {
      canvas = await render(themeFunc, photo, themeOptions, store);
      const result = await exportRenderedCanvas(canvas, {
        fallbackMetadata: photo.metadata,
        format: exportFormat,
        maintainExif: store.maintainExif,
        quality: store.quality,
        sourceFile: photo.file,
      });
      encoded = {
        blob: result.blob,
        filename: buildThemedFileName(photo.file.name, normalizedThemeName, result.format.extension),
        mimeType: result.format.mimeType,
      };
    } catch (error) {
      if (!onError) {
        throw error;
      }

      failedCount += 1;
      console.error(`Failed to export photo: ${photo.file.name} (theme: ${themeName})`, error);
      onError(photo, error);
      continue;
    } finally {
      if (canvas) {
        free(canvas);
      }
    }

    yield encoded;
  }

  if (photos.length > 0 && !signal?.aborted) {
    onProgress?.({
      current: photos.length,
      currentFileName: photos[photos.length - 1].file.name,
      failedCount,
      total: photos.length,
    });

    if (failedCount === photos.length) {
      throw new Error(`Failed to export any of ${photos.length} photo(s)`);
    }
  }
}

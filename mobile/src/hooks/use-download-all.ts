import { useCallback, useEffect, useRef, useState } from 'react';
import { Capacitor } from '@capacitor/core';
import { useTranslation } from 'react-i18next';
import { downloadAllPhotos, type DownloadAllProgress } from '../core/export/download-all';
import { resolveThemeOptions } from '../core/export/theme-options';
import { exportPhotosSequentially } from '../core/export/sequential-photo-export';
import downloadFile from '../core/file-system/download';
import { showToast, summarizeNames, truncateFileName } from '../core/toast';
import { getRenderStore } from '../components/settings/use-export-preview';
import { usePhotoStore } from '../stores/photo-store';
import { useSettingsStore } from '../stores/settings-store';
import themes, { useThemeStore } from '../themes';

interface DownloadOutcome {
  exportedCount: number;
  failedNames: string[];
  partCount: number;
  cancelled: boolean;
}

export const useDownloadAll = () => {
  const { t } = useTranslation();
  const [progress, setProgress] = useState<DownloadAllProgress | null>(null);
  const [isCancelling, setIsCancelling] = useState(false);
  const abortControllerRef = useRef<AbortController | null>(null);
  const isRunningRef = useRef(false);

  useEffect(() => () => abortControllerRef.current?.abort(), []);

  const cancel = useCallback(() => {
    setIsCancelling(true);
    abortControllerRef.current?.abort();
  }, []);

  const start = useCallback(async () => {
    if (isRunningRef.current) return;

    const { photos } = usePhotoStore.getState();
    const themeName = useSettingsStore.getState().selectedThemeName;
    if (!themeName || photos.length === 0) return;

    isRunningRef.current = true;
    const controller = new AbortController();
    abortControllerRef.current = controller;
    setIsCancelling(false);
    setProgress({ current: 0, total: photos.length, currentFileName: '' });

    try {
      const theme = themes.find((candidate) => candidate.name === themeName);
      if (!theme) {
        throw new Error(`Theme "${themeName}" not found`);
      }

      const store = getRenderStore();
      const themeOptionOverrides = useThemeStore.getState().option;
      let outcome: DownloadOutcome;

      if (Capacitor.isNativePlatform()) {
        const failedNames: string[] = [];
        let savedCount = 0;
        const themeOptions = resolveThemeOptions(theme.options, themeOptionOverrides);
        for await (const file of exportPhotosSequentially({
          onError: (photo) => {
            failedNames.push(photo.file.name);
          },
          onProgress: setProgress,
          photos,
          signal: controller.signal,
          store,
          themeFunc: theme.func,
          themeName: theme.name,
          themeOptions,
        })) {
          try {
            await downloadFile(file.filename, file.blob);
            savedCount += 1;
          } catch (error) {
            failedNames.push(file.filename);
            console.error(`Failed to save file: ${file.filename}`, error instanceof Error ? error.message : 'Unknown error');
          }
        }
        if (savedCount === 0 && failedNames.length > 0 && !controller.signal.aborted) {
          throw new Error(`Failed to save any of ${photos.length} photo(s)`);
        }
        outcome = { exportedCount: savedCount, failedNames, partCount: 0, cancelled: controller.signal.aborted && savedCount + failedNames.length < photos.length };
      } else {
        const result = await downloadAllPhotos({ photos, store, theme, themeOptionOverrides, signal: controller.signal, onProgress: setProgress });
        outcome = { exportedCount: result.exportedCount, failedNames: result.failed.map((failure) => failure.name), partCount: result.partCount, cancelled: result.cancelled };
      }

      if (outcome.cancelled) {
        showToast(t('toast.download-cancelled', 'Download cancelled.'));
      } else {
        const lines = [t('toast.download-complete', 'Download complete. {{count}} exported.', { count: outcome.exportedCount })];
        if (outcome.partCount > 1) {
          lines.push(t('toast.download-parts', 'Saved as {{count}} ZIP files.', { count: outcome.partCount }));
        }
        if (outcome.failedNames.length > 0) {
          lines.push(
            t('toast.download-failed-files', '{{count}} failed: {{names}}', {
              count: outcome.failedNames.length,
              names: summarizeNames(outcome.failedNames.map(truncateFileName), (count) => t('toast.and-more', 'and {{count}} more', { count })),
              interpolation: { escapeValue: false },
            }),
          );
        }
        showToast({ message: lines.join('\n'), durationMs: outcome.failedNames.length > 0 ? 8000 : 5000 });
      }
    } catch (error) {
      console.error(`Download all failed (theme: ${themeName}, photos: ${photos.length})`, error instanceof Error ? error.message : 'Unknown error');
      showToast({ message: t('error.download_failed', 'Download failed. Please try again.'), variant: 'error', durationMs: 6000 });
    } finally {
      abortControllerRef.current = null;
      isRunningRef.current = false;
      setProgress(null);
      setIsCancelling(false);
    }
  }, [t]);

  return { progress, isExporting: progress !== null, isCancelling, start, cancel };
};

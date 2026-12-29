import { useCallback, useEffect, useRef, useState } from 'react';
import { useTranslation } from 'react-i18next';
import { downloadAllPhotos, type DownloadAllProgress } from '../core/export/download-all';
import themes, { useThemeStore } from '../themes';
import { usePhotoStore } from '../stores/photo-store';
import { useSettingsStore } from '../stores/settings-store';
import { showToast, summarizeNames, truncateFileName } from '../stores/toast-store';
import { useUIStore } from '../stores/ui-store';
import type { Store } from '../types';

const getStoreSnapshot = (): Store => ({ ...useUIStore.getState(), ...usePhotoStore.getState(), ...useSettingsStore.getState() });

export const useDownloadAll = () => {
  const { t } = useTranslation();
  const [progress, setProgress] = useState<DownloadAllProgress | null>(null);
  const [isCancelling, setIsCancelling] = useState(false);
  const abortControllerRef = useRef<AbortController | null>(null);
  const isExportingRef = useRef(false);

  useEffect(() => () => abortControllerRef.current?.abort(), []);

  const cancel = useCallback(() => {
    setIsCancelling(true);
    abortControllerRef.current?.abort();
  }, []);

  const start = useCallback(
    async (onStart?: () => void) => {
      if (isExportingRef.current) return;

      const { photos } = usePhotoStore.getState();
      const themeName = useSettingsStore.getState().selectedThemeName;
      if (!themeName || photos.length === 0) return;

      isExportingRef.current = true;
      const controller = new AbortController();
      abortControllerRef.current = controller;
      onStart?.();
      setIsCancelling(false);
      setProgress({ current: 0, total: photos.length, currentFileName: '' });

      try {
        const theme = themes.find((candidate) => candidate.name === themeName);
        if (!theme) {
          throw new Error(`Theme "${themeName}" not found`);
        }

        const result = await downloadAllPhotos({
          photos,
          store: getStoreSnapshot(),
          theme,
          themeOptionOverrides: useThemeStore.getState().option,
          signal: controller.signal,
          onProgress: setProgress,
        });

        if (result.cancelled) {
          showToast({ message: t('toast.download-cancelled', 'Download cancelled.') });
          return;
        }

        const lines = [t('toast.download-complete', 'Download complete. {{count}} exported.', { count: result.exportedCount })];
        if (result.partCount > 1) {
          lines.push(t('toast.download-parts', 'Saved as {{count}} ZIP files.', { count: result.partCount }));
        }
        if (result.failed.length > 0) {
          lines.push(
            t('toast.download-failed-files', '{{count}} failed: {{names}}', {
              count: result.failed.length,
              names: summarizeNames(
                result.failed.map((failure) => truncateFileName(failure.name)),
                (count) => t('toast.and-more', 'and {{count}} more', { count }),
              ),
              interpolation: { escapeValue: false },
            }),
          );
        }
        showToast({ message: lines.join('\n'), durationMs: result.failed.length > 0 ? 8000 : 5000 });
      } catch (error) {
        console.error(`Download all failed (theme: ${themeName}, photos: ${photos.length})`, error instanceof Error ? error.message : 'Unknown error');
        showToast({ message: t('error.download_failed', 'Download failed. Please try again.'), variant: 'error', durationMs: 6000 });
      } finally {
        abortControllerRef.current = null;
        isExportingRef.current = false;
        setProgress(null);
        setIsCancelling(false);
      }
    },
    [t],
  );

  return { progress, isCancelling, isExporting: progress !== null, start, cancel };
};

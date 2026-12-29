import { useCallback, useEffect, useRef, useState } from 'react';
import Photo from '../../core/photo';
import free from '../../core/drawing/free';
import render from '../../core/drawing/render';
import { createObjectUrl, revokeObjectUrl } from '../../core/export/blob';
import { canvasToBlob } from '../../core/export/encode';
import { resolveExportFormat, resolveJpegQuality } from '../../core/export/format';
import { resolveThemeOptions } from '../../core/export/theme-options';
import { usePhotoStore } from '../../stores/photo-store';
import { useSettingsStore } from '../../stores/settings-store';
import { useUIStore } from '../../stores/ui-store';
import themes, { useThemeStore } from '../../themes';
import { Store } from '../../types';

export interface ExportPreview {
  key: string;
  photoId: string;
  url: string;
  width: number;
  height: number;
}

export type PreviewStatus = 'idle' | 'generating' | 'ready' | 'error';

const CACHE_LIMIT = 12;
const SETTINGS_DEBOUNCE_MS = 250;

export const getRenderStore = (): Store => ({ ...useUIStore.getState(), ...usePhotoStore.getState(), ...useSettingsStore.getState() });

export const useExportPreview = (photo: Photo | null) => {
  const settings = useSettingsStore();
  const themeOptions = useThemeStore((state) => state.option);
  const [preview, setPreview] = useState<ExportPreview | null>(null);
  const [status, setStatus] = useState<PreviewStatus>('idle');
  const [retryCount, setRetryCount] = useState(0);
  const cacheRef = useRef(new Map<string, ExportPreview>());
  const generationRef = useRef(0);
  const lastPhotoIdRef = useRef<string | null>(null);

  const theme = themes.find((candidate) => candidate.name === settings.selectedThemeName);
  const resolvedOptions = theme ? resolveThemeOptions(theme.options, themeOptions) : null;

  const settingsSignature = JSON.stringify([
    settings.themeDarkMode,
    settings.fixWatermark && settings.watermark ? settings.watermark : '',
    settings.enableFixImageWidth ? settings.fixImageWidth : 0,
    settings.disableExposureMeter,
    settings.ratio,
    settings.ratio === 'free' ? false : settings.notCroppedMode,
    settings.showCameraMaker,
    settings.showCameraModel,
    settings.showLensModel,
    settings.overrideCameraMaker,
    settings.overrideCameraModel,
    settings.overrideLensModel,
    settings.focalLengthRatioMode ? settings.focalLengthRatio : settings.focalLength35mmMode,
    settings.focalLengthRatioMode,
    settings.dateNotation,
    settings.exportToJpeg,
    settings.exportToJpeg ? settings.quality : 0,
    settings.overrideMetadataIndex,
    settings.overridableMetadata,
  ]);

  const key = photo && theme && resolvedOptions ? JSON.stringify([photo.id, theme.name, Array.from(resolvedOptions.entries()), settingsSignature]) : '';

  const inputsRef = useRef({ photo, theme, resolvedOptions });

  useEffect(() => {
    inputsRef.current = { photo, theme, resolvedOptions };
  });

  useEffect(() => {
    const generationId = generationRef.current + 1;
    generationRef.current = generationId;
    const { photo, theme, resolvedOptions } = inputsRef.current;

    if (!photo || !theme || !resolvedOptions) {
      lastPhotoIdRef.current = null;
      setPreview(null);
      setStatus('idle');
      return;
    }

    const cache = cacheRef.current;
    const cached = cache.get(key);
    if (cached) {
      cache.delete(key);
      cache.set(key, cached);
      lastPhotoIdRef.current = photo.id;
      setPreview(cached);
      setStatus('ready');
      return;
    }

    const remember = (entry: ExportPreview) => {
      const existing = cache.get(entry.key);
      if (existing) {
        revokeObjectUrl(existing.url);
        cache.delete(entry.key);
      }
      cache.set(entry.key, entry);
      while (cache.size > CACHE_LIMIT) {
        const oldestKey = cache.keys().next().value;
        if (oldestKey === undefined) break;
        revokeObjectUrl(cache.get(oldestKey)?.url);
        cache.delete(oldestKey);
      }
    };

    const generate = async () => {
      try {
        const store = getRenderStore();
        const canvas = await render(theme.func, photo, resolvedOptions, store);
        try {
          if (!canvas || canvas.width === 0 || canvas.height === 0) {
            throw new Error('Generated canvas is invalid');
          }
          const { width, height } = canvas;
          const format = resolveExportFormat(store.exportToJpeg);
          const blob = await canvasToBlob(canvas, format.mimeType, format.useJpeg ? resolveJpegQuality(store.quality) : undefined);
          if (generationRef.current !== generationId) return;
          const entry: ExportPreview = { key, photoId: photo.id, url: createObjectUrl(blob), width, height };
          remember(entry);
          setPreview(entry);
          setStatus('ready');
        } finally {
          free(canvas);
        }
      } catch (error) {
        if (generationRef.current !== generationId) return;
        console.error(`Failed to generate export preview (${photo.file.name}, ${theme.name}):`, error);
        setStatus('error');
      }
    };

    const delay = lastPhotoIdRef.current === photo.id ? SETTINGS_DEBOUNCE_MS : 0;
    lastPhotoIdRef.current = photo.id;
    setStatus('generating');
    const timer = setTimeout(() => void generate(), delay);
    return () => clearTimeout(timer);
  }, [key, retryCount]);

  useEffect(() => {
    const cache = cacheRef.current;
    return () => {
      generationRef.current += 1;
      cache.forEach((entry) => revokeObjectUrl(entry.url));
      cache.clear();
    };
  }, []);

  const retry = useCallback(() => setRetryCount((count) => count + 1), []);

  return { preview: photo && preview && preview.photoId === photo.id ? preview : null, status, retry };
};

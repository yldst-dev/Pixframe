import React, { useEffect, useRef, useState } from 'react';
import { Capacitor } from '@capacitor/core';
import { useTranslation } from 'react-i18next';
import { IoChevronBack, IoChevronForward, IoDownloadOutline, IoEyeOutline, IoImageOutline, IoTrashOutline } from 'react-icons/io5';
import Photo from '../../core/photo';
import free from '../../core/drawing/free';
import render from '../../core/drawing/render';
import { createObjectUrl, revokeObjectUrl } from '../../core/export/blob';
import { buildThemedFileName, resolveExportFormat } from '../../core/export/format';
import { exportRenderedCanvas } from '../../core/export/rendered-export';
import { resolveThemeOptions } from '../../core/export/theme-options';
import download from '../../core/file-system/download';
import { showToast } from '../../core/toast';
import { useUIStore } from '../../stores/ui-store';
import themes, { useThemeStore } from '../../themes';
import Button from '../ui/button';
import IconButton from '../ui/icon-button';
import PfLoader from '../ui/pf-loader';
import { getRenderStore, useExportPreview } from './use-export-preview';

interface ImagePreviewProps {
  selectedPhoto: Photo | null;
  onDelete: () => void;
  photoIndex?: number;
  photoCount?: number;
  onPrevious?: () => void;
  onNext?: () => void;
}

const formatBytes = (bytes: number): string => {
  if (bytes < 1024) return `${bytes} B`;
  const units = ['KB', 'MB', 'GB'];
  let value = bytes / 1024;
  let unitIndex = 0;
  while (value >= 1024 && unitIndex < units.length - 1) {
    value /= 1024;
    unitIndex += 1;
  }
  return `${value.toFixed(value >= 100 ? 0 : 1)} ${units[unitIndex]}`;
};

const InfoItem: React.FC<{ label: string; value: string }> = ({ label, value }) => (
  <div className="min-w-0">
    <dt className="truncate text-[12px] leading-4 text-muted-foreground">{label}</dt>
    <dd className="truncate text-[13px] leading-5 tabular-nums text-foreground">{value}</dd>
  </div>
);

const ImagePreview: React.FC<ImagePreviewProps> = ({ selectedPhoto, onDelete, photoIndex, photoCount, onPrevious, onNext }) => {
  const { t } = useTranslation();
  const setSettingsTab = useUIStore((state) => state.setSettingsTab);
  const { preview, status, retry } = useExportPreview(selectedPhoto);
  const [isComparing, setIsComparing] = useState(false);
  const [originalUrl, setOriginalUrl] = useState<string | null>(null);
  const [isDownloading, setIsDownloading] = useState(false);
  const isDownloadingRef = useRef(false);

  useEffect(() => {
    setIsComparing(false);
  }, [selectedPhoto]);

  useEffect(() => {
    if (!isComparing || !selectedPhoto) {
      setOriginalUrl(null);
      return;
    }
    const url = createObjectUrl(selectedPhoto.file);
    setOriginalUrl(url);
    return () => revokeObjectUrl(url);
  }, [isComparing, selectedPhoto]);

  if (!selectedPhoto) {
    return (
      <div className="flex h-full flex-col items-center justify-center gap-3 bg-muted p-6 text-center">
        <IoImageOutline size={32} aria-hidden="true" className="text-muted-foreground" />
        <div>
          <h3 className="text-[14px] leading-5 font-semibold text-foreground">{t('preview.no-selection', 'No image selected')}</h3>
          <p className="text-[13px] leading-5 text-muted-foreground">{t('preview.select-instruction', 'Select an image from the list to see the export preview')}</p>
        </div>
      </div>
    );
  }

  const photo = selectedPhoto;
  const isGenerating = status === 'generating';
  const isError = status === 'error';
  const showsOriginal = isComparing && originalUrl !== null;
  const shown = showsOriginal ? { url: originalUrl, width: photo.width, height: photo.height } : preview;
  const isStale = !showsOriginal && (isGenerating || isError);
  const canNavigate = photoCount !== undefined && photoCount > 1 && photoIndex !== undefined && photoIndex >= 0;
  const cameraText = [photo.metadata.make, photo.metadata.model].filter(Boolean).join(' ');
  const exifSummary = [cameraText, photo.metadata.focalLengthIn35mm || photo.metadata.focalLength, photo.metadata.fNumber, photo.metadata.exposureTime, photo.metadata.iso]
    .filter(Boolean)
    .join(' · ');

  const handleDownload = async () => {
    if (isDownloadingRef.current) return;
    isDownloadingRef.current = true;
    setIsDownloading(true);
    try {
      const store = getRenderStore();
      const theme = themes.find((candidate) => candidate.name === store.selectedThemeName);
      if (!theme) {
        throw new Error(`Theme "${store.selectedThemeName}" not found`);
      }
      const canvas = await render(theme.func, photo, resolveThemeOptions(theme.options, useThemeStore.getState().option), store);
      try {
        const result = await exportRenderedCanvas(canvas, {
          fallbackMetadata: photo.metadata,
          format: resolveExportFormat(store.exportToJpeg),
          maintainExif: store.maintainExif,
          quality: store.quality,
          sourceFile: photo.file,
        });
        const filename = buildThemedFileName(photo.file.name, theme.name.replace(/\s+/g, '_').toLowerCase(), result.format.extension);
        await download(filename, result.blob);
        showToast(Capacitor.isNativePlatform() ? t('root.successfully-downloaded-in-gallery', 'Successfully downloaded to gallery') : t('preview.downloaded', 'Downloaded {{name}}', { name: filename }));
      } finally {
        free(canvas);
      }
    } catch (error) {
      console.error(`Failed to download photo: ${photo.file.name}`, error);
      showToast({ message: t('error.download_failed', 'Download failed. Please try again.'), variant: 'error' });
    } finally {
      isDownloadingRef.current = false;
      setIsDownloading(false);
    }
  };

  const startCompare = (event: React.PointerEvent<HTMLButtonElement>) => {
    event.currentTarget.setPointerCapture(event.pointerId);
    setIsComparing(true);
  };

  const stopCompare = () => setIsComparing(false);

  const handleCompareKeyDown = (event: React.KeyboardEvent<HTMLButtonElement>) => {
    if ((event.key === ' ' || event.key === 'Enter') && !event.repeat) {
      event.preventDefault();
      setIsComparing(true);
    }
  };

  const handleCompareKeyUp = (event: React.KeyboardEvent<HTMLButtonElement>) => {
    if (event.key === ' ' || event.key === 'Enter') {
      event.preventDefault();
      setIsComparing(false);
    }
  };

  return (
    <div className="flex h-full min-h-0 flex-col bg-muted">
      <div className="flex shrink-0 items-center justify-between gap-2 border-b border-border bg-background py-1 pl-3 pr-2">
        <div className="flex min-w-0 flex-1 items-center gap-1.5">
          {canNavigate && (
            <div className="flex shrink-0 items-center">
              <IconButton variant="ghost" size="sm" disabled={photoIndex === 0} aria-label={t('preview.previous-photo', 'Previous photo')} onClick={onPrevious}>
                <IoChevronBack size={18} aria-hidden="true" />
              </IconButton>
              <span className="text-xs tabular-nums text-muted-foreground">
                {photoIndex + 1}/{photoCount}
              </span>
              <IconButton variant="ghost" size="sm" disabled={photoIndex >= photoCount - 1} aria-label={t('preview.next-photo', 'Next photo')} onClick={onNext}>
                <IoChevronForward size={18} aria-hidden="true" />
              </IconButton>
            </div>
          )}
          <div className="min-w-0 flex-1">
            <p className="truncate text-[13px] leading-5 font-semibold text-foreground">{photo.file.name}</p>
            <p className="text-[12px] leading-4 tabular-nums text-muted-foreground">
              {photo.width}×{photo.height}
            </p>
          </div>
        </div>
        <div className="flex shrink-0 items-center gap-1">
          <IconButton
            variant={isComparing ? 'primary' : 'outline'}
            aria-label={t('preview.compare', 'Hold to show original')}
            aria-pressed={isComparing}
            onPointerDown={startCompare}
            onPointerUp={stopCompare}
            onPointerCancel={stopCompare}
            onLostPointerCapture={stopCompare}
            onKeyDown={handleCompareKeyDown}
            onKeyUp={handleCompareKeyUp}
            onBlur={stopCompare}
            onContextMenu={(event) => event.preventDefault()}
            className="touch-none select-none"
          >
            <IoEyeOutline size={18} aria-hidden="true" />
          </IconButton>
          <IconButton variant="primary" aria-label={t('preview.download-single', 'Download this photo')} onClick={handleDownload} disabled={isGenerating || isDownloading} aria-busy={isDownloading}>
            {isDownloading ? <PfLoader className="h-4 w-4" /> : <IoDownloadOutline size={18} aria-hidden="true" />}
          </IconButton>
          <IconButton variant="outline" aria-label={t('preview.delete', 'Delete photo')} onClick={onDelete}>
            <span className="text-destructive">
              <IoTrashOutline size={18} aria-hidden="true" />
            </span>
          </IconButton>
        </div>
      </div>

      <div className="relative min-h-0 flex-1">
        <div className="absolute inset-0 flex items-center justify-center p-3">
          {shown ? (
            <img
              src={shown.url}
              alt={t('preview.image-alt', 'Export preview of {{name}}', { name: photo.file.name })}
              decoding="async"
              draggable={false}
              className={`block max-h-full max-w-full flex-none object-contain outline outline-1 outline-border transition-opacity duration-150 ease-out ${isStale ? 'opacity-40' : ''}`}
            />
          ) : (
            <div className="w-full max-w-xs border border-border bg-background" style={{ aspectRatio: `${photo.width} / ${photo.height}` }} />
          )}
        </div>

        {showsOriginal && <span className="pointer-events-none absolute left-3 top-3 bg-foreground px-2 py-1 text-[11px] leading-4 font-semibold uppercase tracking-[0.08em] text-background">{t('preview.original-badge', 'Original')}</span>}

        {isGenerating && !showsOriginal && (
          <div role="status" className="pointer-events-none absolute inset-0 flex items-center justify-center">
            <div className="flex flex-col items-center gap-3 border border-border bg-background px-5 py-4 text-foreground">
              <PfLoader />
              <span className="text-[13px] leading-5">{t('preview.generating', 'Generating preview...')}</span>
            </div>
          </div>
        )}

        {isError && !showsOriginal && (
          <div role="alert" className="pointer-events-none absolute inset-0 flex items-center justify-center p-4">
            <div className="pointer-events-auto flex max-w-xs flex-col items-center gap-3 border border-border bg-background px-5 py-4 text-center">
              <div>
                <p className="text-[14px] leading-5 font-semibold text-foreground">{t('preview.generation-error', 'Preview generation failed')}</p>
                <p className="text-[12px] leading-4 text-muted-foreground">{t('preview.generation-error-hint', 'Check the settings and try again.')}</p>
              </div>
              <Button variant="primary" size="sm" onClick={retry}>
                {t('preview.retry', 'Try again')}
              </Button>
            </div>
          </div>
        )}
      </div>

      <div className="shrink-0 border-t border-border bg-background px-4 py-2">
        <dl className="grid grid-cols-3 gap-x-4">
          <InfoItem label={t('preview.original-size', 'Original size')} value={`${photo.width}×${photo.height}`} />
          <InfoItem label={t('preview.output-size', 'Output size')} value={status === 'ready' && preview ? `${preview.width}×${preview.height}` : '—'} />
          <InfoItem label={t('preview.original-file-size', 'Original file size')} value={formatBytes(photo.file.size)} />
        </dl>
        <div className="mt-1.5 flex items-center justify-between gap-2 border-t border-border pt-1.5 text-xs leading-4">
          {exifSummary ? (
            <p className="min-w-0 flex-1 truncate tabular-nums text-muted-foreground">{exifSummary}</p>
          ) : (
            <>
              <span className="text-muted-foreground">{t('preview.exif-empty', 'No EXIF data')}</span>
              <button
                type="button"
                onClick={() => setSettingsTab('display')}
                className="shrink-0 font-semibold text-foreground underline underline-offset-2 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring"
              >
                {t('preview.exif-edit', 'Edit info')}
              </button>
            </>
          )}
        </div>
      </div>
    </div>
  );
};

export default ImagePreview;

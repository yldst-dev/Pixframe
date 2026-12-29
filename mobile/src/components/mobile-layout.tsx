import { useCallback, useEffect, useRef, useState } from 'react';
import { useTranslation } from 'react-i18next';
import { IoFolderOpenOutline, IoImagesOutline } from 'react-icons/io5';
import DownloadIcon from '../icons/download.icon';
import SettingsIcon from '../icons/settings.icon';
import { showToast } from '../core/toast';
import { useDownloadAll } from '../hooks/use-download-all';
import { useIntakeFeedback } from '../hooks/use-intake-feedback';
import { usePhotoIntake } from '../hooks/use-photo-intake';
import Loading from '../pages/convert/components/loading';
import { usePhotoStore } from '../stores/photo-store';
import { useUIStore } from '../stores/ui-store';
import { openFileBrowser, openPhotoLibrary } from '../utils/image-file-picker';
import { shouldUseNativePicker } from '../utils/native-image-picker';
import AddPhotoModal from './add-photo-modal';
import ExportProgressDialog from './export-progress-dialog';
import PhotoStrip from './photo-strip';
import SettingsPanel from './settings-panel';
import ImagePreview from './settings/image-preview';
import DownloadSettingsModal from './settings/download-settings-modal';
import ThemeStrip from './theme-strip';
import Button from './ui/button';
import ConfirmDialog from './ui/confirm-dialog';
import IconButton from './ui/icon-button';

const MobileLayout = () => {
  const { t } = useTranslation();
  const photos = usePhotoStore((state) => state.photos);
  const queuedCount = usePhotoStore((state) => state.queuedFiles.length);
  const clearAllPhotos = usePhotoStore((state) => state.clearAllPhotos);
  const settingsTabRequestId = useUIStore((state) => state.settingsTabRequestId);
  const [selectedId, setSelectedId] = useState<string | null>(null);
  const [isSettingsOpen, setIsSettingsOpen] = useState(false);
  const [isSummaryOpen, setIsSummaryOpen] = useState(false);
  const [isClearConfirmOpen, setIsClearConfirmOpen] = useState(false);
  const [isAddSheetOpen, setIsAddSheetOpen] = useState(false);
  const lastSelectedIndexRef = useRef(0);
  const selectedIdRef = useRef<string | null>(null);
  const previousSettingsTabRequestIdRef = useRef(settingsTabRequestId);
  const downloadButtonRef = useRef<HTMLButtonElement>(null);
  const wasExportingRef = useRef(false);
  const { progress, isExporting, isCancelling, start: startDownloadAll, cancel: cancelDownloadAll } = useDownloadAll();

  useIntakeFeedback();

  const handleManualPhotosAdded = useCallback((startIndex: number, addedCount: number) => {
    if (addedCount > 0) setSelectedId(usePhotoStore.getState().photos[startIndex]?.id ?? null);
  }, []);

  const { addFiles } = usePhotoIntake({ onManualPhotosAdded: handleManualPhotosAdded });

  const foundIndex = selectedId ? photos.findIndex((photo) => photo.id === selectedId) : -1;
  const selectedIndex = foundIndex !== -1 ? foundIndex : photos.length > 0 ? Math.min(lastSelectedIndexRef.current, photos.length - 1) : -1;
  const selectedPhoto = selectedIndex !== -1 ? photos[selectedIndex] : null;
  const effectiveSelectedId = selectedPhoto?.id ?? null;
  const canDownloadAll = photos.length > 0 && !isExporting;
  const hasNativePicker = shouldUseNativePicker();

  useEffect(() => {
    selectedIdRef.current = effectiveSelectedId;
    lastSelectedIndexRef.current = Math.max(0, selectedIndex);
    if (effectiveSelectedId !== selectedId) setSelectedId(effectiveSelectedId);
  }, [effectiveSelectedId, selectedId, selectedIndex]);

  useEffect(() => {
    if (previousSettingsTabRequestIdRef.current === settingsTabRequestId) return;
    previousSettingsTabRequestIdRef.current = settingsTabRequestId;
    setIsSettingsOpen(true);
  }, [settingsTabRequestId]);

  useEffect(() => {
    if (wasExportingRef.current && !isExporting) downloadButtonRef.current?.focus();
    wasExportingRef.current = isExporting;
  }, [isExporting]);

  const selectRelative = useCallback((delta: number) => {
    const currentPhotos = usePhotoStore.getState().photos;
    if (currentPhotos.length === 0) return;
    const currentIndex = currentPhotos.findIndex((photo) => photo.id === selectedIdRef.current);
    const nextIndex = currentIndex === -1 ? 0 : Math.min(currentPhotos.length - 1, Math.max(0, currentIndex + delta));
    setSelectedId(currentPhotos[nextIndex].id);
  }, []);

  const deletePhoto = useCallback((id: string) => {
    const { photos: currentPhotos, removePhoto } = usePhotoStore.getState();
    const index = currentPhotos.findIndex((photo) => photo.id === id);
    if (index === -1) return;
    if (id === selectedIdRef.current) {
      setSelectedId((currentPhotos[index + 1] ?? currentPhotos[index - 1])?.id ?? null);
    }
    removePhoto(index);
  }, []);

  const handlePickerFailure = useCallback(
    (error: unknown) => {
      console.error('Failed to open the photo picker', error instanceof Error ? error.message : 'Unknown error');
      showToast({ message: t('toast.picker-failed', 'Could not open the photo picker.'), variant: 'error' });
    },
    [t],
  );

  const handlePhotoLibrary = useCallback(() => {
    void openPhotoLibrary()
      .then((files) => {
        if (files.length > 0) void addFiles(files);
      })
      .catch(handlePickerFailure);
  }, [addFiles, handlePickerFailure]);

  const handleFileBrowser = useCallback(() => {
    void openFileBrowser()
      .then((files) => {
        if (files.length > 0) void addFiles(files);
      })
      .catch(handlePickerFailure);
  }, [addFiles, handlePickerFailure]);

  const requestAddPhotos = hasNativePicker ? () => setIsAddSheetOpen(true) : handleFileBrowser;

  const handleConfirmClear = () => {
    setIsClearConfirmOpen(false);
    setSelectedId(null);
    clearAllPhotos();
  };

  const handleConfirmDownload = () => {
    setIsSummaryOpen(false);
    void startDownloadAll();
  };

  return (
    <div className="fixed inset-0 flex flex-col overflow-hidden bg-background pb-[env(safe-area-inset-bottom)] pl-[env(safe-area-inset-left)] pr-[env(safe-area-inset-right)] pt-[env(safe-area-inset-top)] text-foreground">
      <header className="flex h-14 shrink-0 items-center justify-between border-b border-border bg-background pl-4 pr-2">
        <div className="flex min-w-0 items-center gap-2">
          <img src="/logo.png" alt="" className="h-8 w-8 shrink-0 dark:invert" />
          <h1 className="truncate text-[20px] font-semibold leading-7 tracking-tight">PixFrame</h1>
        </div>
        <div className="flex shrink-0 items-center gap-2">
          <IconButton ref={downloadButtonRef} variant="primary" aria-label={t('toolbar.download-all', 'Download all')} disabled={!canDownloadAll} onClick={() => setIsSummaryOpen(true)}>
            <DownloadIcon size={18} />
          </IconButton>
          <IconButton variant="outline" aria-label={t('toolbar.settings', 'Settings')} aria-haspopup="dialog" onClick={() => setIsSettingsOpen(true)}>
            <SettingsIcon size={18} />
          </IconButton>
        </div>
      </header>

      <main className="flex min-h-0 flex-1 flex-col bg-muted">
        {photos.length === 0 ? (
          <div className="flex min-h-0 flex-1 items-center justify-center overflow-y-auto p-4">
            <div className="flex w-full max-w-sm flex-col items-center gap-6 border border-dashed border-muted-foreground/50 bg-background px-6 py-12 text-center">
              <IoImagesOutline size={36} aria-hidden="true" className="text-muted-foreground" />
              <div className="space-y-2">
                <h2 className="text-[20px] font-semibold leading-7">{t('dropzone.title', 'Add your photos')}</h2>
                <p className="text-[13px] leading-5 text-muted-foreground">{t('mobile.empty.desc', 'Tap the button below to start.')}</p>
              </div>
              <div className="flex w-full flex-col gap-2">
                {hasNativePicker ? (
                  <>
                    <Button variant="primary" size="lg" onClick={handlePhotoLibrary}>
                      <IoImagesOutline size={20} aria-hidden="true" />
                      {t('picker.photo-library', 'Photo Library')}
                    </Button>
                    <Button variant="outline" size="lg" onClick={handleFileBrowser}>
                      <IoFolderOpenOutline size={20} aria-hidden="true" />
                      {t('picker.browse-files', 'Browse Files')}
                    </Button>
                  </>
                ) : (
                  <Button variant="primary" size="lg" onClick={handleFileBrowser}>
                    {t('dropzone.browse', 'Choose files')}
                  </Button>
                )}
              </div>
              <p className="text-xs leading-4 text-muted-foreground">{t('dropzone.formats', 'Supports: JPG, PNG, HEIC, and more')}</p>
            </div>
          </div>
        ) : (
          <div className="min-h-0 flex-1">
            <ImagePreview
              selectedPhoto={selectedPhoto}
              onDelete={() => selectedPhoto && deletePhoto(selectedPhoto.id)}
              photoIndex={selectedIndex}
              photoCount={photos.length}
              onPrevious={() => selectRelative(-1)}
              onNext={() => selectRelative(1)}
            />
          </div>
        )}
      </main>

      {photos.length > 0 && (
        <>
          <ThemeStrip />
          <PhotoStrip photos={photos} selectedPhotoId={effectiveSelectedId} queuedCount={queuedCount} onSelectPhoto={setSelectedId} onRequestAddPhotos={requestAddPhotos} onRequestClear={() => setIsClearConfirmOpen(true)} />
        </>
      )}

      <SettingsPanel isOpen={isSettingsOpen} onClose={() => setIsSettingsOpen(false)} />

      <DownloadSettingsModal
        isOpen={isSummaryOpen}
        onClose={() => setIsSummaryOpen(false)}
        onConfirm={handleConfirmDownload}
        confirmLabel={t('toolbar.download-all', 'Download all')}
        isConfirmDisabled={!canDownloadAll}
        photoCount={photos.length}
      />

      <ExportProgressDialog isOpen={isExporting} progress={progress ?? { current: 0, total: 0, currentFileName: '' }} isCancelling={isCancelling} onCancel={cancelDownloadAll} />

      <ConfirmDialog
        isOpen={isClearConfirmOpen}
        title={t('dialog.clear-all-title', 'Clear all photos')}
        message={t('dialog.clear-all-message', 'Remove all photos from the workspace? ({{count}} in total) This cannot be undone.', { count: photos.length })}
        confirmLabel={t('toolbar.clear-all', 'Clear all')}
        isDestructive
        onConfirm={handleConfirmClear}
        onClose={() => setIsClearConfirmOpen(false)}
      />

      <AddPhotoModal isOpen={isAddSheetOpen} onClose={() => setIsAddSheetOpen(false)} onPhotoLibrary={handlePhotoLibrary} onFileBrowser={handleFileBrowser} />

      <Loading />
    </div>
  );
};

export default MobileLayout;

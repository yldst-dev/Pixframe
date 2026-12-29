import { useCallback, useEffect, useRef, useState } from 'react';
import { useTranslation } from 'react-i18next';
import { IoCloudUploadOutline } from 'react-icons/io5';
import { usePhotoIntake } from '../hooks/use-photo-intake';
import { isEditableTarget, useKeyboardShortcuts } from '../hooks/use-keyboard-shortcuts';
import { useResizablePanel } from '../hooks/use-resizable-panel';
import { usePhotoStore } from '../stores/photo-store';
import { showToast, summarizeNames, truncateFileName } from '../stores/toast-store';
import { useUIStore, type IntakeFailureReason } from '../stores/ui-store';
import Loading from '../pages/convert/components/loading';
import DropZone from './drop-zone';
import ImagePreview from './settings/image-preview';
import PhotoSidebar from './photo-sidebar';
import SettingsPanel from './settings-panel';
import TopToolbar from './top-toolbar';
import ResizeHandle from './ui/resize-handle';
import ShortcutsDialog from './ui/shortcuts-dialog';

const PHOTO_PANEL_OPTIONS = { openKey: 'ui.photoPanelOpen', widthKey: 'ui.photoPanelWidth', defaultWidth: 288, minWidth: 240, maxWidth: 400, side: 'left' } as const;
const SETTINGS_PANEL_OPTIONS = { openKey: 'ui.settingsPanelOpen', widthKey: 'ui.settingsPanelWidth', defaultWidth: 320, minWidth: 280, maxWidth: 480, side: 'right' } as const;
const PHOTO_ACCEPT = 'image/*,.heic,.heif';

const DesktopLayout = () => {
  const { t } = useTranslation();
  const photos = usePhotoStore((state) => state.photos);
  const isLoading = useUIStore((state) => state.loading);
  const intakeReport = useUIStore((state) => state.photoIntakeReport);
  const settingsTabRequestId = useUIStore((state) => state.settingsTabRequestId);
  const isShortcutsOpen = useUIStore((state) => state.isShortcutsOpen);
  const setShortcutsOpen = useUIStore((state) => state.setShortcutsOpen);
  const { addFiles } = usePhotoIntake();
  const photoPanel = useResizablePanel(PHOTO_PANEL_OPTIONS);
  const settingsPanel = useResizablePanel(SETTINGS_PANEL_OPTIONS);
  const setIsSettingsPanelOpen = settingsPanel.setIsOpen;
  const [selectedId, setSelectedId] = useState<string | null>(null);
  const [isDragOver, setIsDragOver] = useState(false);
  const lastSelectedIndexRef = useRef(0);
  const selectedIdRef = useRef<string | null>(null);
  const previousSettingsTabRequestIdRef = useRef(settingsTabRequestId);
  const fileInputRef = useRef<HTMLInputElement>(null);

  const foundIndex = selectedId ? photos.findIndex((photo) => photo.id === selectedId) : -1;
  const selectedIndex = foundIndex !== -1 ? foundIndex : photos.length > 0 ? Math.min(lastSelectedIndexRef.current, photos.length - 1) : -1;
  const selectedPhoto = selectedIndex !== -1 ? photos[selectedIndex] : null;
  const effectiveSelectedId = selectedPhoto?.id ?? null;

  useEffect(() => {
    selectedIdRef.current = effectiveSelectedId;
    lastSelectedIndexRef.current = Math.max(0, selectedIndex);
    if (effectiveSelectedId !== selectedId) setSelectedId(effectiveSelectedId);
  }, [effectiveSelectedId, selectedId, selectedIndex]);

  const selectPhoto = useCallback((id: string) => setSelectedId(id), []);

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

  const requestAddPhotos = useCallback(() => fileInputRef.current?.click(), []);

  const handleFileInputChange = (event: React.ChangeEvent<HTMLInputElement>) => {
    const files = Array.from(event.target.files ?? []);
    event.target.value = '';
    if (files.length > 0) void addFiles(files);
  };

  const togglePhotoPanel = photoPanel.toggle;
  const toggleSettingsPanel = settingsPanel.toggle;

  useKeyboardShortcuts(
    [
      { keys: ['ArrowUp', 'ArrowLeft'], allowRepeat: true, run: () => selectRelative(-1) },
      { keys: ['ArrowDown', 'ArrowRight'], allowRepeat: true, run: () => selectRelative(1) },
      {
        keys: ['Delete', 'Backspace'],
        idleOnly: true,
        run: () => {
          if (selectedIdRef.current) deletePhoto(selectedIdRef.current);
        },
      },
      { keys: ['o'], withModifier: true, run: requestAddPhotos },
      { keys: ['[', 'BracketLeft'], run: togglePhotoPanel },
      { keys: [']', 'BracketRight'], run: toggleSettingsPanel },
      { keys: ['?'], run: () => setShortcutsOpen(true) },
    ],
    { enabled: !isLoading },
  );

  useEffect(() => {
    if (previousSettingsTabRequestIdRef.current === settingsTabRequestId) return;
    previousSettingsTabRequestIdRef.current = settingsTabRequestId;
    setIsSettingsPanelOpen(true);
  }, [settingsTabRequestId, setIsSettingsPanelOpen]);

  useEffect(() => {
    if (!intakeReport) return;

    const { addedCount, queuedCount, failures } = intakeReport;
    const getReasonLabel = (reason: IntakeFailureReason): string => {
      switch (reason) {
        case 'unsupported':
          return t('toast.reason-unsupported', 'unsupported format');
        case 'decode-failed':
          return t('toast.reason-decode-failed', 'could not be read');
        case 'heic-failed':
          return t('toast.reason-heic-failed', 'HEIC conversion failed');
        default:
          return t('toast.reason-unknown', 'failed');
      }
    };

    const lines: string[] = [];
    if (addedCount > 0) {
      lines.push(t('toast.photos-added', '{{count}} added', { count: addedCount }));
    }
    if (failures.length > 0) {
      lines.push(
        t('toast.photos-skipped', '{{count}} skipped: {{names}}', {
          count: failures.length,
          names: summarizeNames(
            failures.map((failure) => `${truncateFileName(failure.name)} (${getReasonLabel(failure.reason)})`),
            (count) => t('toast.and-more', 'and {{count}} more', { count }),
          ),
          interpolation: { escapeValue: false },
        }),
      );
    }
    if (queuedCount > 0) {
      lines.push(t('toast.photos-waiting', '{{count}} waiting to load', { count: queuedCount }));
    }

    if (lines.length > 0) {
      showToast({ message: lines.join('\n'), variant: addedCount === 0 && failures.length > 0 ? 'error' : 'default', durationMs: failures.length > 0 ? 7000 : 4000 });
    }
    useUIStore.getState().setPhotoIntakeReport(null);
  }, [intakeReport, t]);

  useEffect(() => {
    let dragDepth = 0;
    const hasFiles = (event: DragEvent) => Array.from(event.dataTransfer?.types ?? []).includes('Files');
    const reset = () => {
      dragDepth = 0;
      setIsDragOver(false);
    };

    const handleDragEnter = (event: DragEvent) => {
      if (!hasFiles(event)) return;
      event.preventDefault();
      dragDepth += 1;
      setIsDragOver(true);
    };
    const handleDragOver = (event: DragEvent) => {
      if (!hasFiles(event)) return;
      event.preventDefault();
      if (event.dataTransfer) event.dataTransfer.dropEffect = 'copy';
    };
    const handleDragLeave = (event: DragEvent) => {
      if (!hasFiles(event)) return;
      dragDepth = Math.max(0, dragDepth - 1);
      if (dragDepth === 0) setIsDragOver(false);
    };
    const handleDrop = (event: DragEvent) => {
      if (!hasFiles(event)) return;
      event.preventDefault();
      const files = Array.from(event.dataTransfer?.files ?? []);
      reset();
      if (files.length > 0) void addFiles(files);
    };

    window.addEventListener('dragenter', handleDragEnter);
    window.addEventListener('dragover', handleDragOver);
    window.addEventListener('dragleave', handleDragLeave);
    window.addEventListener('drop', handleDrop);
    window.addEventListener('dragend', reset);
    window.addEventListener('blur', reset);
    return () => {
      window.removeEventListener('dragenter', handleDragEnter);
      window.removeEventListener('dragover', handleDragOver);
      window.removeEventListener('dragleave', handleDragLeave);
      window.removeEventListener('drop', handleDrop);
      window.removeEventListener('dragend', reset);
      window.removeEventListener('blur', reset);
    };
  }, [addFiles]);

  useEffect(() => {
    const handlePaste = (event: ClipboardEvent) => {
      if (isEditableTarget(event.target) || document.querySelector('[role="dialog"][aria-modal="true"]') !== null) return;
      const clipboard = event.clipboardData;
      if (!clipboard) return;
      const files: File[] = [];
      for (const item of Array.from(clipboard.items)) {
        if (item.kind === 'file') {
          const file = item.getAsFile();
          if (file) files.push(file);
        }
      }
      if (files.length === 0 && clipboard.files.length > 0) {
        files.push(...Array.from(clipboard.files));
      }
      if (files.length === 0) return;
      event.preventDefault();
      void addFiles(files);
    };

    window.addEventListener('paste', handlePaste);
    return () => window.removeEventListener('paste', handlePaste);
  }, [addFiles]);

  return (
    <div className="relative flex h-screen flex-col overflow-hidden bg-background text-foreground">
      <TopToolbar
        isPhotoPanelOpen={photoPanel.isOpen}
        onTogglePhotoPanel={togglePhotoPanel}
        isSettingsPanelOpen={settingsPanel.isOpen}
        onToggleSettingsPanel={toggleSettingsPanel}
        onOpenShortcuts={() => setShortcutsOpen(true)}
      />

      <div className="flex min-h-0 flex-1">
        {photoPanel.isOpen && (
          <aside
            ref={photoPanel.panelRef}
            aria-label={t('workspace.photos', 'Photos')}
            style={{ width: photoPanel.width }}
            className="relative flex min-w-[240px] shrink flex-col border-r border-border bg-background"
          >
            <PhotoSidebar selectedPhotoId={effectiveSelectedId} onSelectPhoto={selectPhoto} onDeletePhoto={deletePhoto} onRequestAddPhotos={requestAddPhotos} />
            <ResizeHandle panelSide="left" label={t('shell.resize-photos-panel', 'Resize photos panel')} {...photoPanel.handleProps} />
          </aside>
        )}

        <main data-shortcut-scope className="relative flex min-h-0 min-w-[320px] flex-1 flex-col bg-muted">
          {photos.length === 0 ? (
            <DropZone onRequestAddPhotos={requestAddPhotos} />
          ) : selectedPhoto ? (
            <ImagePreview
              selectedPhoto={selectedPhoto}
              onDelete={() => deletePhoto(selectedPhoto.id)}
              photoIndex={selectedIndex}
              photoCount={photos.length}
              onPrevious={() => selectRelative(-1)}
              onNext={() => selectRelative(1)}
            />
          ) : null}
        </main>

        {settingsPanel.isOpen && (
          <aside
            ref={settingsPanel.panelRef}
            aria-label={t('settings.title', 'Settings')}
            style={{ width: settingsPanel.width }}
            className="relative flex min-w-[280px] shrink flex-col border-l border-border bg-background"
          >
            <ResizeHandle panelSide="right" label={t('shell.resize-settings-panel', 'Resize settings panel')} {...settingsPanel.handleProps} />
            <div className="flex min-h-0 flex-1 flex-col">
              <SettingsPanel onClose={toggleSettingsPanel} />
            </div>
          </aside>
        )}
      </div>

      <input ref={fileInputRef} type="file" multiple accept={PHOTO_ACCEPT} hidden onChange={handleFileInputChange} />
      <Loading />
      <ShortcutsDialog isOpen={isShortcutsOpen} onClose={() => setShortcutsOpen(false)} />

      {isDragOver && (
        <div role="presentation" className="pointer-events-none fixed inset-0 z-[100] bg-background/95 p-4">
          <div className="flex h-full w-full flex-col items-center justify-center gap-3 border border-dashed border-foreground text-center">
            <IoCloudUploadOutline size={40} aria-hidden="true" />
            <h2 className="text-[20px] font-semibold leading-7">{t('dropzone.drop-here', 'Drop photos here')}</h2>
            <p className="text-[13px] leading-5 text-muted-foreground">{t('dropzone.drop-description', 'Release to add them to your workspace')}</p>
          </div>
        </div>
      )}
    </div>
  );
};

export default DesktopLayout;

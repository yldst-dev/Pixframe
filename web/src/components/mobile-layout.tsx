import React, { useCallback, useEffect, useId, useRef, useState } from 'react';
import { createPortal } from 'react-dom';
import { useTranslation } from 'react-i18next';
import { IoAddOutline, IoCheckmark, IoClose, IoDownloadOutline, IoImagesOutline, IoMoonOutline, IoSettingsOutline, IoSunnyOutline } from 'react-icons/io5';
import type Photo from '../core/photo';
import { usePhotoIntake } from '../hooks/use-photo-intake';
import { useKeyboardShortcuts } from '../hooks/use-keyboard-shortcuts';
import Loading from '../pages/convert/components/loading';
import { usePhotoStore } from '../stores/photo-store';
import { useSettingsStore } from '../stores/settings-store';
import { showToast, summarizeNames, truncateFileName } from '../stores/toast-store';
import { useUIStore, type IntakeFailureReason } from '../stores/ui-store';
import themes, { useThemeStore } from '../themes';
import DownloadSettingsModal from './settings/download-settings-modal';
import ExportProgressDialog from './export-progress-dialog';
import { useDownloadAll } from '../hooks/use-download-all';
import ImagePreview from './settings/image-preview';
import SettingsPanel from './settings-panel';
import ThemeIcon from './theme-icon';
import Button from './ui/button';
import ConfirmDialog from './ui/confirm-dialog';
import IconButton from './ui/icon-button';
import ShortcutsDialog from './ui/shortcuts-dialog';

const PHOTO_ACCEPT = 'image/*,.heic,.heif';
const THEME_DARK_MODE_SUPPORTED_THEMES = new Set<string>(['Just frame', 'Simple', 'Strap', 'One line', 'Two line', 'Shot on one line', 'Shot on two line', 'Monitor']);
const STRIP_SCROLL_CLASSES = 'overflow-x-auto [scrollbar-width:none] [&::-webkit-scrollbar]:hidden';

const getThemeKey = (name: string): string => name.toLowerCase().replace(/\s+/g, '-');

interface SettingsSheetProps {
  isOpen: boolean;
  onClose: () => void;
}

const FOCUSABLE_SELECTOR = 'a[href], button:not([disabled]), input:not([disabled]):not([type="hidden"]), select:not([disabled]), textarea:not([disabled]), [tabindex]:not([tabindex="-1"])';

const SettingsSheet: React.FC<SettingsSheetProps> = ({ isOpen, onClose }) => {
  const { t } = useTranslation();
  const titleId = useId();
  const panelRef = useRef<HTMLDivElement>(null);
  const onCloseRef = useRef(onClose);

  useEffect(() => {
    onCloseRef.current = onClose;
  });

  useEffect(() => {
    if (!isOpen) return;

    const previouslyFocused = document.activeElement instanceof HTMLElement ? document.activeElement : null;
    panelRef.current?.focus();

    const isTopDialog = () => {
      const dialogs = document.querySelectorAll('[role="dialog"][aria-modal="true"]');
      return dialogs[dialogs.length - 1] === panelRef.current;
    };

    const handleKeyDown = (event: KeyboardEvent) => {
      const panel = panelRef.current;
      if (!panel || !isTopDialog()) return;

      if (event.key === 'Escape') {
        event.preventDefault();
        onCloseRef.current();
        return;
      }

      if (event.key !== 'Tab') return;

      const focusable = Array.from(panel.querySelectorAll<HTMLElement>(FOCUSABLE_SELECTOR));
      if (focusable.length === 0) {
        event.preventDefault();
        panel.focus();
        return;
      }

      const first = focusable[0];
      const last = focusable[focusable.length - 1];
      const active = document.activeElement;
      const isOutside = !(active instanceof Node) || !panel.contains(active);

      if (event.shiftKey && (isOutside || active === first || active === panel)) {
        event.preventDefault();
        last.focus();
      } else if (!event.shiftKey && (isOutside || active === last)) {
        event.preventDefault();
        first.focus();
      }
    };

    document.addEventListener('keydown', handleKeyDown);

    return () => {
      document.removeEventListener('keydown', handleKeyDown);
      if (previouslyFocused?.isConnected) previouslyFocused.focus();
    };
  }, [isOpen]);

  if (!isOpen) return null;

  return createPortal(
    <div
      className="pf-fade-in fixed inset-0 z-50 flex flex-col justify-end bg-foreground/40 pt-[calc(env(safe-area-inset-top)_+_2.5rem)]"
      onMouseDown={(event) => {
        if (event.target === event.currentTarget) onCloseRef.current();
      }}
    >
      <div
        ref={panelRef}
        role="dialog"
        aria-modal="true"
        aria-labelledby={titleId}
        tabIndex={-1}
        className="flex min-h-0 flex-1 flex-col border-t border-border bg-background pb-[env(safe-area-inset-bottom)] pl-[env(safe-area-inset-left)] pr-[env(safe-area-inset-right)] text-foreground focus:outline-none"
      >
        <div className="flex h-14 shrink-0 items-center justify-between gap-2 border-b border-border pl-4 pr-2">
          <h2 id={titleId} className="text-[14px] font-semibold leading-5">
            {t('settings.title', 'Settings')}
          </h2>
          <IconButton size="lg" aria-label={t('close', 'Close')} onClick={onClose}>
            <IoClose size={20} aria-hidden="true" />
          </IconButton>
        </div>
        <div className="flex min-h-0 flex-1 flex-col">
          <SettingsPanel onClose={onClose} isMobile />
        </div>
      </div>
    </div>,
    document.body,
  );
};

const ThemeStrip: React.FC = () => {
  const { t } = useTranslation();
  const selectedThemeName = useSettingsStore((state) => state.selectedThemeName);
  const themeDarkMode = useSettingsStore((state) => state.themeDarkMode);
  const setThemeDarkMode = useSettingsStore((state) => state.setThemeDarkMode);
  const itemRefs = useRef<(HTMLButtonElement | null)[]>([]);
  const selectedIndex = Math.max(
    0,
    themes.findIndex((theme) => theme.name === selectedThemeName),
  );
  const [focusIndex, setFocusIndex] = useState(selectedIndex);
  const isDarkModeSupported = THEME_DARK_MODE_SUPPORTED_THEMES.has(selectedThemeName);
  const darkModeLabel = t('root.settings.theme-dark-mode', 'Theme dark mode');

  useEffect(() => {
    setFocusIndex(selectedIndex);
    itemRefs.current[selectedIndex]?.scrollIntoView({ block: 'nearest', inline: 'nearest' });
  }, [selectedIndex]);

  const handleSelect = (themeName: string) => {
    const { selectedThemeName: currentName, setSelectedThemeName } = useSettingsStore.getState();
    if (themeName === currentName) return;
    const previousIds = themes.find((theme) => theme.name === currentName)?.options.map((option) => option.id) ?? [];
    const nextTheme = themes.find((theme) => theme.name === themeName);
    setSelectedThemeName(themeName);
    if (nextTheme) {
      useThemeStore.getState().replaceOptions(previousIds, new Map(nextTheme.options.map((option): [string, string | number | boolean] => [option.id, option.default])));
    }
  };

  const handleKeyDown = (event: React.KeyboardEvent<HTMLDivElement>) => {
    const keyToIndex: Record<string, number> = { ArrowRight: focusIndex + 1, ArrowLeft: focusIndex - 1, Home: 0, End: themes.length - 1 };
    const next = keyToIndex[event.key];
    if (next === undefined) return;
    event.preventDefault();
    const clamped = Math.min(themes.length - 1, Math.max(0, next));
    setFocusIndex(clamped);
    itemRefs.current[clamped]?.focus();
  };

  return (
    <div className="flex shrink-0 items-center border-t border-border bg-background">
      <div
        role="listbox"
        aria-orientation="horizontal"
        aria-label={t('theme.select', 'Select theme')}
        onKeyDown={handleKeyDown}
        className={`flex min-w-0 flex-1 gap-2 py-1.5 pl-4 pr-2 ${STRIP_SCROLL_CLASSES}`}
      >
        {themes.map((theme, index) => {
          const isSelected = theme.name === selectedThemeName;
          return (
            <button
              key={theme.name}
              ref={(element) => {
                itemRefs.current[index] = element;
              }}
              type="button"
              role="option"
              aria-selected={isSelected}
              tabIndex={index === focusIndex ? 0 : -1}
              onClick={() => handleSelect(theme.name)}
              onFocus={() => setFocusIndex(index)}
              className={`inline-flex h-11 shrink-0 items-center gap-2 whitespace-nowrap border px-3.5 text-[13px] font-semibold leading-5 transition-colors duration-150 ease-out focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-inset ${
                isSelected
                  ? 'border-primary bg-primary text-primary-foreground focus-visible:ring-primary-foreground'
                  : 'border-border bg-background text-foreground hover:bg-muted focus-visible:ring-ring'
              }`}
            >
              <ThemeIcon name={theme.name} size={18} />
              <span>{t(`theme.${getThemeKey(theme.name)}.name`, theme.name)}</span>
            </button>
          );
        })}
      </div>
      <div className="shrink-0 border-l border-border p-1.5">
        <IconButton
          size="lg"
          variant={themeDarkMode && isDarkModeSupported ? 'primary' : 'outline'}
          aria-pressed={themeDarkMode && isDarkModeSupported}
          aria-label={darkModeLabel}
          disabled={!isDarkModeSupported}
          onClick={() => {
            setThemeDarkMode(!themeDarkMode);
            const currentTheme = themes.find((theme) => theme.name === selectedThemeName);
            const colorDefaults = currentTheme?.options.filter((option) => option.id === 'BACKGROUND_COLOR' || option.id === 'TEXT_COLOR') ?? [];
            if (colorDefaults.length > 0) {
              useThemeStore.getState().replaceOptions(
                colorDefaults.map((option) => option.id),
                new Map(colorDefaults.map((option): [string, string | number | boolean] => [option.id, option.default])),
              );
            }
          }}
        >
          {themeDarkMode && isDarkModeSupported ? <IoMoonOutline size={20} aria-hidden="true" /> : <IoSunnyOutline size={20} aria-hidden="true" />}
        </IconButton>
      </div>
    </div>
  );
};

interface PhotoStripProps {
  photos: Photo[];
  selectedPhotoId: string | null;
  queuedCount: number;
  onSelectPhoto: (id: string) => void;
  onRequestAddPhotos: () => void;
  onRequestClearAll: () => void;
}

const PhotoStrip: React.FC<PhotoStripProps> = ({ photos, selectedPhotoId, queuedCount, onSelectPhoto, onRequestAddPhotos, onRequestClearAll }) => {
  const { t } = useTranslation();
  const itemRefs = useRef(new Map<string, HTMLButtonElement>());
  const tabStopId = selectedPhotoId ?? photos[0]?.id ?? null;

  useEffect(() => {
    if (selectedPhotoId) itemRefs.current.get(selectedPhotoId)?.scrollIntoView({ block: 'nearest', inline: 'nearest' });
  }, [selectedPhotoId]);

  return (
    <section aria-label={t('workspace.photos', 'Photos')} className="shrink-0 border-t border-border bg-background pb-[env(safe-area-inset-bottom)]">
      <div className="flex h-11 items-center justify-between gap-2 pl-4 pr-1">
        <h2 className="flex min-w-0 items-baseline gap-2 text-sm font-semibold leading-5">
          {t('workspace.photos', 'Photos')}
          <span className="font-normal tabular-nums text-muted-foreground">{photos.length}</span>
          {queuedCount > 0 && <span className="truncate text-xs font-normal leading-4 tabular-nums text-muted-foreground">{t('queue.badge', 'Queue {{count}}', { count: queuedCount })}</span>}
        </h2>
        <Button variant="ghost" size="lg" className="px-3" onClick={onRequestClearAll}>
          {t('toolbar.clear-all', 'Clear all')}
        </Button>
      </div>
      <div className={`flex gap-2 px-4 pb-3 pt-1 ${STRIP_SCROLL_CLASSES}`}>
        <button
          type="button"
          aria-label={t('toolbar.add-photos', 'Add photos')}
          onClick={onRequestAddPhotos}
          className="flex h-14 w-14 shrink-0 items-center justify-center border border-dashed border-input bg-background text-muted-foreground transition-colors duration-150 ease-out hover:bg-muted hover:text-foreground focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-inset focus-visible:ring-ring"
        >
          <IoAddOutline size={24} aria-hidden="true" />
        </button>
        {photos.map((photo) => {
          const isSelected = photo.id === selectedPhotoId;
          return (
            <button
              key={photo.id}
              ref={(element) => {
                if (element) {
                  itemRefs.current.set(photo.id, element);
                } else {
                  itemRefs.current.delete(photo.id);
                }
              }}
              type="button"
              aria-label={t('workspace.select-photo', 'Select {{name}}', { name: photo.file.name, interpolation: { escapeValue: false } })}
              aria-current={isSelected ? 'true' : undefined}
              tabIndex={photo.id === tabStopId ? 0 : -1}
              onClick={() => onSelectPhoto(photo.id)}
              className="relative h-14 w-14 shrink-0 border border-border bg-muted focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-inset focus-visible:ring-ring"
            >
              <img src={photo.thumbnail} alt="" draggable={false} decoding="async" className="h-full w-full object-cover" />
              {isSelected && (
                <span className="absolute bottom-0 right-0 flex h-5 w-5 items-center justify-center bg-primary text-primary-foreground">
                  <IoCheckmark size={14} aria-hidden="true" />
                </span>
              )}
            </button>
          );
        })}
      </div>
    </section>
  );
};

const MobileLayout = () => {
  const { t } = useTranslation();
  const photos = usePhotoStore((state) => state.photos);
  const queuedCount = usePhotoStore((state) => state.queuedFiles.length);
  const clearAllPhotos = usePhotoStore((state) => state.clearAllPhotos);
  const selectedThemeName = useSettingsStore((state) => state.selectedThemeName);
  const isLoading = useUIStore((state) => state.loading);
  const intakeReport = useUIStore((state) => state.photoIntakeReport);
  const settingsTabRequestId = useUIStore((state) => state.settingsTabRequestId);
  const isShortcutsOpen = useUIStore((state) => state.isShortcutsOpen);
  const setShortcutsOpen = useUIStore((state) => state.setShortcutsOpen);
  const { addFiles } = usePhotoIntake();
  const [selectedId, setSelectedId] = useState<string | null>(null);
  const [isSettingsOpen, setIsSettingsOpen] = useState(false);
  const [isClearConfirmOpen, setIsClearConfirmOpen] = useState(false);
  const [isSummaryOpen, setIsSummaryOpen] = useState(false);
  const { progress, isCancelling, isExporting, start: startDownloadAll, cancel: cancelDownloadAll } = useDownloadAll();
  const lastSelectedIndexRef = useRef(0);
  const selectedIdRef = useRef<string | null>(null);
  const previousSettingsTabRequestIdRef = useRef(settingsTabRequestId);
  const fileInputRef = useRef<HTMLInputElement>(null);
  const emptyAddButtonRef = useRef<HTMLButtonElement>(null);
  const downloadButtonRef = useRef<HTMLButtonElement>(null);
  const wasExportingRef = useRef(false);
  const hadPhotosRef = useRef(false);

  const foundIndex = selectedId ? photos.findIndex((photo) => photo.id === selectedId) : -1;
  const selectedIndex = foundIndex !== -1 ? foundIndex : photos.length > 0 ? Math.min(lastSelectedIndexRef.current, photos.length - 1) : -1;
  const selectedPhoto = selectedIndex !== -1 ? photos[selectedIndex] : null;
  const effectiveSelectedId = selectedPhoto?.id ?? null;
  const canDownloadAll = photos.length > 0 && Boolean(selectedThemeName) && !isExporting;

  useEffect(() => {
    selectedIdRef.current = effectiveSelectedId;
    lastSelectedIndexRef.current = Math.max(0, selectedIndex);
    if (effectiveSelectedId !== selectedId) setSelectedId(effectiveSelectedId);
  }, [effectiveSelectedId, selectedId, selectedIndex]);

  useEffect(() => {
    const hasPhotos = photos.length > 0;
    if (hadPhotosRef.current && !hasPhotos) emptyAddButtonRef.current?.focus();
    hadPhotosRef.current = hasPhotos;
  }, [photos.length]);

  useEffect(() => {
    if (wasExportingRef.current && !isExporting) downloadButtonRef.current?.focus();
    wasExportingRef.current = isExporting;
  }, [isExporting]);

  useEffect(() => {
    if (previousSettingsTabRequestIdRef.current === settingsTabRequestId) return;
    previousSettingsTabRequestIdRef.current = settingsTabRequestId;
    setIsSettingsOpen(true);
  }, [settingsTabRequestId]);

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
      { keys: ['?'], run: () => setShortcutsOpen(true) },
    ],
    { enabled: !isLoading },
  );

  useEffect(() => {
    if (!intakeReport) return;

    const { addedCount, queuedCount: reportQueuedCount, failures } = intakeReport;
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
    if (reportQueuedCount > 0) {
      lines.push(t('toast.photos-waiting', '{{count}} waiting to load', { count: reportQueuedCount }));
    }

    if (lines.length > 0) {
      showToast({ message: lines.join('\n'), variant: addedCount === 0 && failures.length > 0 ? 'error' : 'default', durationMs: failures.length > 0 ? 7000 : 4000 });
    }
    useUIStore.getState().setPhotoIntakeReport(null);
  }, [intakeReport, t]);

  const handleConfirmDownload = () => startDownloadAll(() => setIsSummaryOpen(false));

  const handleConfirmClear = () => {
    setIsClearConfirmOpen(false);
    clearAllPhotos();
  };

  return (
    <div className="fixed inset-0 flex flex-col overflow-hidden bg-background pl-[env(safe-area-inset-left)] pr-[env(safe-area-inset-right)] text-foreground">
      <header className="relative z-30 shrink-0 border-b border-border bg-background pt-[env(safe-area-inset-top)]">
        <div className="flex h-14 items-center justify-between gap-3 px-4">
          <div className="flex min-w-0 items-center gap-2">
            <img src="/logo.png" alt="" className="h-8 w-8 dark:invert" />
            <h1 className="truncate text-[20px] font-semibold leading-7 tracking-tight">PixFrame</h1>
          </div>
          <div className="flex shrink-0 items-center gap-2">
            <IconButton ref={downloadButtonRef} size="lg" variant="primary" aria-label={t('toolbar.download-all', 'Download all')} disabled={!canDownloadAll} onClick={() => setIsSummaryOpen(true)}>
              <IoDownloadOutline size={20} aria-hidden="true" />
            </IconButton>
            <IconButton size="lg" variant="outline" aria-label={t('toolbar.settings', 'Settings')} aria-haspopup="dialog" onClick={() => setIsSettingsOpen(true)}>
              <IoSettingsOutline size={20} aria-hidden="true" />
            </IconButton>
          </div>
        </div>
      </header>

      <div className="flex min-h-0 flex-1 flex-col overflow-y-auto">
        <main data-shortcut-scope className="relative flex min-h-[280px] flex-1 flex-col bg-muted">
          {photos.length === 0 ? (
            <div className="flex h-full items-center justify-center p-4">
              <div className="flex w-full max-w-sm flex-col items-center gap-6 border border-dashed border-muted-foreground/50 bg-background px-6 py-12 text-center">
                <IoImagesOutline size={36} className="text-muted-foreground" aria-hidden="true" />
                <div className="space-y-2">
                  <h2 className="text-[20px] font-semibold leading-7">{t('dropzone.title', 'Add your photos')}</h2>
                  <p className="text-[13px] leading-5 text-muted-foreground">{t('mobile.empty.desc', 'Tap the button below to start.')}</p>
                </div>
                <Button ref={emptyAddButtonRef} variant="primary" size="lg" className="w-full" onClick={requestAddPhotos}>
                  <IoAddOutline size={20} aria-hidden="true" />
                  {t('toolbar.add-photos', 'Add photos')}
                </Button>
                <p className="text-xs leading-4 text-muted-foreground">{t('dropzone.formats', 'Supports: JPG, PNG, HEIC, and more')}</p>
              </div>
            </div>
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

        {photos.length > 0 && (
          <>
            <ThemeStrip />
            <PhotoStrip
              photos={photos}
              selectedPhotoId={effectiveSelectedId}
              queuedCount={queuedCount}
              onSelectPhoto={selectPhoto}
              onRequestAddPhotos={requestAddPhotos}
              onRequestClearAll={() => setIsClearConfirmOpen(true)}
            />
          </>
        )}
      </div>

      <input ref={fileInputRef} type="file" multiple accept={PHOTO_ACCEPT} hidden onChange={handleFileInputChange} />

      <SettingsSheet isOpen={isSettingsOpen} onClose={() => setIsSettingsOpen(false)} />

      <DownloadSettingsModal
        isOpen={isSummaryOpen}
        onClose={() => setIsSummaryOpen(false)}
        onConfirm={handleConfirmDownload}
        confirmLabel={t('toolbar.download-all', 'Download all')}
        isConfirmDisabled={!canDownloadAll}
        isConfirmLoading={isExporting}
        photoCount={photos.length}
      />
      <ExportProgressDialog isOpen={isExporting} progress={progress} isCancelling={isCancelling} onCancel={cancelDownloadAll} buttonSize="lg" />
      <ConfirmDialog
        isOpen={isClearConfirmOpen}
        title={t('dialog.clear-all-title', 'Clear all photos')}
        message={t('dialog.clear-all-message', 'Remove all photos from the workspace? ({{count}} in total) This cannot be undone.', { count: photos.length })}
        confirmLabel={t('toolbar.clear-all', 'Clear all')}
        isDestructive
        onConfirm={handleConfirmClear}
        onClose={() => setIsClearConfirmOpen(false)}
      />
      <ShortcutsDialog isOpen={isShortcutsOpen} onClose={() => setShortcutsOpen(false)} />
      <Loading />
    </div>
  );
};

export default MobileLayout;

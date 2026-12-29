import React, { useCallback, useEffect, useId, useRef, useState } from 'react';
import { useTranslation } from 'react-i18next';
import { IoAddOutline, IoCloseOutline } from 'react-icons/io5';
import type Photo from '../core/photo';
import { usePhotoStore } from '../stores/photo-store';
import Button from './ui/button';
import ConfirmDialog from './ui/confirm-dialog';

interface PhotoSidebarProps {
  selectedPhotoId: string | null;
  onSelectPhoto: (id: string) => void;
  onDeletePhoto: (id: string) => void;
  onRequestAddPhotos: () => void;
}

interface PhotoRowProps {
  photo: Photo;
  isSelected: boolean;
  isTabStop: boolean;
  onSelect: (id: string) => void;
  onDelete: (id: string) => void;
  registerRow: (id: string, element: HTMLDivElement | null) => void;
}

const formatFileSize = (bytes: number): string => {
  if (bytes < 1024 * 1024) return `${Math.max(bytes > 0 ? 1 : 0, Math.round(bytes / 1024))} KB`;
  return `${(bytes / (1024 * 1024)).toFixed(1)} MB`;
};

const PhotoRow = React.memo(({ photo, isSelected, isTabStop, onSelect, onDelete, registerRow }: PhotoRowProps) => {
  const { t } = useTranslation();

  return (
    <div
      ref={(element) => registerRow(photo.id, element)}
      role="option"
      aria-selected={isSelected}
      tabIndex={isTabStop ? 0 : -1}
      onClick={() => onSelect(photo.id)}
      className={`group relative flex h-16 w-full shrink-0 cursor-pointer items-center gap-3 border-b border-border px-3 [content-visibility:auto] [contain-intrinsic-size:auto_64px] transition-colors duration-150 ease-out focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-inset ${
        isSelected ? 'bg-primary text-primary-foreground focus-visible:ring-primary-foreground' : 'bg-background text-foreground hover:bg-muted focus-visible:ring-ring'
      }`}
    >
      <img src={photo.thumbnail} alt="" draggable={false} decoding="async" className="h-12 w-12 shrink-0 border border-border bg-muted object-cover" />
      <div className="min-w-0 flex-1 [@media(hover:none)]:pr-9">
        <p className="truncate text-[13px] leading-5">{photo.file.name}</p>
        <p className={`truncate text-xs leading-4 tabular-nums ${isSelected ? 'text-primary-foreground/70' : 'text-muted-foreground'}`}>
          {photo.width}×{photo.height} · {formatFileSize(photo.file.size)}
        </p>
      </div>
      <button
        type="button"
        tabIndex={-1}
        aria-label={t('workspace.delete-photo', 'Delete {{name}}', { name: photo.file.name })}
        title={t('common.delete', 'Delete')}
        onClick={(event) => {
          event.stopPropagation();
          onDelete(photo.id);
        }}
        className={`pointer-events-none absolute right-2 top-1/2 inline-flex h-8 w-8 -translate-y-1/2 items-center justify-center border border-transparent bg-inherit opacity-0 transition-colors duration-150 ease-out focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-inset group-focus-within:pointer-events-auto group-focus-within:opacity-100 group-hover:pointer-events-auto group-hover:opacity-100 [@media(hover:none)]:pointer-events-auto [@media(hover:none)]:opacity-100 ${
          isSelected ? 'text-primary-foreground hover:bg-primary-foreground/20 focus-visible:ring-primary-foreground' : 'text-muted-foreground hover:bg-background hover:text-destructive focus-visible:ring-ring'
        }`}
      >
        <IoCloseOutline size={18} />
      </button>
    </div>
  );
});

PhotoRow.displayName = 'PhotoRow';

const PhotoSidebar: React.FC<PhotoSidebarProps> = ({ selectedPhotoId, onSelectPhoto, onDeletePhoto, onRequestAddPhotos }) => {
  const { t } = useTranslation();
  const titleId = useId();
  const photos = usePhotoStore((state) => state.photos);
  const queuedCount = usePhotoStore((state) => state.queuedFiles.length);
  const clearAllPhotos = usePhotoStore((state) => state.clearAllPhotos);
  const [isClearConfirmOpen, setIsClearConfirmOpen] = useState(false);
  const rowRefs = useRef(new Map<string, HTMLDivElement>());
  const addButtonRef = useRef<HTMLButtonElement>(null);
  const shouldRestoreFocusRef = useRef(false);

  const tabStopId = selectedPhotoId ?? photos[0]?.id ?? null;

  const registerRow = useCallback((id: string, element: HTMLDivElement | null) => {
    if (element) {
      rowRefs.current.set(id, element);
    } else {
      rowRefs.current.delete(id);
    }
  }, []);

  useEffect(() => {
    if (selectedPhotoId) rowRefs.current.get(selectedPhotoId)?.scrollIntoView({ block: 'nearest' });
  }, [selectedPhotoId]);

  useEffect(() => {
    if (!shouldRestoreFocusRef.current) return;
    shouldRestoreFocusRef.current = false;
    const row = selectedPhotoId ? rowRefs.current.get(selectedPhotoId) : undefined;
    (row ?? addButtonRef.current)?.focus();
  }, [photos, selectedPhotoId]);

  const handleKeyDown = (event: React.KeyboardEvent<HTMLDivElement>) => {
    if (event.altKey || event.ctrlKey || event.metaKey || photos.length === 0) return;

    const currentIndex = photos.findIndex((photo) => photo.id === selectedPhotoId);
    let targetIndex: number;

    switch (event.key) {
      case 'ArrowDown':
        targetIndex = Math.min(photos.length - 1, currentIndex + 1);
        break;
      case 'ArrowUp':
        targetIndex = Math.max(0, currentIndex - 1);
        break;
      case 'Home':
        targetIndex = 0;
        break;
      case 'End':
        targetIndex = photos.length - 1;
        break;
      case 'Delete':
      case 'Backspace':
        event.preventDefault();
        if (currentIndex !== -1 && !event.repeat) {
          shouldRestoreFocusRef.current = true;
          onDeletePhoto(photos[currentIndex].id);
        }
        return;
      default:
        return;
    }

    event.preventDefault();
    const target = photos[targetIndex];
    onSelectPhoto(target.id);
    rowRefs.current.get(target.id)?.focus();
  };

  const handleConfirmClear = () => {
    shouldRestoreFocusRef.current = true;
    setIsClearConfirmOpen(false);
    clearAllPhotos();
  };

  return (
    <div className="flex h-full min-h-0 flex-col bg-background">
      <div className="flex h-12 shrink-0 items-center justify-between gap-2 border-b border-border px-4">
        <h2 id={titleId} className="flex items-baseline gap-2 text-sm font-semibold leading-5">
          {t('workspace.photos', 'Photos')}
          <span className="font-normal tabular-nums text-muted-foreground">{photos.length}</span>
        </h2>
        {photos.length > 0 && (
          <Button variant="ghost" size="sm" onClick={() => setIsClearConfirmOpen(true)}>
            {t('toolbar.clear-all', 'Clear all')}
          </Button>
        )}
      </div>

      <div className="shrink-0 border-b border-border p-4">
        <Button ref={addButtonRef} variant="primary" className="w-full" onClick={onRequestAddPhotos}>
          <IoAddOutline size={16} />
          {t('toolbar.add-photos', 'Add photos')}
        </Button>
        {queuedCount > 0 && <p className="mt-2 text-xs leading-4 tabular-nums text-muted-foreground">{t('queue.badge', 'Queue {{count}}', { count: queuedCount })}</p>}
      </div>

      {photos.length === 0 ? (
        <div className="flex flex-1 items-center justify-center p-8 text-center">
          <p className="text-[13px] leading-5 text-muted-foreground">{t('workspace.photos-empty', 'No photos added yet')}</p>
        </div>
      ) : (
        <div role="listbox" aria-labelledby={titleId} aria-orientation="vertical" onKeyDown={handleKeyDown} className="flex min-h-0 flex-1 flex-col overflow-y-auto">
          {photos.map((photo) => (
            <PhotoRow key={photo.id} photo={photo} isSelected={photo.id === selectedPhotoId} isTabStop={photo.id === tabStopId} onSelect={onSelectPhoto} onDelete={onDeletePhoto} registerRow={registerRow} />
          ))}
        </div>
      )}

      <ConfirmDialog
        isOpen={isClearConfirmOpen}
        title={t('dialog.clear-all-title', 'Clear all photos')}
        message={t('dialog.clear-all-message', 'Remove all photos from the workspace? ({{count}} in total) This cannot be undone.', { count: photos.length })}
        confirmLabel={t('toolbar.clear-all', 'Clear all')}
        isDestructive
        onConfirm={handleConfirmClear}
        onClose={() => setIsClearConfirmOpen(false)}
      />
    </div>
  );
};

export default PhotoSidebar;

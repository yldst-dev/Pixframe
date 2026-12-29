import React, { useEffect, useRef } from 'react';
import { useTranslation } from 'react-i18next';
import { IoCheckmark } from 'react-icons/io5';
import AddIcon from '../icons/add.icon';
import type Photo from '../core/photo';
import Button from './ui/button';

interface PhotoStripProps {
  photos: Photo[];
  selectedPhotoId: string | null;
  queuedCount: number;
  onSelectPhoto: (id: string) => void;
  onRequestAddPhotos: () => void;
  onRequestClear: () => void;
}

const PhotoStrip: React.FC<PhotoStripProps> = ({ photos, selectedPhotoId, queuedCount, onSelectPhoto, onRequestAddPhotos, onRequestClear }) => {
  const { t } = useTranslation();
  const selectedRef = useRef<HTMLButtonElement>(null);

  useEffect(() => {
    selectedRef.current?.scrollIntoView({ block: 'nearest', inline: 'nearest' });
  }, [selectedPhotoId]);

  return (
    <section aria-label={t('workspace.photos', 'Photos')} className="shrink-0 border-t border-border bg-background">
      <div className="flex h-11 items-center justify-between gap-2 pl-4 pr-2">
        <div className="flex min-w-0 items-baseline gap-3">
          <h2 className="flex items-baseline gap-2 text-[14px] leading-5 font-semibold">
            {t('workspace.photos', 'Photos')}
            <span className="font-normal tabular-nums text-muted-foreground">{photos.length}</span>
          </h2>
          {queuedCount > 0 && <p className="truncate text-xs leading-4 tabular-nums text-muted-foreground">{t('queue.badge', 'Queue {{count}}', { count: queuedCount })}</p>}
        </div>
        <Button variant="ghost" size="sm" onClick={onRequestClear}>
          {t('toolbar.clear-all', 'Clear all')}
        </Button>
      </div>
      <div className="no-scrollbar flex gap-2 overflow-x-auto px-4 pb-3 pt-1">
        <button
          type="button"
          aria-label={t('toolbar.add-photos', 'Add photos')}
          onClick={onRequestAddPhotos}
          className="flex h-14 w-14 shrink-0 items-center justify-center border border-dashed border-muted-foreground/50 bg-background text-muted-foreground active:bg-muted focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2 focus-visible:ring-offset-background"
        >
          <AddIcon size={22} />
        </button>
        {photos.map((photo) => {
          const isSelected = photo.id === selectedPhotoId;
          return (
            <button
              key={photo.id}
              ref={isSelected ? selectedRef : undefined}
              type="button"
              aria-label={t('workspace.select-photo', 'Select {{name}}', { name: photo.file.name, interpolation: { escapeValue: false } })}
              aria-current={isSelected ? 'true' : undefined}
              onClick={() => onSelectPhoto(photo.id)}
              className={`relative h-14 w-14 shrink-0 overflow-hidden border border-border bg-muted focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2 focus-visible:ring-offset-background`}
            >
              <img src={photo.thumbnail} alt="" draggable={false} loading="lazy" decoding="async" className="h-full w-full object-cover" />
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

export default PhotoStrip;

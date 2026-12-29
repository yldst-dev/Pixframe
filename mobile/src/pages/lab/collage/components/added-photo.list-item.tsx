import { useTranslation } from 'react-i18next';
import { useStore } from '../store';
import RemoveOnePhotoButton from './remove-one-photo.button';

const AddedPhotoListItem = () => {
  const { t } = useTranslation();
  const photos = useStore((state) => state.photos);

  if (photos.length === 0) {
    return <p className="border border-dashed border-input px-4 py-6 text-center text-[13px] leading-5 text-muted-foreground">{t('workspace.photos-empty', 'No photos added yet')}</p>;
  }

  return (
    <ul className="border border-border">
      {photos.map((photo) => (
        <li key={photo.id} className="flex h-16 items-center gap-3 border-b border-border pl-3 pr-2 last:border-b-0">
          <img src={photo.thumbnail} alt="" draggable={false} decoding="async" className="h-12 w-12 shrink-0 border border-border bg-muted object-cover" />
          <div className="min-w-0 flex-1">
            <p className="truncate text-[13px] leading-5">{photo.file.name}</p>
            <p className="truncate text-xs leading-4 tabular-nums text-muted-foreground">{photo.takenAt || `${photo.width}×${photo.height}`}</p>
          </div>
          <RemoveOnePhotoButton photo={photo} />
        </li>
      ))}
    </ul>
  );
};

export default AddedPhotoListItem;

import type React from 'react';
import { useTranslation } from 'react-i18next';
import { IoTrashOutline } from 'react-icons/io5';
import IconButton from '../../../../components/ui/icon-button';
import type Photo from '../../../../core/photo';
import { useStore } from '../store';

interface RemoveOnePhotoButtonProps {
  photo: Photo;
}

const RemoveOnePhotoButton: React.FC<RemoveOnePhotoButtonProps> = ({ photo }) => {
  const { t } = useTranslation();

  const handleRemove = () => {
    const { photos, setPhotos } = useStore.getState();
    setPhotos(photos.filter((candidate) => candidate.id !== photo.id));
    photo.dispose();
  };

  return (
    <IconButton
      size="lg"
      aria-label={t('workspace.delete-photo', 'Delete {{name}}', { name: photo.file.name, interpolation: { escapeValue: false } })}
      onClick={handleRemove}
      className="active:text-destructive"
    >
      <IoTrashOutline size={18} aria-hidden="true" />
    </IconButton>
  );
};

export default RemoveOnePhotoButton;

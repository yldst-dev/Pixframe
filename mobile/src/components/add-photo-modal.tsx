import React from 'react';
import { useTranslation } from 'react-i18next';
import { IoFolderOpenOutline, IoImagesOutline } from 'react-icons/io5';
import Button from './ui/button';
import Dialog from './ui/dialog';

interface AddPhotoModalProps {
  isOpen: boolean;
  onClose: () => void;
  onPhotoLibrary: () => void;
  onFileBrowser: () => void;
}

const AddPhotoModal: React.FC<AddPhotoModalProps> = ({ isOpen, onClose, onPhotoLibrary, onFileBrowser }) => {
  const { t } = useTranslation();

  const handleAction = (action: () => void) => {
    onClose();
    action();
  };

  return (
    <Dialog isOpen={isOpen} onClose={onClose} title={t('toolbar.add-photos', 'Add photos')} placement="bottom" closeOnBackdropClick>
      <div className="flex flex-col gap-3">
        <Button variant="primary" size="lg" onClick={() => handleAction(onPhotoLibrary)}>
          <IoImagesOutline size={20} aria-hidden="true" />
          {t('picker.photo-library', 'Photo Library')}
        </Button>
        <Button variant="outline" size="lg" onClick={() => handleAction(onFileBrowser)}>
          <IoFolderOpenOutline size={20} aria-hidden="true" />
          {t('picker.browse-files', 'Browse Files')}
        </Button>
      </div>
    </Dialog>
  );
};

export default AddPhotoModal;

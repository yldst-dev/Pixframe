import React from 'react';
import { useTranslation } from 'react-i18next';
import { IoImagesOutline } from 'react-icons/io5';
import Button from './ui/button';

interface DropZoneProps {
  onRequestAddPhotos: () => void;
}

const DropZone: React.FC<DropZoneProps> = ({ onRequestAddPhotos }) => {
  const { t } = useTranslation();

  return (
    <div className="flex h-full items-center justify-center p-8">
      <div
        onClick={onRequestAddPhotos}
        className="flex w-full max-w-xl cursor-pointer flex-col items-center gap-6 border border-dashed border-muted-foreground/50 bg-background px-8 py-16 text-center transition-colors duration-150 ease-out hover:border-foreground/50"
      >
        <IoImagesOutline size={36} className="text-muted-foreground" aria-hidden="true" />
        <div className="space-y-2">
          <h2 className="text-[20px] font-semibold leading-7">{t('dropzone.title', 'Add your photos')}</h2>
          <p className="text-[13px] leading-5 text-muted-foreground">{t('dropzone.hint', 'Drag, paste, or choose photos from your device.')}</p>
        </div>
        <Button
          variant="primary"
          onClick={(event) => {
            event.stopPropagation();
            onRequestAddPhotos();
          }}
        >
          {t('dropzone.browse', 'Choose files')}
        </Button>
        <p className="text-xs leading-4 text-muted-foreground">{t('dropzone.formats', 'Supports: JPG, PNG, HEIC, and more')}</p>
      </div>
    </div>
  );
};

export default DropZone;

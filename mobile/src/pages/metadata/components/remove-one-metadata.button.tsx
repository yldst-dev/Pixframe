import type React from 'react';
import { useTranslation } from 'react-i18next';
import { IoTrashOutline } from 'react-icons/io5';
import IconButton from '../../../components/ui/icon-button';
import { useSettingsStore } from '../../../stores/settings-store';

interface RemoveOneMetadataButtonProps {
  index: number;
  name: string;
}

const RemoveOneMetadataButton: React.FC<RemoveOneMetadataButtonProps> = ({ index, name }) => {
  const { t } = useTranslation();

  const handleRemove = () => {
    const { overridableMetadata, setOverridableMetadata, overrideMetadataIndex, setOverrideMetadataIndex } = useSettingsStore.getState();
    setOverridableMetadata(overridableMetadata.filter((_, i) => i !== index));

    if (overrideMetadataIndex === null) return;
    if (overrideMetadataIndex === index) {
      setOverrideMetadataIndex(null);
    } else if (overrideMetadataIndex > index) {
      setOverrideMetadataIndex(overrideMetadataIndex - 1);
    }
  };

  return (
    <IconButton size="lg" aria-label={t('metadata.delete-preset', 'Delete preset {{name}}', { name, interpolation: { escapeValue: false } })} onClick={handleRemove} className="active:text-destructive">
      <IoTrashOutline size={18} aria-hidden="true" />
    </IconButton>
  );
};

export default RemoveOneMetadataButton;

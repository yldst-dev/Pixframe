import { useTranslation } from 'react-i18next';
import { IoAddOutline } from 'react-icons/io5';
import Button from '../../../components/ui/button';
import { useUIStore } from '../../../stores/ui-store';

const AddOverridableMetadataButton = () => {
  const { t } = useTranslation();
  const setAddOverridableMetadataPopup = useUIStore((state) => state.setAddOverridableMetadataPopup);

  return (
    <Button variant="primary" size="lg" onClick={() => setAddOverridableMetadataPopup(true)}>
      <IoAddOutline size={20} aria-hidden="true" />
      {t('root.settings.create-metadata', 'Create Metadata')}
    </Button>
  );
};

export default AddOverridableMetadataButton;

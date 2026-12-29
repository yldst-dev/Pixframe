import { useTranslation } from 'react-i18next';
import Section from '../../components/ui/section';
import { useSettingsStore } from '../../stores/settings-store';
import PageShell from '../page-shell';
import AddOverridableMetadataButton from './components/add-overridable-metadata.button';
import AddOverrideMetadataPopup from './components/add-override-metadata.popup';
import OverridableMetadataList from './components/overridable-metadata.list-item';

const MetadataPage = () => {
  const { t } = useTranslation();
  const presetCount = useSettingsStore((state) => state.overridableMetadata.length);

  return (
    <PageShell title={t('root.settings.create-metadata', 'Create Metadata')}>
      <Section
        title={t('metadata.presets', 'Presets')}
        description={t('metadata.presets-description', 'Saved camera details that replace the values read from your photos while a preset is in use.')}
        count={presetCount}
      >
        <OverridableMetadataList />
        <div>
          <AddOverridableMetadataButton />
        </div>
      </Section>
      <AddOverrideMetadataPopup />
    </PageShell>
  );
};

export default MetadataPage;

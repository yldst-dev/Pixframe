import { useTranslation } from 'react-i18next';
import Button from '../../../components/ui/button';
import { useSettingsStore } from '../../../stores/settings-store';
import RemoveOneMetadataButton from './remove-one-metadata.button';

const OverridableMetadataList = () => {
  const { t } = useTranslation();
  const overridableMetadata = useSettingsStore((state) => state.overridableMetadata);
  const overrideMetadataIndex = useSettingsStore((state) => state.overrideMetadataIndex);
  const setOverrideMetadataIndex = useSettingsStore((state) => state.setOverrideMetadataIndex);

  if (overridableMetadata.length === 0) {
    return <p className="border border-dashed border-input px-4 py-6 text-center text-[13px] leading-5 text-muted-foreground">{t('metadata.empty', 'No presets yet')}</p>;
  }

  return (
    <ul className="border border-border">
      {overridableMetadata.map((metadata, index) => {
        const isInUse = index === overrideMetadataIndex;
        const summary = [metadata.make, metadata.model, metadata.lensModel, metadata.focalLength, metadata.focalLengthIn35mm, metadata.fNumber, metadata.iso, metadata.exposureTime, metadata.takenAt]
          .filter(Boolean)
          .join(' · ');

        return (
          <li key={`${metadata.name}-${index}`} className="flex min-h-16 items-center gap-3 border-b border-border py-2 pl-4 pr-2 last:border-b-0">
            <div className="min-w-0 flex-1">
              <p className="truncate text-[13px] font-semibold leading-5">{metadata.name}</p>
              {summary && <p className="line-clamp-2 break-words text-xs leading-4 text-muted-foreground">{summary}</p>}
            </div>
            <Button variant={isInUse ? 'primary' : 'outline'} size="lg" aria-pressed={isInUse} onClick={() => setOverrideMetadataIndex(isInUse ? null : index)}>
              {isInUse ? t('metadata.in-use', 'In use') : t('metadata.use', 'Use')}
            </Button>
            <RemoveOneMetadataButton index={index} name={metadata.name} />
          </li>
        );
      })}
    </ul>
  );
};

export default OverridableMetadataList;

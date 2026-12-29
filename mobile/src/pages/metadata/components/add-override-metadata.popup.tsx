import React, { useRef, useState } from 'react';
import { useTranslation } from 'react-i18next';
import Button from '../../../components/ui/button';
import Dialog from '../../../components/ui/dialog';
import Field from '../../../components/ui/field';
import TextField from '../../../components/ui/text-field';
import { useSettingsStore } from '../../../stores/settings-store';
import { useUIStore } from '../../../stores/ui-store';

type MetadataValues = Record<'name' | 'make' | 'model' | 'lensModel' | 'focalLength' | 'focalLengthIn35mm' | 'fNumber' | 'iso' | 'exposureTime' | 'takenAt', string>;

const EMPTY_VALUES: MetadataValues = { name: '', make: '', model: '', lensModel: '', focalLength: '', focalLengthIn35mm: '', fNumber: '', iso: '', exposureTime: '', takenAt: '' };

interface MetadataFormProps {
  nameInputRef: React.RefObject<HTMLInputElement | null>;
  onClose: () => void;
}

const MetadataForm: React.FC<MetadataFormProps> = ({ nameInputRef, onClose }) => {
  const { t } = useTranslation();
  const overridableMetadata = useSettingsStore((state) => state.overridableMetadata);
  const [values, setValues] = useState<MetadataValues>(EMPTY_VALUES);

  const trimmedName = values.name.trim();
  const isDuplicate = overridableMetadata.some((metadata) => metadata.name === trimmedName);
  const canCreate = trimmedName !== '' && !isDuplicate;

  const update = (key: keyof MetadataValues) => (value: string) => setValues((previous) => ({ ...previous, [key]: value }));
  const example = (value: string) => t('metadata.example', 'e.g. {{value}}', { value, interpolation: { escapeValue: false } });

  const handleSubmit = (event: React.FormEvent) => {
    event.preventDefault();
    if (!canCreate) return;
    const { overridableMetadata, setOverridableMetadata } = useSettingsStore.getState();
    setOverridableMetadata([...overridableMetadata, { ...values, name: trimmedName }]);
    onClose();
  };

  return (
    <form onSubmit={handleSubmit} className="flex flex-col gap-4">
      <Field label={`${t('name', 'Name')} *`} help={isDuplicate ? t('metadata.name-exists', 'A preset with this name already exists.') : undefined}>
        {({ id, describedBy }) => <TextField id={id} describedBy={describedBy} inputRef={nameInputRef} value={values.name} onChange={update('name')} />}
      </Field>
      <Field label={t('make', 'Camera maker')}>{({ id }) => <TextField id={id} value={values.make} onChange={update('make')} />}</Field>
      <Field label={t('model', 'Camera model')}>{({ id }) => <TextField id={id} value={values.model} onChange={update('model')} />}</Field>
      <Field label={t('lens', 'Lens model')}>{({ id }) => <TextField id={id} value={values.lensModel} onChange={update('lensModel')} />}</Field>
      <Field label={t('focal', 'Focal length')}>{({ id }) => <TextField id={id} placeholder={example('35mm')} value={values.focalLength} onChange={update('focalLength')} />}</Field>
      <Field label={t('focal-35mm', 'Focal length 35mm')}>
        {({ id }) => <TextField id={id} placeholder={example('50mm')} value={values.focalLengthIn35mm} onChange={update('focalLengthIn35mm')} />}
      </Field>
      <Field label={t('aperture', 'Aperture')}>{({ id }) => <TextField id={id} placeholder={example('F2.8')} value={values.fNumber} onChange={update('fNumber')} />}</Field>
      <Field label={t('iso', 'ISO')}>{({ id }) => <TextField id={id} placeholder={example('ISO1200')} value={values.iso} onChange={update('iso')} />}</Field>
      <Field label={t('shutter', 'Shutter speed')}>{({ id }) => <TextField id={id} placeholder={example('1/200s')} value={values.exposureTime} onChange={update('exposureTime')} />}</Field>
      <Field label={t('taken-at', 'Taken at')}>{({ id }) => <TextField id={id} placeholder={example('2024-05-06T08:35:38.223+09:00')} value={values.takenAt} onChange={update('takenAt')} />}</Field>
      <div className="flex justify-end gap-2 pt-2">
        <Button variant="outline" size="lg" onClick={onClose}>
          {t('common.cancel', 'Cancel')}
        </Button>
        <Button type="submit" variant="primary" size="lg" disabled={!canCreate}>
          {t('root.settings.create-metadata', 'Create Metadata')}
        </Button>
      </div>
    </form>
  );
};

const AddOverrideMetadataPopup = () => {
  const { t } = useTranslation();
  const isOpen = useUIStore((state) => state.addOverridableMetadataPopup);
  const setAddOverridableMetadataPopup = useUIStore((state) => state.setAddOverridableMetadataPopup);
  const nameInputRef = useRef<HTMLInputElement>(null);
  const close = () => setAddOverridableMetadataPopup(false);

  return (
    <Dialog isOpen={isOpen} onClose={close} title={t('root.settings.create-metadata', 'Create Metadata')} className="max-w-lg" initialFocusRef={nameInputRef}>
      <MetadataForm nameInputRef={nameInputRef} onClose={close} />
    </Dialog>
  );
};

export default AddOverrideMetadataPopup;

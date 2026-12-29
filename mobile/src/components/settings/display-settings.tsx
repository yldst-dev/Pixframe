import React from 'react';
import { useTranslation } from 'react-i18next';
import { useNavigate } from 'react-router-dom';
import { useSettingsStore } from '../../stores/settings-store';
import Button from '../ui/button';
import Field from '../ui/field';
import Section from '../ui/section';
import SelectField from '../ui/select-field';
import TextField, { NumberField } from '../ui/text-field';
import Toggle from '../ui/toggle';

const DATE_NOTATIONS = [
  'empty',
  'Jan 1, 2001',
  '2001/01/01 01:01:01',
  '2001-01-01 01:01:01',
  '2001年01月01日 01時01分',
  '2001년 01월 01일 01시 01분',
  '2001/01/01',
  '2001-01-01',
  '2001年01月01日',
  '2001년 01월 01일',
];

type FocalMode = '35mm' | 'actual' | 'ratio';

const DisplaySettings: React.FC = () => {
  const { t } = useTranslation();
  const navigate = useNavigate();
  const {
    showCameraMaker,
    setShowCameraMaker,
    showCameraModel,
    setShowCameraModel,
    showLensModel,
    setShowLensModel,
    overrideCameraMaker,
    setOverrideCameraMaker,
    overrideCameraModel,
    setOverrideCameraModel,
    overrideLensModel,
    setOverrideLensModel,
    overrideMetadataIndex,
    overridableMetadata,
    setOverrideMetadataIndex,
    dateNotation,
    setDateNotation,
    focalLength35mmMode,
    setFocalLength35mmMode,
    focalLengthRatioMode,
    setFocalLengthRatioMode,
    focalLengthRatio,
    setFocalLengthRatio,
    disableExposureMeter,
    setDisableExposureMeter,
  } = useSettingsStore();

  const activePreset = overrideMetadataIndex !== null ? overridableMetadata[overrideMetadataIndex] ?? null : null;
  const focalMode: FocalMode = focalLengthRatioMode ? 'ratio' : focalLength35mmMode ? '35mm' : 'actual';
  const overridePlaceholder = t('display.override-placeholder', 'Use the value from the photo');

  const handleFocalMode = (mode: string) => {
    setFocalLengthRatioMode(mode === 'ratio');
    if (mode !== 'ratio') setFocalLength35mmMode(mode === '35mm');
  };

  const handlePresetChange = (value: string) => {
    if (value === '') {
      setOverrideMetadataIndex(null);
      return;
    }
    const index = Number.parseInt(value, 10);
    if (Number.isInteger(index) && index >= 0 && index < overridableMetadata.length) {
      setOverrideMetadataIndex(index);
    }
  };

  const presetOptions = [
    { value: '', label: t('display.preset-none', 'None (use photo EXIF)') },
    ...overridableMetadata.map((preset, index) => ({ value: String(index), label: preset.name })),
  ];

  const dateOptions = (DATE_NOTATIONS.includes(dateNotation) ? DATE_NOTATIONS : [...DATE_NOTATIONS, dateNotation]).map((value) => ({
    value,
    label: value === 'empty' ? t('display.date-notation-none', 'Do not show the date') : value,
  }));

  return (
    <div>
      {activePreset && (
        <div className="mb-5 space-y-2 border border-border bg-muted p-3">
          <div className="min-w-0">
            <p className="truncate text-[13px] font-semibold leading-5 text-foreground">
              {t('display.active-preset', 'Active preset: {{name}}', { name: activePreset.name, interpolation: { escapeValue: false } })}
            </p>
            <p className="text-[12px] leading-4 text-muted-foreground">
              {t('display.active-preset-help', 'Preset values override the photo EXIF and text fields below.')}
            </p>
          </div>
          <div className="flex flex-wrap gap-2">
            <Button variant="outline" size="sm" onClick={() => setOverrideMetadataIndex(null)}>
              {t('display.preset-turn-off', 'Turn off')}
            </Button>
            <Button variant="ghost" size="sm" onClick={() => navigate('/metadata')}>
              {t('display.preset-manage', 'Manage presets')}
            </Button>
          </div>
        </div>
      )}

      <Section title={t('display.section-camera', 'Camera info')}>
        <Toggle checked={showCameraMaker} onChange={setShowCameraMaker} label={t('export.show-camera-maker', 'Show camera maker')} />
        <Toggle checked={showCameraModel} onChange={setShowCameraModel} label={t('export.show-camera-model', 'Show camera model')} />
        <Toggle checked={showLensModel} onChange={setShowLensModel} label={t('export.show-lens-model', 'Show lens model')} />
      </Section>

      <Section
        title={t('display.section-override', 'Replace text')}
        description={t('display.override-help', 'Replaces the value read from the photo. Leave empty to keep the original.')}
        action={
          <Button variant="ghost" size="sm" onClick={() => navigate('/metadata')}>
            {t('display.preset-manage', 'Manage presets')}
          </Button>
        }
      >
        {overridableMetadata.length > 0 && (
          <Field label={t('app.metadata-presets', 'Camera info presets')}>
            {({ id }) => <SelectField id={id} value={overrideMetadataIndex !== null ? String(overrideMetadataIndex) : ''} options={presetOptions} onChange={handlePresetChange} />}
          </Field>
        )}
        <Field label={t('root.settings.override-camera-maker', 'Camera maker')}>
          {({ id }) => <TextField id={id} value={overrideCameraMaker} commitDelayMs={300} clearable onChange={setOverrideCameraMaker} placeholder={overridePlaceholder} />}
        </Field>
        <Field label={t('root.settings.override-camera-model', 'Camera model')}>
          {({ id }) => <TextField id={id} value={overrideCameraModel} commitDelayMs={300} clearable onChange={setOverrideCameraModel} placeholder={overridePlaceholder} />}
        </Field>
        <Field label={t('root.settings.override-lens-model', 'Lens model')}>
          {({ id }) => <TextField id={id} value={overrideLensModel} commitDelayMs={300} clearable onChange={setOverrideLensModel} placeholder={overridePlaceholder} />}
        </Field>
      </Section>

      <Section title={t('display.section-date', 'Date')}>
        <Field label={t('root.settings.date-notation', 'Date notation')}>{({ id }) => <SelectField id={id} value={dateNotation} options={dateOptions} onChange={setDateNotation} />}</Field>
      </Section>

      <Section title={t('display.section-exposure', 'Exposure info')}>
        <Field label={t('display.focal-length', 'Focal length')}>
          {({ id }) => (
            <SelectField
              id={id}
              value={focalMode}
              onChange={handleFocalMode}
              options={[
                { value: '35mm', label: t('display.focal-35mm', '35 mm equivalent') },
                { value: 'actual', label: t('display.focal-actual', 'Actual (as recorded)') },
                { value: 'ratio', label: t('display.focal-ratio', 'Multiply by crop factor') },
              ]}
            />
          )}
        </Field>

        {focalMode === 'ratio' && (
          <Field label={t('root.settings.focal-length-ratio', 'Crop factor')} help={t('display.crop-factor-help', 'Full frame 1, APS-C 1.5, Canon APS-C 1.6, Four Thirds 2, 1-inch 2.7')}>
            {({ id, describedBy }) => <NumberField id={id} describedBy={describedBy} integer={false} step={0.1} min={0.1} value={focalLengthRatio} onCommit={setFocalLengthRatio} suffix="×" />}
          </Field>
        )}

        <Toggle
          checked={disableExposureMeter}
          onChange={setDisableExposureMeter}
          label={t('root.settings.disable-exposure-meter', 'Hide exposure meter')}
          description={t('display.hide-exposure-help', 'Leaves out ISO, shutter speed, aperture and focal length.')}
        />
      </Section>
    </div>
  );
};

export default DisplaySettings;

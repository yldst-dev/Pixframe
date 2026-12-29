import React from 'react';
import { useTranslation } from 'react-i18next';
import { useSettingsStore } from '../../stores/settings-store';
import Field from '../ui/field';
import SegmentedControl from '../ui/segmented-control';
import Section from '../ui/section';
import SelectField from '../ui/select-field';
import Slider from '../ui/slider';
import TextField, { NumberField } from '../ui/text-field';
import Toggle from '../ui/toggle';

const FIX_IMAGE_WIDTH_MIN = 100;
const FIX_IMAGE_WIDTH_MAX = 4000;

const ASPECT_RATIOS = ['free', '1:1', '4:5', '9:16', '5:4', '16:9'];
const WIDTH_PRESETS = [1080, 1920, 2560, 3840];
const FORMAT_OPTIONS = [
  { value: 'jpeg', label: 'JPEG' },
  { value: 'png', label: 'PNG' },
];

const ExportSettings: React.FC = () => {
  const { t } = useTranslation();
  const {
    exportToJpeg,
    setExportToJpeg,
    quality,
    setQuality,
    enableFixImageWidth,
    setEnableFixImageWidth,
    fixImageWidth,
    setFixImageWidth,
    ratio,
    setRatio,
    notCroppedMode,
    setNotCroppedMode,
    maintainExif,
    setMaintainExif,
    fixWatermark,
    setFixWatermark,
    watermark,
    setWatermark,
  } = useSettingsStore();

  const isFreeRatio = ratio === 'free';
  const ratioOptions = (ASPECT_RATIOS.includes(ratio) ? ASPECT_RATIOS : [...ASPECT_RATIOS, ratio]).map((value) => ({
    value,
    label: value === 'free' ? t('output.ratio-free', 'Free (keep original)') : value,
  }));

  const maintainExifDescription = !maintainExif
    ? t('export.maintain-exif.description.off', 'Original metadata including location (GPS) will be removed.')
    : exportToJpeg
      ? t('export.maintain-exif.description.on', 'Original metadata including location (GPS) will be preserved.')
      : t('export.maintain-exif.description.png', 'Original metadata will be written to the PNG eXIf chunk. Some viewers may show limited details.');

  return (
    <div>
      <Section title={t('output.section-format', 'Format and quality')}>
        <Field label={t('export.format.type', 'File format')}>
          {({ labelId }) => <SegmentedControl ariaLabelledBy={labelId} options={FORMAT_OPTIONS} value={exportToJpeg ? 'jpeg' : 'png'} onChange={(value) => setExportToJpeg(value === 'jpeg')} />}
        </Field>

        <Field label={t('export.quality', 'Quality')} help={exportToJpeg ? t('export.quality.description', 'Higher quality = larger file size') : t('output.quality-png-note', 'PNG is lossless, so quality does not apply.')}>
          {({ id, labelId, describedBy }) => (
            <div className="flex items-center gap-3">
              <Slider aria-labelledby={labelId} min={0.1} max={1} step={0.05} value={quality} onChange={setQuality} disabled={!exportToJpeg} className="min-w-0 flex-1" />
              <NumberField id={id} describedBy={describedBy} className="w-24 shrink-0" suffix="%" min={10} max={100} value={Math.round(quality * 100)} disabled={!exportToJpeg} onCommit={(value) => setQuality(value / 100)} />
            </div>
          )}
        </Field>
      </Section>

      <Section title={t('output.section-size', 'Size and shape')}>
        <Toggle checked={enableFixImageWidth} onChange={setEnableFixImageWidth} label={t('export.width.enable', 'Fixed width')} description={t('output.fixed-width-help', 'Resizes the longer side of every photo.')} />

        {enableFixImageWidth && (
          <Field label={t('root.settings.image-width', 'Image width (px)')} help={t('export.width.range', 'Range: 100 to 4000 px (recommended: 1920 px)')}>
            {({ id, describedBy }) => (
              <div className="flex flex-col gap-2">
                <NumberField id={id} describedBy={describedBy} suffix="px" min={FIX_IMAGE_WIDTH_MIN} max={FIX_IMAGE_WIDTH_MAX} value={fixImageWidth} onCommit={setFixImageWidth} />
                <SegmentedControl
                  size="sm"
                  ariaLabel={t('output.width-presets', 'Width presets')}
                  value={String(fixImageWidth)}
                  options={WIDTH_PRESETS.map((width) => ({ value: String(width), label: String(width) }))}
                  onChange={(value) => setFixImageWidth(Number(value))}
                />
              </div>
            )}
          </Field>
        )}

        <Field label={t('output.aspect-ratio', 'Aspect ratio')}>{({ id }) => <SelectField id={id} value={ratio} options={ratioOptions} onChange={setRatio} />}</Field>

        <Toggle
          checked={!notCroppedMode}
          onChange={(checked) => setNotCroppedMode(!checked)}
          disabled={isFreeRatio}
          label={t('output.crop-to-fill', 'Crop to fill')}
          description={isFreeRatio ? t('output.crop-needs-ratio', 'Pick an aspect ratio to use this option.') : t('output.crop-to-fill-help', 'On: the photo fills the frame and the overflow is cropped. Off: the whole photo stays visible.')}
        />
      </Section>

      <Section title={t('output.section-metadata', 'Metadata')}>
        <Toggle checked={maintainExif} onChange={setMaintainExif} label={t('export.maintain-exif', 'Keep original EXIF data')} description={maintainExifDescription} />
      </Section>

      <Section title={t('output.section-watermark', 'Watermark')}>
        <Toggle checked={fixWatermark} onChange={setFixWatermark} label={t('root.settings.fix-watermark', 'Add watermark')} />
        {fixWatermark && (
          <Field label={t('root.settings.watermark', 'Watermark text')}>
            {({ id }) => <TextField id={id} value={watermark} commitDelayMs={300} clearable onChange={setWatermark} placeholder={t('output.watermark-placeholder', 'Text to stamp on every photo')} />}
          </Field>
        )}
      </Section>
    </div>
  );
};

export default ExportSettings;

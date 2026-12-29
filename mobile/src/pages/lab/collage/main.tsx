import { useEffect, useState } from 'react';
import { useTranslation } from 'react-i18next';
import Field from '../../../components/ui/field';
import Section from '../../../components/ui/section';
import SegmentedControl from '../../../components/ui/segmented-control';
import TextField, { NumberField } from '../../../components/ui/text-field';
import AddPhotoButton from './components/add-photo.button';
import AddedPhotoListItem from './components/added-photo.list-item';
import DownloadPhotoButton from './components/download-photo.button';
import Loading from './components/loading';
import { useStore } from './store';

const HEX_PATTERN = /^#(?:[0-9a-f]{3}|[0-9a-f]{6})$/i;
const RATIO_PRESETS = ['1:1', '4:5', '3:4', '9:16', '16:9'] as const;
type RatioPreset = (typeof RATIO_PRESETS)[number];

const toColorInputValue = (value: string): string => {
  if (/^#[0-9a-f]{6}$/i.test(value)) return value.toLowerCase();
  const short = /^#([0-9a-f])([0-9a-f])([0-9a-f])$/i.exec(value);
  return short ? `#${short[1]}${short[1]}${short[2]}${short[2]}${short[3]}${short[3]}`.toLowerCase() : '#ffffff';
};

const Collage = () => {
  const { t } = useTranslation();
  const {
    photos,
    backgroundColor,
    ratio,
    numberOfRow,
    numberOfColumn,
    paddingTop,
    paddingBottom,
    paddingLeft,
    paddingRight,
    marginEach,
    setBackgroundColor,
    setRatio,
    setNumberOfRow,
    setNumberOfColumn,
    setPaddingTop,
    setPaddingBottom,
    setPaddingLeft,
    setPaddingRight,
    setMarginEach,
  } = useStore();
  const [colorDraft, setColorDraft] = useState(backgroundColor);

  useEffect(() => {
    setColorDraft(backgroundColor);
  }, [backgroundColor]);

  const bgLabel = t('lab.background-color', 'Background color');

  return (
    <>
      <Section title={t('lab.collage', 'Collage')} description={t('lab.collage-description', 'Create a collage with multiple photos.')} count={photos.length}>
        <AddedPhotoListItem />
        <div className="flex flex-wrap gap-2">
          <AddPhotoButton />
          <DownloadPhotoButton />
        </div>
      </Section>

      <Section title={t('lab.options', 'Options')} description={t('lab.collage-options', 'You can set the top, bottom, left, and right margins and the space between photos.')}>
        <Field label={bgLabel}>
          {({ id }) => (
            <div className="flex items-center gap-2">
              <label className="relative h-11 w-11 shrink-0 border border-input has-[:focus-visible]:ring-2 has-[:focus-visible]:ring-ring has-[:focus-visible]:ring-offset-2 has-[:focus-visible]:ring-offset-background">
                <input
                  type="color"
                  aria-label={t('theme.option-color-picker', '{{label}} color picker', { label: bgLabel })}
                  value={toColorInputValue(backgroundColor)}
                  onChange={(event) => setBackgroundColor(event.target.value)}
                  className="absolute inset-0 h-full w-full cursor-pointer opacity-0"
                />
                <span className="block h-full w-full" style={{ backgroundColor: HEX_PATTERN.test(colorDraft) ? colorDraft : backgroundColor }} />
              </label>
              <TextField
                id={id}
                value={colorDraft}
                placeholder={t('theme.option.color.placeholder', 'HEX color (e.g. #ffffff)')}
                onChange={(next) => {
                  setColorDraft(next);
                  if (HEX_PATTERN.test(next)) setBackgroundColor(next);
                }}
                onBlur={() => setColorDraft(backgroundColor)}
              />
            </div>
          )}
        </Field>
        <Field label={t('lab.ratio', 'Aspect ratio')} help={t('lab.ratio-help', 'width:height, for example 4:5')}>
          {({ id, describedBy }) => (
            <div className="flex flex-col gap-2">
              <TextField id={id} describedBy={describedBy} value={ratio} onChange={setRatio} />
              <SegmentedControl
                size="sm"
                ariaLabel={t('lab.ratio-presets', 'Aspect ratio presets')}
                value={RATIO_PRESETS.includes(ratio.trim() as RatioPreset) ? (ratio.trim() as RatioPreset) : null}
                options={RATIO_PRESETS.map((preset) => ({ value: preset, label: preset }))}
                onChange={setRatio}
              />
            </div>
          )}
        </Field>
        <div className="grid grid-cols-2 gap-4">
          <Field label={t('lab.rows', 'Rows')}>{({ id }) => <NumberField id={id} value={numberOfRow} min={1} onCommit={setNumberOfRow} />}</Field>
          <Field label={t('lab.columns', 'Columns')}>{({ id }) => <NumberField id={id} value={numberOfColumn} min={1} onCommit={setNumberOfColumn} />}</Field>
          <Field label={t('lab.padding-top', 'Top padding')}>{({ id }) => <NumberField id={id} value={paddingTop} min={0} suffix="px" onCommit={setPaddingTop} />}</Field>
          <Field label={t('lab.padding-bottom', 'Bottom padding')}>{({ id }) => <NumberField id={id} value={paddingBottom} min={0} suffix="px" onCommit={setPaddingBottom} />}</Field>
          <Field label={t('lab.padding-left', 'Left padding')}>{({ id }) => <NumberField id={id} value={paddingLeft} min={0} suffix="px" onCommit={setPaddingLeft} />}</Field>
          <Field label={t('lab.padding-right', 'Right padding')}>{({ id }) => <NumberField id={id} value={paddingRight} min={0} suffix="px" onCommit={setPaddingRight} />}</Field>
          <Field label={t('lab.margin-each', 'Space between photos')} className="col-span-2">
            {({ id }) => <NumberField id={id} value={marginEach} min={0} suffix="px" onCommit={setMarginEach} />}
          </Field>
        </div>
      </Section>

      <Loading />
    </>
  );
};

export default Collage;

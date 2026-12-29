import React, { useEffect, useRef, useState } from 'react';
import { useTranslation } from 'react-i18next';
import Field from '../ui/field';
import SelectField from '../ui/select-field';
import Slider from '../ui/slider';
import TextField, { NumberField } from '../ui/text-field';
import Toggle from '../ui/toggle';
import { NumberThemeOption, RangeSliderThemeOption, SelectThemeOption, ThemeOption } from '../../types';

export type OptionValue = string | number | boolean;

const TEMPLATE_TAGS: { tag: string; fallback: string }[] = [
  { tag: 'MAKER', fallback: 'Maker' },
  { tag: 'BODY', fallback: 'Model' },
  { tag: 'LENS', fallback: 'Lens' },
  { tag: 'ISO', fallback: 'ISO' },
  { tag: 'MM', fallback: 'Focal' },
  { tag: 'F', fallback: 'Aperture' },
  { tag: 'SEC', fallback: 'Shutter' },
  { tag: 'TAKEN_AT', fallback: 'Date' },
];
const HEX_PATTERN = /^#(?:[0-9a-f]{3}|[0-9a-f]{6})$/i;
const UNIT_OR_RANGE_PATTERN = /^(?:px|[\d.]+\s*[-~]\s*[\d.]+)$/i;
const TRANSLATED_SELECT_VALUES = new Set(['center', 'right', 'left', 'normal', 'italic']);
const FONT_LABELS: Record<string, string> = {
  Barlow: 'Barlow',
  pretendard: 'Pretendard Variable',
  'din-alternate-bold': 'DIN Alternate Bold',
  'digital-7': 'Digital-7',
  poxel: 'Poxel',
};

const CONTEXTUAL_TEMPLATE_LABELS: Record<string, Record<string, [string, string]>> = {
  Strap: {
    TEMPLATE1: ['theme.option-label.strap-template1', 'Top left (exposure)'],
    TEMPLATE2: ['theme.option-label.strap-template2', 'Top right (camera)'],
    TEMPLATE3: ['theme.option-label.strap-template3', 'Bottom left (date)'],
    TEMPLATE4: ['theme.option-label.strap-template4', 'Bottom right (lens)'],
  },
  'Two line': {
    TEMPLATE1: ['theme.option-label.two-line-template1', 'First line'],
    TEMPLATE2: ['theme.option-label.two-line-template2', 'Second line'],
  },
};

const slugify = (id: string): string => id.toLowerCase().replace(/_/g, '-');

const capitalize = (text: string): string => text.charAt(0).toUpperCase() + text.slice(1);

const humanize = (id: string): string => capitalize(id.toLowerCase().replace(/_/g, ' ').replace(/([a-z])(\d)/g, '$1 $2'));

const toNumber = (value: OptionValue | undefined, fallback: number): number => {
  const parsed = typeof value === 'number' ? value : Number(value);
  return Number.isFinite(parsed) ? parsed : fallback;
};

const resolveNumberBounds = (option: NumberThemeOption): { min?: number; max?: number } => {
  if (option.min !== undefined || option.max !== undefined) {
    return { min: option.min, max: option.max };
  }
  if (option.id === 'SHADOW_SIZE') {
    return { min: 0, max: 100 };
  }
  if (option.id.startsWith('PADDING_')) {
    return { min: 0, max: 2000 };
  }
  if (option.id === 'FONT_SIZE' || option.id.endsWith('_SIZE')) {
    return { min: 10, max: 400 };
  }
  return { min: 0 };
};

const toColorInputValue = (value: string): string => {
  if (/^#[0-9a-f]{6}$/i.test(value)) return value.toLowerCase();
  const short = /^#([0-9a-f])([0-9a-f])([0-9a-f])$/i.exec(value);
  return short ? `#${short[1]}${short[1]}${short[2]}${short[2]}${short[3]}${short[3]}`.toLowerCase() : '#000000';
};

interface ColorFieldProps {
  id: string;
  value: string;
  onChange: (value: string) => void;
  ariaLabel: string;
  describedBy?: string;
}

const ColorField: React.FC<ColorFieldProps> = ({ id, value, onChange, ariaLabel, describedBy }) => {
  const { t } = useTranslation();
  const [draft, setDraft] = useState(value);

  useEffect(() => {
    setDraft(value);
  }, [value]);

  return (
    <div className="flex items-center gap-2">
      <label className="relative h-11 w-11 shrink-0 border border-input has-[:focus-visible]:ring-2 has-[:focus-visible]:ring-ring has-[:focus-visible]:ring-offset-2 has-[:focus-visible]:ring-offset-background">
        <input type="color" aria-label={ariaLabel} value={toColorInputValue(value)} onChange={(event) => onChange(event.target.value)} className="absolute inset-0 h-full w-full cursor-pointer opacity-0" />
        <span className="block h-full w-full" style={{ backgroundColor: HEX_PATTERN.test(draft) ? draft : value }} />
      </label>
      <TextField
        id={id}
        value={draft}
        describedBy={describedBy}
        placeholder={t('theme.option.color.placeholder', 'HEX color (e.g. #ffffff)')}
        onChange={(next) => {
          setDraft(next);
          if (HEX_PATTERN.test(next)) onChange(next);
        }}
        onBlur={() => setDraft(value)}
      />
    </div>
  );
};

interface TemplateBuilderProps {
  id: string;
  value: string;
  onChange: (value: string) => void;
  describedBy?: string;
}

const TemplateBuilder: React.FC<TemplateBuilderProps> = ({ id, value, onChange, describedBy }) => {
  const { t } = useTranslation();
  const inputRef = useRef<HTMLInputElement>(null);

  const toggleTag = (tag: string) => {
    const token = `{${tag}}`;
    if (value.includes(token)) {
      onChange(value.split(token).join('').replace(/\s{2,}/g, ' ').trim());
      return;
    }

    const input = inputRef.current;
    const isFocused = document.activeElement === input;
    const start = isFocused && input?.selectionStart !== null && input?.selectionStart !== undefined ? input.selectionStart : value.length;
    const end = isFocused && input?.selectionEnd !== null && input?.selectionEnd !== undefined ? input.selectionEnd : value.length;
    onChange(value.slice(0, start) + token + value.slice(end));
    if (isFocused) {
      requestAnimationFrame(() => {
        input?.focus();
        input?.setSelectionRange(start + token.length, start + token.length);
      });
    }
  };

  return (
    <div className="flex flex-col gap-2">
      <TextField id={id} inputRef={inputRef} value={value} onChange={onChange} describedBy={describedBy} clearable placeholder={t('theme.option.text.template', 'EXIF template (e.g. {MAKER}{BODY}{LENS})')} />
      <div className="flex flex-wrap gap-1.5">
        {TEMPLATE_TAGS.map(({ tag, fallback }) => {
          const isIncluded = value.includes(`{${tag}}`);
          const tagLabel = t(`theme.template-tag.${tag.toLowerCase()}`, fallback);
          return (
            <button
              key={tag}
              type="button"
              aria-pressed={isIncluded}
              aria-label={isIncluded ? t('theme.template-remove', 'Remove {{tag}}', { tag: tagLabel }) : t('theme.template-insert', 'Insert {{tag}}', { tag: tagLabel })}
              onClick={() => toggleTag(tag)}
              className={`h-11 border px-3 text-[12px] leading-4 font-medium transition-colors duration-150 ease-out focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2 focus-visible:ring-offset-background ${
                isIncluded ? 'border-primary bg-primary text-primary-foreground' : 'border-input bg-background text-muted-foreground active:bg-muted active:text-foreground'
              }`}
            >
              {tagLabel}
            </button>
          );
        })}
      </div>
    </div>
  );
};

interface ThemeOptionFieldProps {
  themeName?: string;
  option: ThemeOption;
  value: OptionValue;
  onChange: (id: string, value: OptionValue) => void;
  onCommit: (id: string, value: OptionValue) => void;
}

const ThemeOptionField: React.FC<ThemeOptionFieldProps> = ({ themeName, option, value, onChange, onCommit }) => {
  const { t } = useTranslation();
  const slug = slugify(option.id);
  const contextualLabel = themeName ? CONTEXTUAL_TEMPLATE_LABELS[themeName]?.[option.id] : undefined;
  const label = contextualLabel ? t(contextualLabel[0], contextualLabel[1]) : t(`theme.option-label.${slug}`, humanize(option.id));
  const description = option.description ?? '';

  if (option.type === 'boolean') {
    const helpKey = option.id === 'DARK_MODE' ? 'theme.option.boolean.dark-mode' : `theme.option-help.${slug}`;
    return <Toggle checked={Boolean(value)} onChange={(checked) => onChange(option.id, checked)} label={label} description={description ? t(helpKey, capitalize(description)) : undefined} />;
  }

  if (option.type === 'number') {
    const numberOption = option as NumberThemeOption;
    const bounds = resolveNumberBounds(numberOption);
    const isUnit = description === 'px';
    const help = description && !isUnit && UNIT_OR_RANGE_PATTERN.test(description) ? description : undefined;
    return (
      <Field label={label} help={help}>
        {({ id, describedBy }) => (
          <NumberField
            id={id}
            describedBy={describedBy}
            value={toNumber(value, numberOption.default)}
            min={bounds.min}
            max={bounds.max}
            suffix={isUnit ? 'px' : undefined}
            placeholder={t('theme.option.number.default', 'Enter a number')}
            onCommit={(next) => onCommit(option.id, next)}
          />
        )}
      </Field>
    );
  }

  if (option.type === 'range-slider') {
    const sliderOption = option as RangeSliderThemeOption;
    const step = sliderOption.step ?? 1;
    const decimals = step < 1 ? (String(step).split('.')[1]?.length ?? 0) : 0;
    const current = toNumber(value, sliderOption.default);
    const help = option.id === 'TEXT_ALPHA' ? t('theme.option.range.alpha', '(Opacity: 0 = transparent, 1 = opaque)') : option.id === 'FONT_WEIGHT' ? t('theme.option.range.weight', '(Font weight: 100 = thin, 900 = bold)') : undefined;
    return (
      <Field label={label} help={help} trailing={current.toFixed(decimals)}>
        {({ labelId }) => (
          <Slider aria-labelledby={labelId} min={sliderOption.min} max={sliderOption.max} step={step} value={current} onChange={(next) => onChange(option.id, next)} className="w-full" />
        )}
      </Field>
    );
  }

  if (option.type === 'select') {
    const selectOption = option as SelectThemeOption;
    return (
      <Field label={label}>
        {({ id }) => (
          <SelectField
            id={id}
            value={String(value)}
            options={selectOption.options.map((entry) => ({
              value: entry,
              label: option.id === 'FONT_FAMILY' ? (FONT_LABELS[entry] ?? entry) : TRANSLATED_SELECT_VALUES.has(entry) ? t(`theme.option-value.${entry}`, capitalize(entry)) : entry,
            }))}
            onChange={(next) => onChange(option.id, next)}
          />
        )}
      </Field>
    );
  }

  if (option.type === 'color') {
    return (
      <Field label={label}>
        {({ id, describedBy }) => <ColorField id={id} describedBy={describedBy} ariaLabel={t('theme.option-color-picker', '{{label}} color picker', { label })} value={String(value)} onChange={(next) => onChange(option.id, next)} />}
      </Field>
    );
  }

  const isTemplate = option.id.startsWith('TEMPLATE');
  const placeholders: Record<string, [string, string]> = {
    TEXT: ['theme.option.text.custom', 'Text to show (e.g. Hello World!)'],
    TOP_LABEL: ['theme.option.text.top-label', 'Top label (e.g. @username)'],
    DIVIDER: ['theme.option.text.divider', 'Divider (e.g. ∙ or |)'],
  };
  const [placeholderKey, placeholderDefault] = placeholders[option.id] ?? ['theme.option.text.default', 'Enter text'];

  return (
    <Field label={label}>
      {({ id, describedBy }) =>
        isTemplate ? (
          <TemplateBuilder id={id} describedBy={describedBy} value={String(value)} onChange={(next) => onChange(option.id, next)} />
        ) : (
          <TextField id={id} describedBy={describedBy} value={String(value)} clearable placeholder={t(placeholderKey, placeholderDefault)} onChange={(next) => onChange(option.id, next)} />
        )
      }
    </Field>
  );
};

export default ThemeOptionField;

import React, { useCallback, useEffect, useRef, useState } from 'react';
import { useTranslation } from 'react-i18next';
import { useSettingsStore } from '../../stores/settings-store';
import themes, { useThemeStore } from '../../themes';
import Button from '../ui/button';
import Section from '../ui/section';
import Toggle from '../ui/toggle';
import ThemeIcon from '../theme-icon';
import ThemeOptionField, { OptionValue } from './theme-option-field';
import { useDebouncedOption } from '../../hooks/use-debounced-option';

const THEME_DARK_MODE_SUPPORTED_THEMES = new Set<string>(['Just frame', 'Simple', 'Strap', 'One line', 'Two line', 'Shot on one line', 'Shot on two line', 'Monitor']);

const THEME_DESCRIPTION_DEFAULTS: Record<string, string> = {
  'No frame': 'Original image only, no frame',
  'Just frame': 'Plain frame only',
  Simple: 'Clean minimal style',
  Strap: 'Camera strap design',
  'One line': 'EXIF info on one line',
  'Two line': 'EXIF info on two lines',
  'Shot on one line': "'Shot on' text with one-line EXIF",
  'Shot on two line': "'Shot on' text with two-line EXIF",
  Film: 'Vintage film photo look',
  Monitor: 'Monitor screen design',
  Lightroom: 'Lightroom interface style',
  'Custom One Line': 'Custom one-line text',
  'Custom Two Line': 'Custom two-line text',
  Poster: 'Dramatic poster style',
  Tip: 'Tip-style info display',
  'Cinema Scope': 'Cinemascope aspect ratio',
};

const getEffectiveOptionValue = (themeName: string, themeDarkMode: boolean, optionId: string, rawValue: OptionValue): OptionValue => {
  if (!THEME_DARK_MODE_SUPPORTED_THEMES.has(themeName) || typeof rawValue !== 'string') return rawValue;
  const normalized = rawValue.trim().toLowerCase();
  if (themeName === 'Monitor') {
    if (!themeDarkMode && optionId === 'BACKGROUND_COLOR' && normalized === '#000000') return '#ffffff';
    if (!themeDarkMode && optionId === 'TEXT_COLOR' && normalized === '#ffffff') return '#000000';
    return rawValue;
  }
  if (themeDarkMode && optionId === 'BACKGROUND_COLOR' && normalized === '#ffffff') return '#000000';
  if (themeDarkMode && optionId === 'TEXT_COLOR' && normalized === '#000000') return '#ffffff';
  return rawValue;
};

const PADDING_OPTION_IDS = new Set(['PADDING_TOP', 'PADDING_BOTTOM', 'PADDING_LEFT', 'PADDING_RIGHT']);

type OptionGroup = { kind: 'single'; option: (typeof themes)[number]['options'][number] } | { kind: 'padding-grid'; options: (typeof themes)[number]['options'] };

const groupThemeOptions = (options: (typeof themes)[number]['options']): OptionGroup[] => {
  const groups: OptionGroup[] = [];
  let pendingPadding: (typeof themes)[number]['options'] = [];

  const flushPadding = () => {
    if (pendingPadding.length > 1) {
      groups.push({ kind: 'padding-grid', options: pendingPadding });
    } else if (pendingPadding.length === 1) {
      groups.push({ kind: 'single', option: pendingPadding[0] });
    }
    pendingPadding = [];
  };

  for (const option of options) {
    if (option.type === 'number' && PADDING_OPTION_IDS.has(option.id)) {
      pendingPadding.push(option);
    } else {
      flushPadding();
      groups.push({ kind: 'single', option });
    }
  }
  flushPadding();
  return groups;
};

const SCOPE_SEPARATOR = '::';

const toDefaultEntry = (option: { id: string; default: OptionValue }): [string, OptionValue] => [option.id, option.default];

interface ThemeSettingsProps {
  isMobile?: boolean;
}

interface ThemeListProps {
  selectedName: string;
  onSelect: (name: string) => void;
}

const ThemeList: React.FC<ThemeListProps> = ({ selectedName, onSelect }) => {
  const { t } = useTranslation();
  const rowRefs = useRef<(HTMLButtonElement | null)[]>([]);
  const selectedIndex = Math.max(
    0,
    themes.findIndex((theme) => theme.name === selectedName)
  );
  const [focusIndex, setFocusIndex] = useState(selectedIndex);

  useEffect(() => {
    setFocusIndex(selectedIndex);
  }, [selectedIndex]);

  const handleKeyDown = (event: React.KeyboardEvent<HTMLDivElement>) => {
    const keyToIndex: Record<string, number> = { ArrowRight: focusIndex + 1, ArrowLeft: focusIndex - 1, ArrowDown: focusIndex + 2, ArrowUp: focusIndex - 2, Home: 0, End: themes.length - 1 };
    const next = keyToIndex[event.key];
    if (next === undefined) return;
    event.preventDefault();
    const clamped = Math.min(themes.length - 1, Math.max(0, next));
    setFocusIndex(clamped);
    rowRefs.current[clamped]?.focus();
  };

  const describe = (name: string) => t(`theme.${name.toLowerCase()}.description`, THEME_DESCRIPTION_DEFAULTS[name] ?? '');

  return (
    <div className="space-y-2">
      <div role="listbox" aria-label={t('theme.select', 'Select theme')} onKeyDown={handleKeyDown} className="grid grid-cols-2 gap-px border border-border bg-border">
        {themes.map((theme, index) => {
          const isSelected = theme.name === selectedName;
          return (
            <button
              key={theme.name}
              ref={(element) => {
                rowRefs.current[index] = element;
              }}
              type="button"
              role="option"
              aria-selected={isSelected}
              tabIndex={index === focusIndex ? 0 : -1}
              title={describe(theme.name)}
              onClick={() => onSelect(theme.name)}
              onFocus={() => setFocusIndex(index)}
              className={`flex h-9 min-w-0 items-center gap-2 px-3 text-left transition-colors duration-150 ease-out focus-visible:z-10 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-inset focus-visible:ring-ring ${
                isSelected ? 'bg-primary text-primary-foreground' : 'bg-background text-foreground hover:bg-muted'
              }`}
            >
              <ThemeIcon name={theme.name} size={16} />
              <span className="truncate text-[13px] leading-5 font-semibold">{t(`theme.${theme.name.toLowerCase().replace(/\s+/g, '-')}.name`, theme.name)}</span>
            </button>
          );
        })}
      </div>
      <p className="text-[12px] leading-4 text-muted-foreground">{describe(selectedName)}</p>
    </div>
  );
};

const ThemeSettings: React.FC<ThemeSettingsProps> = ({ isMobile = false }) => {
  const { t } = useTranslation();
  const selectedThemeName = useSettingsStore((state) => state.selectedThemeName);
  const themeDarkMode = useSettingsStore((state) => state.themeDarkMode);
  const setSelectedThemeName = useSettingsStore((state) => state.setSelectedThemeName);
  const setThemeDarkMode = useSettingsStore((state) => state.setThemeDarkMode);
  const themeOptions = useThemeStore((state) => state.option);
  const setOption = useThemeStore((state) => state.setOption);
  const replaceOptions = useThemeStore((state) => state.replaceOptions);
  const selectedTheme = themes.find((theme) => theme.name === selectedThemeName);
  const isDarkModeSupported = THEME_DARK_MODE_SUPPORTED_THEMES.has(selectedThemeName);
  const [localOptions, setLocalOptions] = useState<Map<string, OptionValue>>(new Map());

  const writeOption = useCallback(
    (themeName: string, id: string, value: OptionValue) => {
      if (useSettingsStore.getState().selectedThemeName !== themeName) return;
      setOption(id, value);
      setLocalOptions((previous) => {
        if (previous.get(id) !== value) return previous;
        const next = new Map(previous);
        next.delete(id);
        return next;
      });
    },
    [setOption]
  );

  const commitScopedOption = useCallback(
    (scopedKey: string, value: OptionValue) => {
      const separatorIndex = scopedKey.indexOf(SCOPE_SEPARATOR);
      writeOption(scopedKey.slice(0, separatorIndex), scopedKey.slice(separatorIndex + SCOPE_SEPARATOR.length), value);
    },
    [writeOption]
  );

  const { schedule, cancel } = useDebouncedOption<OptionValue>(commitScopedOption, 300);

  useEffect(() => {
    cancel();
    setLocalOptions(new Map());
  }, [selectedThemeName, cancel]);

  const handleOptionChange = useCallback(
    (id: string, value: OptionValue) => {
      setLocalOptions((previous) => new Map(previous).set(id, value));
      schedule(`${selectedThemeName}${SCOPE_SEPARATOR}${id}`, value);
    },
    [schedule, selectedThemeName]
  );

  const handleOptionCommit = useCallback(
    (id: string, value: OptionValue) => {
      writeOption(selectedThemeName, id, value);
    },
    [writeOption, selectedThemeName]
  );

  const handleThemeSelect = useCallback(
    (themeName: string) => {
      if (themeName === selectedThemeName) return;
      cancel();
      setLocalOptions(new Map());
      const previousIds = selectedTheme?.options.map((option) => option.id) ?? [];
      const nextTheme = themes.find((theme) => theme.name === themeName);
      setSelectedThemeName(themeName);
      if (nextTheme) {
        replaceOptions(previousIds, new Map(nextTheme.options.map(toDefaultEntry)));
      }
    },
    [cancel, replaceOptions, selectedTheme, selectedThemeName, setSelectedThemeName]
  );

  const handleReset = useCallback(() => {
    if (!selectedTheme) return;
    cancel();
    setLocalOptions(new Map());
    replaceOptions(
      selectedTheme.options.map((option) => option.id),
      new Map(selectedTheme.options.map(toDefaultEntry))
    );
  }, [cancel, replaceOptions, selectedTheme]);

  const handleThemeDarkModeChange = useCallback(
    (checked: boolean) => {
      setThemeDarkMode(checked);
      if (!selectedTheme) return;
      const colorDefaults = selectedTheme.options.filter((option) => option.id === 'BACKGROUND_COLOR' || option.id === 'TEXT_COLOR');
      if (colorDefaults.length === 0) return;
      cancel();
      setLocalOptions((previous) => {
        const next = new Map(previous);
        colorDefaults.forEach((option) => next.delete(option.id));
        return next;
      });
      replaceOptions(
        colorDefaults.map((option) => option.id),
        new Map(colorDefaults.map(toDefaultEntry))
      );
    },
    [cancel, replaceOptions, selectedTheme, setThemeDarkMode]
  );

  const visibleOptions = selectedTheme?.options.filter((option) => !(selectedThemeName === 'Strap' && option.id === 'DARK_MODE')) ?? [];
  const optionGroups = groupThemeOptions(visibleOptions);
  const hasCustomOptions = visibleOptions.some((option) => {
    const current = localOptions.get(option.id) ?? themeOptions.get(option.id) ?? option.default;
    return current !== option.default;
  });

  const renderField = (option: (typeof visibleOptions)[number]) => (
    <ThemeOptionField
      key={`${selectedThemeName}${SCOPE_SEPARATOR}${option.id}`}
      themeName={selectedThemeName}
      option={option}
      value={getEffectiveOptionValue(selectedThemeName, themeDarkMode, option.id, localOptions.get(option.id) ?? themeOptions.get(option.id) ?? option.default)}
      onChange={handleOptionChange}
      onCommit={handleOptionCommit}
    />
  );

  return (
    <div>
      {!isMobile && (
        <Section title={t('theme.select', 'Select theme')} count={themes.length}>
          <Toggle
            checked={themeDarkMode && isDarkModeSupported}
            onChange={handleThemeDarkModeChange}
            disabled={!isDarkModeSupported}
            label={t('root.settings.theme-dark-mode', 'Theme dark mode')}
            description={isDarkModeSupported ? t('theme.dark-mode-help', 'Renders the frame with dark colors.') : t('theme.dark-mode-unsupported', 'This theme has no dark mode.')}
          />
          <ThemeList selectedName={selectedThemeName} onSelect={handleThemeSelect} />
        </Section>
      )}

      {visibleOptions.length === 0 && (
        <Section title={t('theme.customize', 'Customize')}>
          <p className="text-[12px] leading-4 text-muted-foreground">{t('theme.no-options', 'This theme has no options.')}</p>
        </Section>
      )}

      {visibleOptions.length > 0 && (
        <Section
          title={t('theme.customize', 'Customize')}
          action={
            <Button variant="ghost" size="sm" onClick={handleReset} disabled={!hasCustomOptions}>
              {t('theme.reset', 'Reset to defaults')}
            </Button>
          }
        >
          {optionGroups.map((group) =>
            group.kind === 'padding-grid' ? (
              <div key={`${selectedThemeName}-padding-grid`} className="grid grid-cols-2 gap-3">
                {group.options.map(renderField)}
              </div>
            ) : (
              renderField(group.option)
            )
          )}
        </Section>
      )}
    </div>
  );
};

export default ThemeSettings;

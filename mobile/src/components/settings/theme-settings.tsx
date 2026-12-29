import React, { useCallback, useEffect, useState } from 'react';
import { useTranslation } from 'react-i18next';
import { useSettingsStore } from '../../stores/settings-store';
import themes, { useThemeStore } from '../../themes';
import Button from '../ui/button';
import Section from '../ui/section';
import ThemeOptionField, { OptionValue } from './theme-option-field';
import { useDebouncedOption } from '../../hooks/use-debounced-option';

const THEME_DARK_MODE_SUPPORTED_THEMES = new Set<string>(['Just frame', 'Simple', 'Strap', 'One line', 'Two line', 'Shot on one line', 'Shot on two line', 'Monitor']);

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

const ThemeSettings: React.FC = () => {
  const { t } = useTranslation();
  const selectedThemeName = useSettingsStore((state) => state.selectedThemeName);
  const themeDarkMode = useSettingsStore((state) => state.themeDarkMode);
  const themeOptions = useThemeStore((state) => state.option);
  const setOption = useThemeStore((state) => state.setOption);
  const replaceOptions = useThemeStore((state) => state.replaceOptions);
  const selectedTheme = themes.find((theme) => theme.name === selectedThemeName);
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

  const handleReset = useCallback(() => {
    if (!selectedTheme) return;
    cancel();
    setLocalOptions(new Map());
    replaceOptions(
      selectedTheme.options.map((option) => option.id),
      new Map(selectedTheme.options.map(toDefaultEntry))
    );
  }, [cancel, replaceOptions, selectedTheme]);

  const visibleOptions = selectedTheme?.options.filter((option) => !(selectedThemeName === 'Strap' && option.id === 'DARK_MODE')) ?? [];
  const optionGroups = groupThemeOptions(visibleOptions);
  const hasCustomOptions = visibleOptions.some((option) => {
    const current = localOptions.get(option.id) ?? themeOptions.get(option.id) ?? option.default;
    return current !== option.default;
  });

  if (visibleOptions.length === 0) {
    return <p className="text-[13px] leading-5 text-muted-foreground">{t('theme.no-options', 'This theme has no options.')}</p>;
  }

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
  );
};

export default ThemeSettings;

import React, { useEffect, useRef } from 'react';
import { useTranslation } from 'react-i18next';
import { IoMoonOutline, IoSunnyOutline } from 'react-icons/io5';
import { useSettingsStore } from '../stores/settings-store';
import themes, { useThemeStore } from '../themes';
import ThemeIcon from './theme-icon';
import IconButton from './ui/icon-button';

const THEME_DARK_MODE_SUPPORTED_THEMES = new Set<string>(['Just frame', 'Simple', 'Strap', 'One line', 'Two line', 'Shot on one line', 'Shot on two line', 'Monitor']);

const ThemeStrip: React.FC = () => {
  const { t } = useTranslation();
  const selectedThemeName = useSettingsStore((state) => state.selectedThemeName);
  const themeDarkMode = useSettingsStore((state) => state.themeDarkMode);
  const setSelectedThemeName = useSettingsStore((state) => state.setSelectedThemeName);
  const setThemeDarkMode = useSettingsStore((state) => state.setThemeDarkMode);
  const replaceOptions = useThemeStore((state) => state.replaceOptions);
  const selectedRef = useRef<HTMLButtonElement>(null);
  const isDarkModeSupported = THEME_DARK_MODE_SUPPORTED_THEMES.has(selectedThemeName);
  const isDarkModeOn = themeDarkMode && isDarkModeSupported;

  useEffect(() => {
    selectedRef.current?.scrollIntoView({ block: 'nearest', inline: 'nearest' });
  }, [selectedThemeName]);

  const handleSelect = (themeName: string) => {
    if (themeName === selectedThemeName) return;
    const previousIds = themes.find((theme) => theme.name === selectedThemeName)?.options.map((option) => option.id) ?? [];
    const nextTheme = themes.find((theme) => theme.name === themeName);
    setSelectedThemeName(themeName);
    if (nextTheme) {
      replaceOptions(previousIds, new Map(nextTheme.options.map((option): [string, string | number | boolean] => [option.id, option.default])));
    }
  };

  return (
    <div className="flex shrink-0 items-center gap-2 border-t border-border bg-background py-2 pl-4 pr-2">
      <div role="group" aria-label={t('theme.select', 'Select theme')} className="no-scrollbar flex min-w-0 flex-1 gap-2 overflow-x-auto">
        {themes.map((theme) => {
          const isSelected = theme.name === selectedThemeName;
          return (
            <button
              key={theme.name}
              ref={isSelected ? selectedRef : undefined}
              type="button"
              aria-pressed={isSelected}
              onClick={() => handleSelect(theme.name)}
              className={`inline-flex h-11 shrink-0 items-center gap-2 whitespace-nowrap border px-3.5 text-[13px] leading-5 font-semibold focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-inset focus-visible:ring-ring ${
                isSelected ? 'border-primary bg-primary text-primary-foreground' : 'border-input bg-background text-foreground active:bg-muted'
              }`}
            >
              <ThemeIcon name={theme.name} size={18} />
              <span>{t(`theme.${theme.name.toLowerCase().replace(/\s+/g, '-')}.name`, theme.name)}</span>
            </button>
          );
        })}
      </div>
      <IconButton
        variant={isDarkModeOn ? 'primary' : 'outline'}
        aria-label={t('root.settings.theme-dark-mode', 'Theme dark mode')}
        aria-pressed={isDarkModeOn}
        disabled={!isDarkModeSupported}
        onClick={() => {
          setThemeDarkMode(!themeDarkMode);
          const currentTheme = themes.find((theme) => theme.name === selectedThemeName);
          const colorDefaults = currentTheme?.options.filter((option) => option.id === 'BACKGROUND_COLOR' || option.id === 'TEXT_COLOR') ?? [];
          if (colorDefaults.length > 0) {
            replaceOptions(
              colorDefaults.map((option) => option.id),
              new Map(colorDefaults.map((option): [string, string | number | boolean] => [option.id, option.default])),
            );
          }
        }}
      >
        {isDarkModeOn ? <IoMoonOutline size={20} aria-hidden="true" /> : <IoSunnyOutline size={20} aria-hidden="true" />}
      </IconButton>
    </div>
  );
};

export default ThemeStrip;

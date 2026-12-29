import React from 'react';
import { useTranslation } from 'react-i18next';
import { IoChevronForward, IoOpenOutline } from 'react-icons/io5';
import { useNavigate } from 'react-router-dom';
import PackageJson from '../../../package.json';
import { supportLanguages } from '../../locales';
import { useSettingsStore } from '../../stores/settings-store';
import { useUIStore } from '../../stores/ui-store';
import { SupportedLanguage } from '../../types';
import Field from '../ui/field';
import Section from '../ui/section';
import SelectField from '../ui/select-field';
import Toggle from '../ui/toggle';

const REPOSITORY_URL = 'https://github.com/yldst-dev/Pixframe';

const LANGUAGE_NAMES: Record<string, string> = {
  en: 'English',
  ja: '日本語',
  ko: '한국어',
  'zh-CN': '简体中文',
};

const ROW_CLASSES =
  'flex h-9 w-full items-center justify-between gap-3 border border-input bg-background px-3 text-left text-[13px] leading-5 text-foreground transition-colors duration-150 ease-out hover:bg-muted focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2 focus-visible:ring-offset-background';

const isSupportedLanguage = (language: string): language is SupportedLanguage => supportLanguages.includes(language);

const AppSettings: React.FC = () => {
  const { t, i18n } = useTranslation();
  const navigate = useNavigate();
  const setLanguage = useSettingsStore((state) => state.setLanguage);
  const darkMode = useUIStore((state) => state.darkMode);
  const setDarkMode = useUIStore((state) => state.setDarkMode);
  const setShortcutsOpen = useUIStore((state) => state.setShortcutsOpen);
  const currentLanguage = i18n.resolvedLanguage ?? 'en';

  const handleLanguageChange = (language: string) => {
    if (!isSupportedLanguage(language)) return;
    void i18n.changeLanguage(language);
    setLanguage(language);
  };

  const externalLinks = [
    { href: REPOSITORY_URL, label: t('app.github', 'GitHub repository') },
    { href: `${REPOSITORY_URL}/releases`, label: t('root.releases', 'Releases') },
  ];

  const pageLinks = [
    { path: '/lab', label: t('app.collage-lab', 'Collage lab') },
    { path: '/metadata', label: t('app.metadata-presets', 'Camera info presets') },
    { path: '/sponsors', label: t('app.sponsors', 'Sponsors') },
    { path: '/privacy_policy.html', label: t('privacy-policy', 'Privacy policy') },
    { path: '/term_and_conditions.html', label: t('term-and-conditions', 'Terms and conditions') },
  ];

  return (
    <div>
      <Section title={t('app.section-appearance', 'Appearance')}>
        <Field label={t('root.settings.language', 'Language')}>
          {({ id }) => <SelectField id={id} value={currentLanguage} onChange={handleLanguageChange} options={supportLanguages.map((language) => ({ value: language, label: t(language, LANGUAGE_NAMES[language] ?? language) }))} />}
        </Field>
        <Toggle checked={darkMode} onChange={setDarkMode} label={t('root.settings.dark-mode', 'Dark mode')} description={t('app.dark-mode-help', 'Changes the look of the app. Exported photos are not affected.')} />
      </Section>

      <Section title={t('app.section-about', 'About')}>
        <div className="flex items-baseline justify-between gap-3 text-[13px] leading-5">
          <span className="text-foreground">{t('root.settings.current-version', 'Version')}</span>
          <span className="tabular-nums text-muted-foreground">{PackageJson.version}</span>
        </div>

        <div className="flex flex-col gap-2">
          <button type="button" className={ROW_CLASSES} onClick={() => setShortcutsOpen(true)}>
            <span>{t('app.shortcuts', 'Keyboard shortcuts')}</span>
            <IoChevronForward size={16} aria-hidden="true" className="text-muted-foreground" />
          </button>

          {externalLinks.map((link) => (
            <a key={link.href} href={link.href} target="_blank" rel="noopener noreferrer" className={ROW_CLASSES}>
              <span>{link.label}</span>
              <IoOpenOutline size={16} aria-hidden="true" className="text-muted-foreground" />
            </a>
          ))}

          {pageLinks.map((link) => (
            <button key={link.path} type="button" className={ROW_CLASSES} onClick={() => navigate(link.path)}>
              <span>{link.label}</span>
              <IoChevronForward size={16} aria-hidden="true" className="text-muted-foreground" />
            </button>
          ))}
        </div>
      </Section>
    </div>
  );
};

export default AppSettings;

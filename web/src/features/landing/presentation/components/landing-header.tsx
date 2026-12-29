import React from 'react';
import { useTranslation } from 'react-i18next';
import { IoMoonOutline, IoSunnyOutline } from 'react-icons/io5';
import { Link } from 'react-router-dom';
import GitHubIcon from '../../../../icons/github.icon';
import type { LandingLanguageOption } from '../../domain/entities';
import LanguageDropdown from './language-dropdown';

interface LandingHeaderProps {
  repositoryUrl: string;
  darkMode: boolean;
  onToggleDarkMode: () => void;
  currentLanguage: string;
  languageOptions: readonly LandingLanguageOption[];
  onSelectLanguage: (code: string) => void;
}

const ICON_CONTROL_CLASSES =
  'landing-control inline-flex min-h-11 min-w-11 items-center justify-center border border-[#111318]/15 bg-white text-[#111318] hover:bg-[#ECEEF2] focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2 focus-visible:ring-offset-background dark:border-white/15 dark:bg-[#171A21] dark:text-[#F4F5F7] dark:hover:bg-[#222630]';

const LandingHeader: React.FC<LandingHeaderProps> = ({ repositoryUrl, darkMode, onToggleDarkMode, currentLanguage, languageOptions, onSelectLanguage }) => {
  const { t } = useTranslation();

  return (
    <header className="relative z-30 flex h-16 shrink-0 items-center justify-between gap-2 sm:h-20">
      <Link to="/app" className="landing-brand flex shrink-0 items-center gap-2 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2 focus-visible:ring-offset-background">
        <img src="/logo.png" alt="" className="h-7 w-7 dark:invert" />
        <span className="landing-wordmark text-[20px] font-bold leading-none text-[#111318] sm:text-[21px] dark:text-[#F4F5F7]">PixFrame</span>
      </Link>

      <div className="flex shrink-0 items-center gap-1.5 sm:gap-2">
        <a href={repositoryUrl} target="_blank" rel="noopener noreferrer" aria-label={t('toolbar.github', 'GitHub repository')} className={ICON_CONTROL_CLASSES}>
          <GitHubIcon size={18} />
        </a>

        <LanguageDropdown currentLanguage={currentLanguage} options={languageOptions} onSelect={onSelectLanguage} />

        <button
          type="button"
          onClick={onToggleDarkMode}
          aria-label={t('landing.toggle-theme', 'Toggle color theme')}
          aria-pressed={darkMode}
          className={`${ICON_CONTROL_CLASSES} landing-theme-toggle`}
        >
          <span className="landing-icon-theme inline-flex items-center justify-center">
            {darkMode ? <IoSunnyOutline size={18} aria-hidden="true" /> : <IoMoonOutline size={18} aria-hidden="true" />}
          </span>
        </button>
      </div>
    </header>
  );
};

export default LandingHeader;

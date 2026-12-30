import React, { useEffect, useId, useRef, useState } from 'react';
import { useTranslation } from 'react-i18next';
import { IoArrowForward, IoChevronDown, IoDownloadOutline, IoOpenOutline } from 'react-icons/io5';
import { Link } from 'react-router-dom';
import type { MobileDownloadPlatform, PlatformDownloadOption } from '../../domain/entities';

interface LandingActionsProps {
  appRoute: string;
  activeDownload: PlatformDownloadOption;
  downloadOptions: readonly PlatformDownloadOption[];
  altStoreSourceUrl: string;
  onSelectDownloadPlatform: (platform: MobileDownloadPlatform) => void;
}

const ACTION_BASE =
  'inline-flex min-h-12 shrink-0 items-center justify-center gap-2.5 whitespace-nowrap border px-5 py-3 text-[15px] font-semibold leading-5 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2 focus-visible:ring-offset-background sm:px-6';

const PRIMARY_CLASSES =
  'landing-btn-primary w-full border-[#111318] bg-[#111318] text-white hover:bg-[#1E222B] sm:w-auto dark:border-[#F4F5F7] dark:bg-[#F4F5F7] dark:text-[#111318] dark:hover:bg-[#E1E4EA]';

const SECONDARY_CLASSES =
  'landing-btn-secondary border-[#111318]/20 bg-white text-[#111318] hover:bg-[#ECEEF2] dark:border-white/20 dark:bg-[#171A21] dark:text-[#F4F5F7] dark:hover:bg-[#222630]';

const LandingActions: React.FC<LandingActionsProps> = ({
  appRoute,
  activeDownload,
  downloadOptions,
  altStoreSourceUrl,
  onSelectDownloadPlatform,
}) => {
  const { t } = useTranslation();
  const [isMenuOpen, setIsMenuOpen] = useState(false);
  const containerRef = useRef<HTMLDivElement>(null);
  const triggerRef = useRef<HTMLButtonElement>(null);
  const menuId = useId();

  useEffect(() => {
    if (!isMenuOpen) return;

    const handlePointerDown = (event: PointerEvent) => {
      if (event.target instanceof Node && !containerRef.current?.contains(event.target)) {
        setIsMenuOpen(false);
      }
    };

    const handleKeyDown = (event: KeyboardEvent) => {
      if (event.key === 'Escape') {
        event.preventDefault();
        setIsMenuOpen(false);
        triggerRef.current?.focus();
      }
    };

    document.addEventListener('pointerdown', handlePointerDown);
    document.addEventListener('keydown', handleKeyDown);
    return () => {
      document.removeEventListener('pointerdown', handlePointerDown);
      document.removeEventListener('keydown', handleKeyDown);
    };
  }, [isMenuOpen]);

  const altStoreInstallHref = `altstore://source?url=${encodeURIComponent(altStoreSourceUrl)}`;

  return (
    <div className="flex flex-col gap-3 sm:flex-row sm:items-center">
      <Link to={appRoute} className={`${ACTION_BASE} ${PRIMARY_CLASSES}`}>
        <span>{t('landing.open-app', 'Open PixFrame')}</span>
        <IoArrowForward size={18} aria-hidden="true" className="landing-icon-arrow shrink-0" />
      </Link>

      <div ref={containerRef} className="relative flex w-full sm:w-auto">
        <a
          href={activeDownload.href}
          download={activeDownload.fileName}
          rel="noopener noreferrer"
          className={`${ACTION_BASE} ${SECONDARY_CLASSES} flex-1 sm:flex-none`}
        >
          <IoDownloadOutline size={18} aria-hidden="true" className="landing-icon-download shrink-0" />
          <span>{t(activeDownload.labelKey, activeDownload.fallbackLabel)}</span>
        </a>

        <button
          ref={triggerRef}
          type="button"
          aria-haspopup="menu"
          aria-expanded={isMenuOpen}
          aria-controls={menuId}
          aria-label={t('landing.download-options', 'Choose another download format')}
          onClick={() => setIsMenuOpen((open) => !open)}
          className="landing-control inline-flex min-h-12 w-11 shrink-0 items-center justify-center border border-l-0 border-[#111318]/20 bg-white text-[#111318] hover:bg-[#ECEEF2] focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2 focus-visible:ring-offset-background dark:border-white/20 dark:bg-[#171A21] dark:text-[#F4F5F7] dark:hover:bg-[#222630]"
        >
          <IoChevronDown size={15} aria-hidden="true" className="landing-icon-chevron shrink-0" />
        </button>

        {isMenuOpen && (
          <div
            id={menuId}
            role="menu"
            aria-label={t('landing.download-options', 'Choose another download format')}
            className="landing-dropdown-menu absolute right-0 top-[calc(100%+6px)] z-40 min-w-[244px] border border-[#111318]/20 bg-white p-1 dark:border-white/20 dark:bg-[#171A21]"
          >
            {downloadOptions.map((option) => {
              const isSelected = option.platform === activeDownload.platform;
              return (
                <a
                  key={option.platform}
                  href={option.href}
                  download={option.fileName}
                  rel="noopener noreferrer"
                  role="menuitem"
                  onClick={() => {
                    onSelectDownloadPlatform(option.platform);
                    setIsMenuOpen(false);
                  }}
                  className={`relative flex min-h-11 w-full items-center justify-between gap-3 whitespace-nowrap px-3.5 text-[14px] leading-5 transition-colors duration-150 ease-out focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-inset focus-visible:ring-ring ${
                    isSelected
                      ? 'bg-[#111318] font-semibold text-white dark:bg-[#F4F5F7] dark:text-[#111318]'
                      : 'bg-transparent font-medium text-[#111318] hover:bg-[#ECEEF2] dark:text-[#F4F5F7] dark:hover:bg-[#222630]'
                  }`}
                >
                  <span
                    aria-hidden="true"
                    className={`absolute inset-y-2.5 left-0 w-[3px] bg-[#C83226] transition-opacity duration-150 ${isSelected ? 'opacity-100' : 'opacity-0'}`}
                  />
                  <span>{t(option.labelKey, option.fallbackLabel)}</span>
                  <IoDownloadOutline size={15} aria-hidden="true" className="shrink-0" />
                </a>
              );
            })}

            <div className="my-1 border-t border-[#111318]/10 dark:border-white/10" />

            <a
              href={altStoreInstallHref}
              role="menuitem"
              onClick={() => {
                onSelectDownloadPlatform('ios');
                setIsMenuOpen(false);
              }}
              className="flex min-h-11 w-full items-center justify-between gap-3 whitespace-nowrap px-3.5 text-[14px] font-medium leading-5 text-[#111318] transition-colors duration-150 ease-out hover:bg-[#ECEEF2] focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-inset focus-visible:ring-ring dark:text-[#F4F5F7] dark:hover:bg-[#222630]"
            >
              <span>{t('landing.download-altstore', 'Add iOS AltStore source')}</span>
              <IoOpenOutline size={14} aria-hidden="true" className="shrink-0 text-[#555B68] dark:text-[#A1A7B3]" />
            </a>
          </div>
        )}
      </div>
    </div>
  );
};

export default LandingActions;

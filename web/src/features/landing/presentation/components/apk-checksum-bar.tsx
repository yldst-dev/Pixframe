import React, { useEffect, useRef, useState } from 'react';
import { useTranslation } from 'react-i18next';
import { IoCheckmark, IoCopyOutline, IoOpenOutline, IoShieldCheckmarkOutline } from 'react-icons/io5';
import type { MobileDownloadPlatform, ReleaseDownloadState } from '../../domain/entities';

interface ApkChecksumBarProps {
  state: ReleaseDownloadState;
  platform: MobileDownloadPlatform;
  altStoreSourceUrl: string;
}

const ICON_ACTION_CLASSES =
  'inline-flex h-8 w-8 shrink-0 items-center justify-center border border-[#111318]/12 bg-[#F5F6F8] text-[#111318] transition-colors duration-150 ease-out hover:border-[#111318]/40 hover:bg-[#ECEEF2] focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2 focus-visible:ring-offset-background dark:border-white/12 dark:bg-[#0E1014] dark:text-[#F4F5F7] dark:hover:border-white/40 dark:hover:bg-[#222630]';

const ApkChecksumBar: React.FC<ApkChecksumBarProps> = ({ state, platform, altStoreSourceUrl }) => {
  const { t } = useTranslation();
  const [isCopied, setIsCopied] = useState(false);
  const timerRef = useRef<ReturnType<typeof setTimeout> | null>(null);

  useEffect(
    () => () => {
      if (timerRef.current) clearTimeout(timerRef.current);
    },
    []
  );

  const handleCopy = async (sha256: string) => {
    try {
      await navigator.clipboard.writeText(sha256);
      setIsCopied(true);
      if (timerRef.current) clearTimeout(timerRef.current);
      timerRef.current = setTimeout(() => setIsCopied(false), 2000);
    } catch {
      return;
    }
  };

  if (state.status === 'loading') {
    return (
      <div className="flex min-h-11 items-center gap-2 border border-[#111318]/12 bg-white px-3.5 py-2.5 text-[13px] leading-5 text-[#555B68] dark:border-white/12 dark:bg-[#171A21] dark:text-[#A1A7B3]">
        <IoShieldCheckmarkOutline size={15} aria-hidden="true" className="shrink-0 text-[#C83226]" />
        <span>{t('landing.sha-loading', 'Checking SHA-256')}</span>
      </div>
    );
  }

  const altStoreInstallHref = `altstore://source?url=${encodeURIComponent(altStoreSourceUrl)}`;

  if (state.status === 'unavailable') {
    return (
      <a
        href={state.fallbackUrl}
        target="_blank"
        rel="noopener noreferrer"
        className="landing-control flex min-h-11 items-center justify-between gap-2 border border-[#111318]/12 bg-white px-3.5 py-2.5 text-[13px] leading-5 text-[#555B68] hover:text-[#111318] focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2 focus-visible:ring-offset-background dark:border-white/12 dark:bg-[#171A21] dark:text-[#A1A7B3] dark:hover:text-[#F4F5F7]"
      >
        <span className="inline-flex items-center gap-2">
          <IoShieldCheckmarkOutline size={15} aria-hidden="true" className="shrink-0 text-[#C83226]" />
          <span>{t('landing.sha-unavailable', 'Verify SHA-256 on GitHub Releases')}</span>
        </span>
        <IoOpenOutline size={14} aria-hidden="true" className="shrink-0" />
      </a>
    );
  }

  const artifact = platform === 'ios' ? state.release.ios : state.release.android;
  const label = platform === 'ios' ? t('landing.sha-label-ipa', 'IPA SHA-256') : t('landing.sha-label-apk', 'APK SHA-256');

  if (!artifact.sha256) {
    return (
      <div className="flex min-h-11 items-center justify-between gap-2 border border-[#111318]/12 bg-white px-3.5 py-2.5 text-[13px] leading-5 text-[#555B68] dark:border-white/12 dark:bg-[#171A21] dark:text-[#A1A7B3]">
        <a
          href={artifact.releaseUrl}
          target="_blank"
          rel="noopener noreferrer"
          className="inline-flex min-w-0 items-center gap-2 hover:text-[#111318] dark:hover:text-[#F4F5F7]"
        >
          <IoShieldCheckmarkOutline size={15} aria-hidden="true" className="shrink-0 text-[#C83226]" />
          <span className="truncate font-semibold text-[#111318] dark:text-[#F4F5F7]">{artifact.tag}</span>
          <span className="truncate">{t('landing.sha-unavailable', 'Verify SHA-256 on GitHub Releases')}</span>
        </a>
        {platform === 'ios' && (
          <a
            href={altStoreInstallHref}
            className="shrink-0 border border-[#111318]/15 bg-[#F5F6F8] px-2.5 py-1 text-[12px] font-semibold text-[#111318] transition-colors duration-150 hover:bg-[#ECEEF2] dark:border-white/15 dark:bg-[#0E1014] dark:text-[#F4F5F7] dark:hover:bg-[#222630]"
          >
            {t('landing.altstore-open', 'AltStore')}
          </a>
        )}
      </div>
    );
  }

  return (
    <div className="border border-[#111318]/12 bg-white px-3.5 py-2.5 text-[13px] leading-5 dark:border-white/12 dark:bg-[#171A21]">
      <div className="flex items-center justify-between gap-2">
        <div className="flex min-w-0 items-center gap-2">
          <IoShieldCheckmarkOutline size={15} aria-hidden="true" className="shrink-0 text-[#C83226]" />
          <span className="shrink-0 font-semibold text-[#111318] dark:text-[#F4F5F7]">{label}</span>
          <span className="shrink-0 text-[#555B68] dark:text-[#A1A7B3]">{artifact.tag}</span>
        </div>

        <div className="flex shrink-0 items-center gap-1">
          {platform === 'ios' && (
            <a
              href={altStoreInstallHref}
              className="inline-flex h-8 shrink-0 items-center border border-[#111318]/12 bg-[#F5F6F8] px-2.5 text-[12px] font-semibold text-[#111318] transition-colors duration-150 ease-out hover:border-[#111318]/40 hover:bg-[#ECEEF2] dark:border-white/12 dark:bg-[#0E1014] dark:text-[#F4F5F7] dark:hover:border-white/40 dark:hover:bg-[#222630]"
            >
              {t('landing.altstore-open', 'AltStore')}
            </a>
          )}

          <button
            type="button"
            onClick={() => void handleCopy(artifact.sha256!)}
            aria-label={isCopied ? t('landing.sha-copied', 'Copied') : t('landing.sha-copy', 'Copy SHA-256')}
            title={isCopied ? t('landing.sha-copied', 'Copied') : t('landing.sha-copy', 'Copy SHA-256')}
            className={ICON_ACTION_CLASSES}
          >
            {isCopied ? <IoCheckmark size={15} aria-hidden="true" className="text-[#C83226]" /> : <IoCopyOutline size={14} aria-hidden="true" />}
          </button>

          <a
            href={artifact.checksumFileUrl}
            target="_blank"
            rel="noopener noreferrer"
            aria-label={t('landing.sha-verify-link', 'Open checksum file')}
            title={t('landing.sha-verify-link', 'Open checksum file')}
            className={ICON_ACTION_CLASSES}
          >
            <IoOpenOutline size={14} aria-hidden="true" />
          </a>
        </div>
      </div>

      <div className="mt-1.5 select-all break-all border-t border-[#111318]/10 pt-1.5 text-[13px] leading-[1.45] text-[#3B404C] sm:text-[12px] dark:border-white/10 dark:text-[#C5CAD4]">
        {artifact.sha256}
      </div>
    </div>
  );
};

export default ApkChecksumBar;

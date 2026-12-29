import React from 'react';
import { useTranslation } from 'react-i18next';
import { IoArrowForward, IoDownloadOutline } from 'react-icons/io5';
import { Link } from 'react-router-dom';
import type { LandingAction } from '../../domain/entities';

interface LandingActionsProps {
  actions: readonly LandingAction[];
}

const ACTION_BASE =
  'inline-flex min-h-12 w-full shrink-0 items-center justify-center gap-2.5 whitespace-nowrap border px-5 py-3 text-[15px] font-semibold leading-5 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2 focus-visible:ring-offset-background sm:w-auto sm:px-6';

const PRIMARY_CLASSES =
  'landing-btn-primary border-[#111318] bg-[#111318] text-white hover:bg-[#1E222B] dark:border-[#F4F5F7] dark:bg-[#F4F5F7] dark:text-[#111318] dark:hover:bg-[#E1E4EA]';

const SECONDARY_CLASSES =
  'landing-btn-secondary border-[#111318]/20 bg-white text-[#111318] hover:bg-[#ECEEF2] dark:border-white/20 dark:bg-[#171A21] dark:text-[#F4F5F7] dark:hover:bg-[#222630]';

const LandingActions: React.FC<LandingActionsProps> = ({ actions }) => {
  const { t } = useTranslation();

  return (
    <div className="flex flex-col gap-3 sm:flex-row sm:items-center">
      {actions.map((action) => {
        const label = t(action.labelKey, action.fallbackLabel);
        const className = `${ACTION_BASE} ${action.emphasis === 'primary' ? PRIMARY_CLASSES : SECONDARY_CLASSES}`;

        if (action.kind === 'internal') {
          return (
            <Link key={action.id} to={action.href} className={className}>
              <span>{label}</span>
              <IoArrowForward size={18} aria-hidden="true" className="landing-icon-arrow shrink-0" />
            </Link>
          );
        }

        return (
          <a key={action.id} href={action.href} download={action.downloadFileName} rel="noopener noreferrer" className={className}>
            <IoDownloadOutline size={18} aria-hidden="true" className="landing-icon-download shrink-0" />
            <span>{label}</span>
          </a>
        );
      })}
    </div>
  );
};

export default LandingActions;

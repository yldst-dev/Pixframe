import React from 'react';
import { useTranslation } from 'react-i18next';
import { IoClose } from 'react-icons/io5';
import { SettingsTab, useUIStore } from '../stores/ui-store';
import AppSettings from './settings/app-settings';
import DisplaySettings from './settings/display-settings';
import ExportSettings from './settings/export-settings';
import ThemeSettings from './settings/theme-settings';
import IconButton from './ui/icon-button';
import Tabs from './ui/tabs';

const TABS_ID_PREFIX = 'settings';

interface SettingsPanelProps {
  onClose: () => void;
  isMobile?: boolean;
}

const SettingsPanel: React.FC<SettingsPanelProps> = ({ onClose, isMobile = false }) => {
  const { t } = useTranslation();
  const tab = useUIStore((state) => state.settingsTab);
  const setTab = useUIStore((state) => state.setSettingsTab);

  const tabs: { id: SettingsTab; label: string }[] = [
    { id: 'theme', label: t('settings.theme', 'Theme') },
    { id: 'output', label: t('settings.output', 'Output') },
    { id: 'display', label: t('settings.display', 'Display') },
    { id: 'app', label: t('settings.app', 'App') },
  ];

  return (
    <div className="flex h-full min-h-0 flex-col bg-background">
      {!isMobile && (
        <div className="flex h-12 shrink-0 items-center justify-between border-b border-border px-4">
          <h2 className="text-[14px] leading-5 font-semibold text-foreground">{t('settings.title', 'Settings')}</h2>
          <IconButton aria-label={t('close', 'Close')} onClick={onClose}>
            <IoClose size={18} aria-hidden="true" />
          </IconButton>
        </div>
      )}

      <div className="shrink-0 border-b border-border bg-background px-4 py-3">
        <Tabs tabs={tabs} value={tab} onChange={setTab} ariaLabel={t('settings.tabs-label', 'Settings sections')} idPrefix={TABS_ID_PREFIX} />
      </div>

      <div key={tab} role="tabpanel" id={`${TABS_ID_PREFIX}-panel-${tab}`} aria-labelledby={`${TABS_ID_PREFIX}-tab-${tab}`} className="min-h-0 flex-1 overflow-y-auto px-4 py-5">
        {tab === 'theme' && <ThemeSettings isMobile={isMobile} />}
        {tab === 'output' && <ExportSettings />}
        {tab === 'display' && <DisplaySettings />}
        {tab === 'app' && <AppSettings />}
      </div>
    </div>
  );
};

export default SettingsPanel;

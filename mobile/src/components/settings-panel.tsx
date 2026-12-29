import React from 'react';
import { useTranslation } from 'react-i18next';
import { SettingsTab, useUIStore } from '../stores/ui-store';
import AppSettings from './settings/app-settings';
import DisplaySettings from './settings/display-settings';
import ExportSettings from './settings/export-settings';
import ThemeSettings from './settings/theme-settings';
import Dialog from './ui/dialog';
import Tabs from './ui/tabs';

const TABS_ID_PREFIX = 'settings';

interface SettingsPanelProps {
  isOpen: boolean;
  onClose: () => void;
}

const SettingsPanel: React.FC<SettingsPanelProps> = ({ isOpen, onClose }) => {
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
    <Dialog isOpen={isOpen} onClose={onClose} title={t('settings.title', 'Settings')} placement="full" closeOnBackdropClick bodyClassName="flex flex-col">
      <div className="shrink-0 border-b border-border bg-background px-4 py-3">
        <Tabs tabs={tabs} value={tab} onChange={setTab} ariaLabel={t('settings.tabs-label', 'Settings sections')} idPrefix={TABS_ID_PREFIX} />
      </div>

      <div key={tab} role="tabpanel" id={`${TABS_ID_PREFIX}-panel-${tab}`} aria-labelledby={`${TABS_ID_PREFIX}-tab-${tab}`} className="min-h-0 flex-1 overflow-y-auto overscroll-contain px-4 py-5">
        {tab === 'theme' && <ThemeSettings />}
        {tab === 'output' && <ExportSettings />}
        {tab === 'display' && <DisplaySettings />}
        {tab === 'app' && <AppSettings />}
      </div>
    </Dialog>
  );
};

export default SettingsPanel;

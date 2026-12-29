import React, { useEffect, useRef, useState } from 'react';
import { useTranslation } from 'react-i18next';
import { IoHelpCircleOutline } from 'react-icons/io5';
import DownloadIcon from '../icons/download.icon';
import GitHubIcon from '../icons/github.icon';
import ImageIcon from '../icons/image.icon';
import SettingsIcon from '../icons/settings.icon';
import { usePhotoStore } from '../stores/photo-store';
import { useSettingsStore } from '../stores/settings-store';
import { useUIStore } from '../stores/ui-store';
import Button from './ui/button';
import IconButton from './ui/icon-button';
import DownloadSettingsModal from './settings/download-settings-modal';
import ExportProgressDialog from './export-progress-dialog';
import { useDownloadAll } from '../hooks/use-download-all';

interface TopToolbarProps {
  isPhotoPanelOpen: boolean;
  onTogglePhotoPanel: () => void;
  isSettingsPanelOpen: boolean;
  onToggleSettingsPanel: () => void;
  onOpenShortcuts: () => void;
}

const REPOSITORY_URL = 'https://github.com/yldst-dev/Pixframe';

const TopToolbar: React.FC<TopToolbarProps> = ({ isPhotoPanelOpen, onTogglePhotoPanel, isSettingsPanelOpen, onToggleSettingsPanel, onOpenShortcuts }) => {
  const { t } = useTranslation();
  const photoCount = usePhotoStore((state) => state.photos.length);
  const selectedThemeName = useSettingsStore((state) => state.selectedThemeName);
  const settingsTab = useUIStore((state) => state.settingsTab);
  const [isSummaryOpen, setIsSummaryOpen] = useState(false);
  const { progress, isCancelling, isExporting, start: startDownloadAll, cancel: cancelDownloadAll } = useDownloadAll();
  const wasExportingRef = useRef(false);
  const lastSettingsTabRef = useRef(settingsTab);
  const downloadButtonRef = useRef<HTMLButtonElement>(null);

  const canDownloadAll = photoCount > 0 && Boolean(selectedThemeName) && !isExporting;

  useEffect(() => {
    if (wasExportingRef.current && !isExporting) downloadButtonRef.current?.focus();
    wasExportingRef.current = isExporting;
  }, [isExporting]);

  useEffect(() => {
    if (lastSettingsTabRef.current === settingsTab) return;
    lastSettingsTabRef.current = settingsTab;
    setIsSummaryOpen(false);
  }, [settingsTab]);

  const handleConfirmDownload = () => startDownloadAll(() => setIsSummaryOpen(false));

  return (
    <header className="relative z-30 flex h-14 shrink-0 items-center justify-between border-b border-border bg-background px-4">
      <div className="flex items-center gap-3">
        <IconButton
          onClick={onTogglePhotoPanel}
          variant={isPhotoPanelOpen ? 'primary' : 'outline'}
          aria-pressed={isPhotoPanelOpen}
          tooltip={isPhotoPanelOpen ? t('toolbar.hide-photos', 'Hide photos') : t('toolbar.show-photos', 'Show photos')}
        >
          <ImageIcon size={18} />
        </IconButton>

        <div className="flex items-center gap-2">
          <img src="/logo.png" alt="" className="h-8 w-8 dark:invert" />
          <h1 className="text-[20px] font-semibold leading-7 tracking-tight">PixFrame</h1>
        </div>
      </div>

      <div className="flex items-center gap-2">
        <IconButton variant="ghost" onClick={() => window.open(REPOSITORY_URL, '_blank', 'noopener,noreferrer')} tooltip={t('toolbar.github', 'GitHub repository')}>
          <GitHubIcon size={18} />
        </IconButton>
        <IconButton variant="ghost" onClick={onOpenShortcuts} tooltip={t('toolbar.shortcuts', 'Keyboard shortcuts')}>
          <IoHelpCircleOutline size={18} />
        </IconButton>

        <div className="mx-2 h-6 w-px bg-border" aria-hidden="true" />

        <Button ref={downloadButtonRef} variant="primary" onClick={() => setIsSummaryOpen(true)} disabled={!canDownloadAll}>
          <DownloadIcon size={16} />
          {t('toolbar.download-all', 'Download all')}
          {photoCount > 0 && <span className="tabular-nums text-primary-foreground/70">{photoCount}</span>}
        </Button>

        <div className="mx-2 h-6 w-px bg-border" aria-hidden="true" />

        <IconButton
          onClick={onToggleSettingsPanel}
          variant={isSettingsPanelOpen ? 'primary' : 'outline'}
          aria-pressed={isSettingsPanelOpen}
          tooltip={isSettingsPanelOpen ? t('toolbar.hide-settings', 'Hide settings') : t('toolbar.show-settings', 'Show settings')}
        >
          <SettingsIcon size={18} />
        </IconButton>
      </div>

      <DownloadSettingsModal
        isOpen={isSummaryOpen}
        onClose={() => setIsSummaryOpen(false)}
        onConfirm={handleConfirmDownload}
        confirmLabel={t('toolbar.download-all', 'Download all')}
        isConfirmDisabled={!canDownloadAll}
        isConfirmLoading={isExporting}
        photoCount={photoCount}
      />
      <ExportProgressDialog isOpen={isExporting} progress={progress} isCancelling={isCancelling} onCancel={cancelDownloadAll} />
    </header>
  );
};

export default TopToolbar;

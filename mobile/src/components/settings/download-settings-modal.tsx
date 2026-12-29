import React from 'react';
import { Capacitor } from '@capacitor/core';
import { useTranslation } from 'react-i18next';
import { useSettingsStore } from '../../stores/settings-store';
import { useUIStore } from '../../stores/ui-store';
import Button from '../ui/button';
import Dialog from '../ui/dialog';

interface DownloadSettingsModalProps {
  isOpen: boolean;
  onClose: () => void;
  onConfirm: () => void;
  confirmLabel: string;
  title?: string;
  isConfirmDisabled?: boolean;
  isConfirmLoading?: boolean;
  photoCount?: number;
}

const DownloadSettingsModal: React.FC<DownloadSettingsModalProps> = ({ isOpen, onClose, onConfirm, confirmLabel, title, isConfirmDisabled = false, isConfirmLoading = false, photoCount }) => {
  const { t } = useTranslation();
  const exportToJpeg = useSettingsStore((state) => state.exportToJpeg);
  const quality = useSettingsStore((state) => state.quality);
  const enableFixImageWidth = useSettingsStore((state) => state.enableFixImageWidth);
  const fixImageWidth = useSettingsStore((state) => state.fixImageWidth);
  const ratio = useSettingsStore((state) => state.ratio);
  const setSettingsTab = useUIStore((state) => state.setSettingsTab);

  const rows: { label: string; value: string }[] = [
    { label: t('export.format.type', 'File format'), value: exportToJpeg ? 'JPEG' : 'PNG' },
    { label: t('export.quality', 'Quality'), value: exportToJpeg ? `${Math.round(quality * 100)}%` : t('output.quality-lossless', 'Lossless') },
    { label: t('root.settings.image-width', 'Image width (px)'), value: enableFixImageWidth ? `${fixImageWidth} px` : t('export.width.disabled', 'Keep original size') },
    { label: t('output.aspect-ratio', 'Aspect ratio'), value: ratio === 'free' ? t('output.ratio-free', 'Free (keep original)') : ratio },
  ];

  if (photoCount !== undefined) {
    rows.push({ label: t('download.photos', 'Photos'), value: String(photoCount) });
  }

  const note = Capacitor.isNativePlatform()
    ? t('mobile.download.desc.native', 'In the app, exported images are saved directly to your photo library.')
    : photoCount === undefined || photoCount > 1
      ? t('download.split-note', 'Very large exports are split into several ZIP files.')
      : null;

  const handleChangeSettings = () => {
    onClose();
    setSettingsTab('output');
  };

  return (
    <Dialog isOpen={isOpen} onClose={onClose} title={title || t('download.settings.title', 'Download settings')} bodyClassName="overflow-y-auto overscroll-contain p-0">
      <dl className="px-4 pt-2">
        {rows.map((row) => (
          <div key={row.label} className="flex items-baseline justify-between gap-4 border-b border-border py-3 text-[13px] leading-5 last:border-b-0">
            <dt className="text-muted-foreground">{row.label}</dt>
            <dd className="text-right font-semibold tabular-nums text-foreground">{row.value}</dd>
          </div>
        ))}
      </dl>
      {note && <p className="px-4 pb-4 pt-2 text-[12px] leading-4 text-muted-foreground">{note}</p>}
      <div className="flex flex-wrap items-center justify-between gap-2 border-t border-border px-4 py-3">
        <Button variant="ghost" onClick={handleChangeSettings}>
          {t('download.change-in-settings', 'Change in settings')}
        </Button>
        <div className="flex items-center gap-2">
          <Button variant="outline" onClick={onClose}>
            {t('common.cancel', 'Cancel')}
          </Button>
          <Button variant="primary" onClick={onConfirm} disabled={isConfirmDisabled || isConfirmLoading} isLoading={isConfirmLoading}>
            {confirmLabel}
          </Button>
        </div>
      </div>
    </Dialog>
  );
};

export default DownloadSettingsModal;

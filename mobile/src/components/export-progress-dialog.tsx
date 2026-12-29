import React, { useRef } from 'react';
import { useTranslation } from 'react-i18next';
import type { DownloadAllProgress } from '../core/export/download-all';
import Button from './ui/button';
import Dialog from './ui/dialog';
import ProgressBar from './ui/progress-bar';

interface ExportProgressDialogProps {
  isOpen: boolean;
  progress: DownloadAllProgress;
  isCancelling: boolean;
  onCancel: () => void;
}

const ExportProgressDialog: React.FC<ExportProgressDialogProps> = ({ isOpen, progress, isCancelling, onCancel }) => {
  const { t } = useTranslation();
  const cancelRef = useRef<HTMLButtonElement>(null);
  const title = t('download.batch-title', 'Downloading photos');
  const percent = progress.total > 0 ? Math.round((Math.min(progress.current, progress.total) / progress.total) * 100) : 0;

  return (
    <Dialog isOpen={isOpen} onClose={onCancel} title={title} hideCloseButton initialFocusRef={cancelRef}>
      <div className="flex flex-col gap-6">
        <div className="space-y-2">
          <ProgressBar value={progress.current} max={progress.total} label={title} />
          <div className="flex items-baseline justify-between gap-4 text-xs leading-4">
            <p className="min-w-0 truncate text-foreground">{progress.currentFileName}</p>
            <p className="shrink-0 tabular-nums text-muted-foreground">{percent}%</p>
          </div>
        </div>
        <div className="flex justify-end">
          <Button ref={cancelRef} variant="outline" onClick={onCancel} disabled={isCancelling}>
            {isCancelling ? t('download.cancelling', 'Cancelling…') : t('common.cancel', 'Cancel')}
          </Button>
        </div>
      </div>
    </Dialog>
  );
};

export default ExportProgressDialog;

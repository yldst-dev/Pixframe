import { useTranslation } from 'react-i18next';
import { useUIStore } from '../../../stores/ui-store';
import PfLoader from '../../../components/ui/pf-loader';
import ProgressBar from '../../../components/ui/progress-bar';

interface LoadingOverlayProps {
  current: number;
  total: number;
  currentFileName: string;
}

export const LoadingOverlay = ({ current, total, currentFileName }: LoadingOverlayProps) => {
  const { t } = useTranslation();
  const hasProgress = total > 0;

  return (
    <div className="pf-fade-in fixed inset-0 z-[200] flex items-center justify-center bg-foreground/40 p-4">
      <div role="status" aria-live="polite" className="w-full max-w-xs space-y-4 border border-border bg-background p-6 text-foreground shadow-sm">
        <div className="flex items-center gap-3">
          <PfLoader className="h-8 w-8 shrink-0 text-primary" />
          <div className="min-w-0 flex-1">
            <h2 className="text-sm font-semibold leading-5">{t('dialog.processing-title', 'Processing photos')}</h2>
            <p className="text-xs leading-4 tabular-nums text-muted-foreground">{hasProgress ? `${Math.min(Math.max(current, 0), total)} / ${total}` : '…'}</p>
          </div>
        </div>
        <ProgressBar value={current} max={total} label={t('dialog.processing-title', 'Processing photos')} />
        <div className="space-y-1">
          <p className="truncate text-xs leading-4 text-foreground">{currentFileName || t('root.heif-processing', 'HEIC/HEIF files may take longer to convert')}</p>
          <p className="text-xs leading-4 text-muted-foreground">{t('root.processing', 'This may take a while depending on your device.')}</p>
        </div>
      </div>
    </div>
  );
};

const Loading = () => {
  const loading = useUIStore((state) => state.loading);
  const loadingProgress = useUIStore((state) => state.loadingProgress);

  if (!loading) return null;

  return <LoadingOverlay current={loadingProgress.current} total={loadingProgress.total} currentFileName={loadingProgress.currentFileName} />;
};

export default Loading;

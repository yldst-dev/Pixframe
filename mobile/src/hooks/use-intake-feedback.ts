import { useEffect } from 'react';
import { useTranslation } from 'react-i18next';
import { showToast, summarizeNames, truncateFileName } from '../core/toast';
import { useUIStore, type IntakeFailureReason } from '../stores/ui-store';

export const useIntakeFeedback = () => {
  const { t } = useTranslation();
  const intakeReport = useUIStore((state) => state.photoIntakeReport);

  useEffect(() => {
    if (!intakeReport) return;

    const { addedCount, queuedCount, failures } = intakeReport;
    const getReasonLabel = (reason: IntakeFailureReason): string => {
      switch (reason) {
        case 'unsupported':
          return t('toast.reason-unsupported', 'unsupported format');
        case 'decode-failed':
          return t('toast.reason-decode-failed', 'could not be read');
        case 'heic-failed':
          return t('toast.reason-heic-failed', 'HEIC conversion failed');
        default:
          return t('toast.reason-unknown', 'failed');
      }
    };

    const lines: string[] = [];
    if (addedCount > 0) {
      lines.push(t('toast.photos-added', '{{count}} added', { count: addedCount }));
    }
    if (failures.length > 0) {
      lines.push(
        t('toast.photos-skipped', '{{count}} skipped: {{names}}', {
          count: failures.length,
          names: summarizeNames(
            failures.map((failure) => `${truncateFileName(failure.name)} (${getReasonLabel(failure.reason)})`),
            (count) => t('toast.and-more', 'and {{count}} more', { count }),
          ),
          interpolation: { escapeValue: false },
        }),
      );
    }
    if (queuedCount > 0) {
      lines.push(t('toast.photos-waiting', '{{count}} waiting to load', { count: queuedCount }));
    }

    if (lines.length > 0) {
      showToast({ message: lines.join('\n'), variant: addedCount === 0 && failures.length > 0 ? 'error' : 'default', durationMs: failures.length > 0 ? 7000 : 4000 });
    }
    useUIStore.getState().setPhotoIntakeReport(null);
  }, [intakeReport, t]);
};

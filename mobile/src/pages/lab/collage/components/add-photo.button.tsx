import { useTranslation } from 'react-i18next';
import { IoAddOutline, IoFolderOpenOutline, IoImagesOutline } from 'react-icons/io5';
import Button from '../../../../components/ui/button';
import type { IntakeFailureReason } from '../../../../core/intake-failure';
import { classifyIntakeFiles, createPhotos, MAX_COLLAGE_PHOTOS } from '../../../../core/photo-intake';
import { showToast, summarizeNames, truncateFileName } from '../../../../core/toast';
import { openFileBrowser, openPhotoLibrary } from '../../../../utils/image-file-picker';
import { shouldUseNativePicker } from '../../../../utils/native-image-picker';
import { useStore } from '../store';

const AddPhotoButton = () => {
  const { t } = useTranslation();
  const isLoading = useStore((state) => state.loading);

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

  const processFiles = async (files: File[]) => {
    const { photos: existingPhotos, loading, setLoading, setLoadingProgress } = useStore.getState();
    if (files.length === 0 || loading) return;

    const { supportedFiles, unsupportedFailures } = classifyIntakeFiles(files);
    const availableSlots = Math.max(0, MAX_COLLAGE_PHOTOS - existingPhotos.length);
    const acceptedFiles = supportedFiles.slice(0, availableSlots);
    const overflowFailures = supportedFiles.slice(availableSlots).map((file) => ({ name: file.name, reason: 'unknown' as const }));
    setLoading(true);
    setLoadingProgress({ current: 0, total: acceptedFiles.length, currentFileName: acceptedFiles[0]?.name ?? '' });

    try {
      const result = await createPhotos(acceptedFiles, {
        onProgress: (current, total, file) => setLoadingProgress({ current, total, currentFileName: file.name }),
      });
      const failures = [...unsupportedFailures, ...overflowFailures, ...result.failures];

      if (result.photos.length > 0) {
        const { photos, setPhotos } = useStore.getState();
        setPhotos([...photos, ...result.photos]);
      }

      const lines: string[] = [];
      if (result.photos.length > 0) {
        lines.push(t('toast.photos-added', '{{count}} added', { count: result.photos.length }));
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
      if (lines.length > 0) {
        showToast({ message: lines.join('\n'), variant: result.photos.length === 0 ? 'error' : 'default', durationMs: failures.length > 0 ? 7000 : 4000 });
      }
    } catch (error) {
      console.error(`Failed to add photos to the collage (files: ${files.length})`, error instanceof Error ? error.message : 'Unknown error');
      showToast({ message: t('fail-to-load-photos', 'Failed to load photos.'), variant: 'error' });
    } finally {
      setLoading(false);
    }
  };

  const pick = (open: () => Promise<File[]>) => {
    void open()
      .then(processFiles)
      .catch((error) => {
        console.error('Failed to open the photo picker', error instanceof Error ? error.message : 'Unknown error');
        showToast({ message: t('toast.picker-failed', 'Could not open the photo picker.'), variant: 'error' });
      });
  };

  if (!shouldUseNativePicker()) {
    return (
      <Button variant="primary" size="lg" disabled={isLoading} onClick={() => pick(openFileBrowser)}>
        <IoAddOutline size={20} aria-hidden="true" />
        {t('root.add-photo', 'Add Photo')}
      </Button>
    );
  }

  return (
    <>
      <Button variant="primary" size="lg" disabled={isLoading} onClick={() => pick(openPhotoLibrary)}>
        <IoImagesOutline size={20} aria-hidden="true" />
        {t('picker.photo-library', 'Photo Library')}
      </Button>
      <Button variant="outline" size="lg" disabled={isLoading} onClick={() => pick(openFileBrowser)}>
        <IoFolderOpenOutline size={20} aria-hidden="true" />
        {t('picker.browse-files', 'Browse Files')}
      </Button>
    </>
  );
};

export default AddPhotoButton;

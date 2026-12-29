import { useCallback, useEffect } from 'react';
import type { IntakeFailure } from '../core/intake-failure';
import { MAX_ACTIVE_PHOTOS, classifyIntakeFiles, createIntakeReport, createPhotos, getReservedPhotoCount, runIntakeBatch, splitIncomingFiles } from '../core/photo-intake';
import type Photo from '../core/photo';
import { usePhotoStore } from '../stores/photo-store';
import { useUIStore } from '../stores/ui-store';

type IntakeSource = 'manual' | 'queue';

interface UsePhotoIntakeOptions {
  onManualPhotosAdded?: (startIndex: number, addedCount: number) => void;
  onError?: (file: File, error: unknown) => void;
}

const publishReport = (source: IntakeSource, addedCount: number, queuedCount: number, failures: IntakeFailure[]) => {
  const report = source === 'queue' && failures.length === 0 ? null : createIntakeReport(addedCount, queuedCount, failures);
  if (report) {
    useUIStore.getState().setPhotoIntakeReport(report);
  }
};

export const usePhotoIntake = ({ onManualPhotosAdded, onError }: UsePhotoIntakeOptions = {}) => {
  const loading = useUIStore((state) => state.loading);
  const photosLength = usePhotoStore((state) => state.photos.length);
  const queuedFilesLength = usePhotoStore((state) => state.queuedFiles.length);

  const processFiles = useCallback(
    async (files: File[], source: IntakeSource, earlyFailures: IntakeFailure[] = [], queuedCount = 0) => {
      if (!files.length) return 0;

      return runIntakeBatch(
        files.length,
        async () => {
          useUIStore.getState().setLoadingProgress({
            current: 0,
            total: files.length,
            currentFileName: files[0]?.name || '',
          });

          let addedCount = 0;
          let created: Photo[] = [];
          let failures = [...earlyFailures];

          try {
            const result = await createPhotos(files, {
              onProgress: (current, total, file) => {
                useUIStore.getState().setLoadingProgress({
                  current,
                  total,
                  currentFileName: file.name,
                });
              },
              onError,
            });
            failures.push(...result.failures);
            created = result.photos;

            if (created.length > 0) {
              const photoStore = usePhotoStore.getState();
              const startIndex = photoStore.photos.length;
              photoStore.addPhotos(created);
              addedCount = created.length;

              if (source === 'manual') {
                onManualPhotosAdded?.(startIndex, addedCount);
              }
            }
          } catch (error) {
            console.error(`Failed to add photos (source: ${source}, files: ${files.length})`, error instanceof Error ? error.message : 'Unknown error');
            if (addedCount === 0) {
              created.forEach((photo) => photo.dispose());
              failures = [...earlyFailures, ...files.map((file): IntakeFailure => ({ name: file.name, reason: 'unknown' }))];
            }
          }

          publishReport(source, addedCount, source === 'manual' ? queuedCount : usePhotoStore.getState().queuedFiles.length, failures);
          return addedCount;
        },
        {
          onBusy: () => useUIStore.getState().setLoading(true),
          onIdle: () => useUIStore.getState().setLoading(false),
        },
      );
    },
    [onManualPhotosAdded, onError],
  );

  const addFiles = useCallback(
    async (inputFiles: File[] | FileList) => {
      const files = Array.from(inputFiles);
      if (!files.length) return;

      const { supportedFiles, unsupportedFailures } = classifyIntakeFiles(files);
      const photoStore = usePhotoStore.getState();
      const { acceptedFiles, queuedFiles } = splitIncomingFiles(photoStore.photos.length + getReservedPhotoCount(), supportedFiles);

      if (queuedFiles.length > 0) {
        photoStore.enqueueFiles(queuedFiles);
      }

      if (!acceptedFiles.length) {
        publishReport('manual', 0, queuedFiles.length, unsupportedFailures);
        return;
      }

      await processFiles(acceptedFiles, 'manual', unsupportedFailures, queuedFiles.length);
    },
    [processFiles],
  );

  useEffect(() => {
    if (loading) return;

    const photoStore = usePhotoStore.getState();
    const availableSlots = MAX_ACTIVE_PHOTOS - photoStore.photos.length - getReservedPhotoCount();

    if (availableSlots <= 0 || photoStore.queuedFiles.length === 0) return;

    const queuedFiles = photoStore.takeQueuedFiles(availableSlots);
    if (!queuedFiles.length) return;

    void processFiles(queuedFiles, 'queue');
  }, [loading, photosLength, queuedFilesLength, processFiles]);

  return {
    addFiles,
    maxActivePhotos: MAX_ACTIVE_PHOTOS,
  };
};

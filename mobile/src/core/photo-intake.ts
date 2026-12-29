import Photo from './photo';
import { getFailureReason, type IntakeFailure } from './intake-failure';

export const MAX_ACTIVE_PHOTOS = 500;
export const MAX_COLLAGE_PHOTOS = 100;
export const MAX_FILE_SIZE_BYTES = 100 * 1024 * 1024;
export const PHOTO_CONCURRENCY = 3;

const HEIF_NAME = /\.(heic|heif)$/i;
const IMAGE_NAME = /\.(jpe?g|png|gif|webp|bmp|tiff?|avif)$/i;
const SVG_NAME = /\.svgz?$/i;

let reservedPhotoCount = 0;
let pendingBatchCount = 0;
let batchChain: Promise<unknown> = Promise.resolve();
let reportSequence = 0;

export interface PhotoIntakeReport {
  id: number;
  addedCount: number;
  queuedCount: number;
  failures: IntakeFailure[];
}

export const getReservedPhotoCount = (): number => reservedPhotoCount;

export const isSupportedImageFile = (file: File): boolean => {
  if (file.size > MAX_FILE_SIZE_BYTES) {
    return false;
  }

  const mimeType = file.type.toLowerCase();
  if (mimeType === 'image/svg+xml' || SVG_NAME.test(file.name)) {
    return false;
  }

  return mimeType.startsWith('image/') || HEIF_NAME.test(file.name) || (mimeType === '' && IMAGE_NAME.test(file.name));
};

export const classifyIntakeFiles = (files: File[]) => {
  const supportedFiles: File[] = [];
  const unsupportedFailures: IntakeFailure[] = [];

  for (const file of files) {
    if (isSupportedImageFile(file)) {
      supportedFiles.push(file);
    } else {
      unsupportedFailures.push({ name: file.name, reason: 'unsupported' });
    }
  }

  return { supportedFiles, unsupportedFailures };
};

export const splitIncomingFiles = (currentActiveCount: number, files: File[]) => {
  const availableSlots = Math.max(0, MAX_ACTIVE_PHOTOS - Math.max(0, currentActiveCount));
  return {
    acceptedFiles: files.slice(0, availableSlots),
    queuedFiles: files.slice(availableSlots),
  };
};

export const createIntakeReport = (addedCount: number, queuedCount: number, failures: IntakeFailure[]): PhotoIntakeReport | null => {
  if (addedCount === 0 && queuedCount === 0 && failures.length === 0) {
    return null;
  }

  reportSequence += 1;
  return { id: reportSequence, addedCount, queuedCount, failures };
};

interface IntakeBatchHooks {
  onBusy: () => void;
  onIdle: () => void;
}

export const runIntakeBatch = <T>(fileCount: number, task: () => Promise<T>, hooks: IntakeBatchHooks): Promise<T> => {
  if (pendingBatchCount === 0) {
    hooks.onBusy();
  }

  reservedPhotoCount += fileCount;
  pendingBatchCount += 1;

  const run = async (): Promise<T> => {
    try {
      return await task();
    } finally {
      reservedPhotoCount -= fileCount;
      pendingBatchCount -= 1;
      if (pendingBatchCount === 0) {
        hooks.onIdle();
      }
    }
  };

  const result = batchChain.then(run);
  batchChain = result.catch(() => undefined);
  return result;
};

export const mapWithConcurrency = async <T, R>(items: T[], limit: number, worker: (item: T, index: number) => Promise<R>): Promise<R[]> => {
  const results = new Array<R>(items.length);
  let cursor = 0;

  const runLane = async (): Promise<void> => {
    while (cursor < items.length) {
      const index = cursor;
      cursor += 1;
      results[index] = await worker(items[index], index);
    }
  };

  await Promise.all(Array.from({ length: Math.min(Math.max(1, limit), items.length) }, runLane));
  return results;
};

const notify = (label: string, callback: () => void): void => {
  try {
    callback();
  } catch (error) {
    console.error(label, error instanceof Error ? error.message : 'Unknown error');
  }
};

interface CreatePhotosOptions {
  onProgress?: (current: number, total: number, file: File) => void;
  onError?: (file: File, error: unknown) => void;
}

export interface CreatePhotosResult {
  photos: Photo[];
  failures: IntakeFailure[];
}

export const createPhotos = async (files: File[], options: CreatePhotosOptions = {}): Promise<CreatePhotosResult> => {
  let completedCount = 0;

  const outcomes = await mapWithConcurrency(files, PHOTO_CONCURRENCY, async (file) => {
    let photo: Photo | null = null;
    let failure: IntakeFailure | null = null;

    try {
      photo = await Photo.create(file);
    } catch (error) {
      console.error(`Failed to create photo from file: ${file.name}`, error);
      failure = { name: file.name, reason: getFailureReason(error) };
      notify(`Photo intake error callback failed for file: ${file.name}`, () => options.onError?.(file, error));
    }

    completedCount += 1;
    notify(`Photo intake progress callback failed for file: ${file.name}`, () => options.onProgress?.(completedCount, files.length, file));
    return { photo, failure };
  });

  return {
    photos: outcomes.flatMap(({ photo }) => (photo ? [photo] : [])),
    failures: outcomes.flatMap(({ failure }) => (failure ? [failure] : [])),
  };
};

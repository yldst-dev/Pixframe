export const DEFAULT_MAX_PART_BYTES = 400 * 1024 * 1024;
export const PART_DOWNLOAD_GAP_MS = 600;

export interface PartFile {
  blob: Blob;
  filename: string;
}

export interface IndexedPartFile {
  file: PartFile;
  photoIndex: number;
}

export interface PartZip {
  readonly size: number;
  addFile: (file: PartFile) => void;
  finalize: () => Promise<Blob>;
}

export interface RangeProgress {
  offset: number;
  total: number;
}

export interface SavePartInput {
  blob: Blob;
  partNumber: number;
  partCount: number;
  exportedTotal: number;
}

export interface WriteZipPartsOptions {
  total: number;
  maxPartBytes: number;
  renderRange: (start: number, end: number, progress: RangeProgress) => AsyncIterable<IndexedPartFile>;
  createZip: () => PartZip;
  savePart: (part: SavePartInput) => Promise<void>;
  pause: (ms: number) => Promise<void>;
  signal?: AbortSignal;
}

export interface WriteZipPartsResult {
  exportedCount: number;
  partCount: number;
  cancelled: boolean;
}

export const writeZipParts = async (options: WriteZipPartsOptions): Promise<WriteZipPartsResult> => {
  const { total, renderRange, createZip, savePart, pause, signal } = options;
  const maxPartBytes = Number.isFinite(options.maxPartBytes) && options.maxPartBytes > 0 ? options.maxPartBytes : DEFAULT_MAX_PART_BYTES;
  const isCancelled = (): boolean => signal?.aborted === true;

  let zip: PartZip | null = createZip();
  let zipFileCount = 0;
  let firstPart: Blob | null = null;
  let firstPartFileCount = 0;
  let exportedTotal = 0;
  const partStarts: number[] = [];

  for await (const { file, photoIndex } of renderRange(0, total, { offset: 0, total })) {
    if (isCancelled()) {
      return { exportedCount: 0, partCount: 0, cancelled: true };
    }

    await pause(0);

    if (zipFileCount > 0 && zip.size + file.blob.size > maxPartBytes) {
      if (partStarts.length === 0) {
        firstPart = await zip.finalize();
        firstPartFileCount = zipFileCount;
      }
      partStarts.push(photoIndex);
      zip = createZip();
      zipFileCount = 0;
    }

    zip.addFile(file);
    zipFileCount += 1;
    exportedTotal += 1;
  }

  if (isCancelled()) {
    return { exportedCount: 0, partCount: 0, cancelled: true };
  }

  if (exportedTotal === 0) {
    return { exportedCount: 0, partCount: 0, cancelled: false };
  }

  const partCount = partStarts.length + 1;
  let savedParts = 0;
  let savedFiles = 0;

  const emit = async (blob: Blob, fileCount: number): Promise<boolean> => {
    if (isCancelled()) return false;
    if (savedParts > 0) await pause(PART_DOWNLOAD_GAP_MS);
    if (isCancelled()) return false;

    await savePart({ blob, partNumber: savedParts + 1, partCount, exportedTotal });
    savedParts += 1;
    savedFiles += fileCount;
    return true;
  };

  const finish = (): WriteZipPartsResult => ({ exportedCount: savedFiles, partCount: savedParts, cancelled: isCancelled() });

  if (partCount === 1) {
    await emit(await zip.finalize(), zipFileCount);
    return finish();
  }

  if (firstPart === null || !(await emit(firstPart, firstPartFileCount))) {
    return finish();
  }
  firstPart = null;

  if (partCount === 2) {
    await emit(await zip.finalize(), zipFileCount);
    return finish();
  }

  zip = null;
  const rerenderStart = partStarts[0];
  const rerenderTotal = total + (total - rerenderStart);

  for (let part = 2; part <= partCount; part += 1) {
    const start = partStarts[part - 2];
    const end = part < partCount ? partStarts[part - 1] : total;
    const partZip = createZip();
    let partFileCount = 0;

    for await (const { file } of renderRange(start, end, { offset: total + (start - rerenderStart), total: rerenderTotal })) {
      if (isCancelled()) {
        return finish();
      }

      await pause(0);
      partZip.addFile(file);
      partFileCount += 1;
    }

    if (partFileCount > 0 && !(await emit(await partZip.finalize(), partFileCount))) {
      return finish();
    }
  }

  return finish();
};

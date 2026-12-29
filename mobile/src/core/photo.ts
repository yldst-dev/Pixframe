import { load, type Tags } from 'exifreader';
import ExifMetadata from './exif-metadata/exif-metadata';
import overrideExifMetadata from './exif-metadata/override-exif-metadata';
import free from './drawing/free';
import { canvasToBlob } from './export/encode';
import { PhotoCreateError } from './intake-failure';
import { SafeStorage } from '../utils/safe-storage';

const THUMBNAIL_LONG_EDGE = 256;
const THUMBNAIL_QUALITY = 0.8;
const HEIC_JPEG_QUALITY = 0.95;
const MAX_FILE_SIZE_BYTES = 100 * 1024 * 1024;
const MAX_IMAGE_PIXELS = 160_000_000;

interface DecodedImage {
  source: CanvasImageSource;
  width: number;
  height: number;
  release: () => void;
}

let photoSequence = 0;
let heicQueue: Promise<unknown> = Promise.resolve();

const createPhotoId = (): string => {
  photoSequence += 1;
  return typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function' ? crypto.randomUUID() : `photo-${Date.now().toString(36)}-${photoSequence}`;
};

const parseTakenAt = (value: string | undefined): Date | null => {
  const trimmed = value?.trim();
  if (!trimmed) return null;

  const parsed = new Date(/^\d{4}-\d{2}-\d{2}$/.test(trimmed) ? `${trimmed}T00:00:00` : trimmed);
  return Number.isNaN(parsed.getTime()) ? null : parsed;
};

const isHeifFile = (file: File): boolean => {
  const name = file.name.toLowerCase();
  return file.type === 'image/heic' || file.type === 'image/heif' || name.endsWith('.heic') || name.endsWith('.heif');
};

const runHeicExclusive = <T>(task: () => Promise<T>): Promise<T> => {
  const result = heicQueue.then(task);
  heicQueue = result.catch(() => undefined);
  return result;
};

const convertHeif = (file: File): Promise<File> =>
  runHeicExclusive(async () => {
    try {
      const { default: heic2any } = await import('heic2any');
      const output = await heic2any({ blob: file, toType: 'image/jpeg', quality: HEIC_JPEG_QUALITY });
      const converted = Array.isArray(output) ? output[0] : output;
      const jpegName = /\.(heic|heif)$/i.test(file.name) ? file.name.replace(/\.(heic|heif)$/i, '.jpg') : `${file.name}.jpg`;
      return new File([converted], jpegName, { type: 'image/jpeg', lastModified: file.lastModified });
    } catch (error) {
      console.error('Failed to convert HEIC/HEIF file:', error);
      throw new PhotoCreateError('heic-failed', `Failed to process HEIC/HEIF file: ${file.name}. ${error instanceof Error ? error.message : 'Unknown error'}`);
    }
  });

const decodeWithBitmap = async (file: Blob): Promise<DecodedImage> => {
  const bitmap = await createImageBitmap(file, { imageOrientation: 'from-image' });
  return { source: bitmap, width: bitmap.width, height: bitmap.height, release: () => bitmap.close() };
};

const decodeWithImage = async (file: Blob): Promise<DecodedImage> => {
  const url = URL.createObjectURL(file);
  const image = new Image();
  try {
    await new Promise<void>((resolve, reject) => {
      image.onload = () => resolve();
      image.onerror = () => reject(new Error('Image element failed to load'));
      image.src = url;
    });
  } catch (error) {
    URL.revokeObjectURL(url);
    throw error;
  }
  return {
    source: image,
    width: image.naturalWidth,
    height: image.naturalHeight,
    release: () => {
      image.onload = null;
      image.onerror = null;
      image.removeAttribute('src');
      URL.revokeObjectURL(url);
    },
  };
};

const decodeImage = async (file: Blob): Promise<DecodedImage> => {
  if (typeof createImageBitmap === 'function') {
    try {
      return await decodeWithBitmap(file);
    } catch (error) {
      console.warn('createImageBitmap failed, falling back to an image element:', error instanceof Error ? error.message : 'Unknown error');
    }
  }

  return await decodeWithImage(file);
};

const createThumbnailBlob = async (decoded: DecodedImage): Promise<Blob> => {
  const scale = Math.min(1, THUMBNAIL_LONG_EDGE / Math.max(decoded.width, decoded.height));
  const canvas = document.createElement('canvas');
  canvas.width = Math.max(1, Math.round(decoded.width * scale));
  canvas.height = Math.max(1, Math.round(decoded.height * scale));

  try {
    const context = canvas.getContext('2d');
    if (!context) {
      throw new Error('Failed to create 2D context for thumbnail');
    }

    context.fillStyle = '#ffffff';
    context.fillRect(0, 0, canvas.width, canvas.height);
    context.imageSmoothingQuality = 'high';
    context.drawImage(decoded.source, 0, 0, canvas.width, canvas.height);
    return await canvasToBlob(canvas, 'image/jpeg', THUMBNAIL_QUALITY);
  } finally {
    free(canvas);
  }
};

const inspectImage = async (file: File): Promise<{ width: number; height: number; thumbnail: Blob | null }> => {
  let decoded: DecodedImage;
  try {
    decoded = await decodeImage(file);
  } catch (error) {
    console.error(`Failed to decode image: ${file.name}`, error instanceof Error ? error.message : 'Unknown error');
    throw new PhotoCreateError('decode-failed', `Failed to load image: ${file.name}`);
  }

  try {
    const { width, height } = decoded;
    if (!(width > 0 && height > 0) || width * height > MAX_IMAGE_PIXELS) {
      throw new PhotoCreateError('decode-failed', `Failed to load image: ${file.name}`);
    }

    let thumbnail: Blob | null = null;
    try {
      thumbnail = await createThumbnailBlob(decoded);
    } catch (error) {
      console.error(`Failed to create thumbnail: ${file.name}`, error instanceof Error ? error.message : 'Unknown error');
    }

    return { width, height, thumbnail };
  } finally {
    decoded.release();
  }
};

class Photo {
  private lazyImage: HTMLImageElement | null = null;
  private lazyImageUrl: string | null = null;
  private isDisposed = false;

  private constructor(
    public readonly id: string,
    public readonly file: File,
    public readonly metadata: ExifMetadata,
    public readonly width: number,
    public readonly height: number,
    public readonly thumbnail: string,
  ) {}

  public static async create(file: File): Promise<Photo> {
    if (file.size > MAX_FILE_SIZE_BYTES) {
      throw new PhotoCreateError('unsupported', `File exceeds size limit: ${file.name}`);
    }

    const metadataPromise = load(file).catch((error) => {
      console.error('Failed to parse EXIF metadata:', error);
      return {} as Tags;
    });

    const processedFile = isHeifFile(file) ? await convertHeif(file) : file;
    const { width, height, thumbnail } = await inspectImage(processedFile);
    const metadata = new ExifMetadata(await metadataPromise);

    return new Photo(createPhotoId(), processedFile, metadata, width, height, URL.createObjectURL(thumbnail ?? processedFile));
  }

  public get image(): HTMLImageElement {
    if (!this.lazyImage) {
      this.lazyImage = new Image();
      if (!this.isDisposed) {
        this.lazyImageUrl = URL.createObjectURL(this.file);
        this.lazyImage.width = this.width;
        this.lazyImage.height = this.height;
        this.lazyImage.src = this.lazyImageUrl;
      }
    }

    return this.lazyImage;
  }

  public async loadImage(): Promise<HTMLImageElement> {
    const image = this.image;
    if (!image.complete) {
      await new Promise<void>((resolve, reject) => {
        image.addEventListener('load', () => resolve(), { once: true });
        image.addEventListener('error', () => reject(new Error(`Failed to load image: ${this.file.name}`)), { once: true });
      });
    }

    if (typeof image.decode === 'function') {
      await image.decode();
    }

    return image;
  }

  public dispose(): void {
    this.isDisposed = true;
    URL.revokeObjectURL(this.thumbnail);
    if (this.lazyImageUrl) {
      URL.revokeObjectURL(this.lazyImageUrl);
      this.lazyImageUrl = null;
    }
  }

  public get make(): string {
    if (!SafeStorage.getBooleanItem('showCameraMaker', true)) return '';
    return overrideExifMetadata()?.make || SafeStorage.getItem('overrideCameraMaker', '') || this.metadata.make || '';
  }

  public get model(): string {
    if (!SafeStorage.getBooleanItem('showCameraModel', true)) return '';
    return overrideExifMetadata()?.model || SafeStorage.getItem('overrideCameraModel', '') || this.metadata.model || '';
  }

  public get lensModel(): string {
    if (!SafeStorage.getBooleanItem('showLensModel', true)) {
      return '';
    }

    return overrideExifMetadata()?.lensModel || SafeStorage.getItem('overrideLensModel', '') || this.metadata.lensModel || '';
  }

  public get focalLength(): string {
    const override = overrideExifMetadata();

    if (SafeStorage.getBooleanItem('focalLengthRatioMode', false)) {
      const focalLength = parseFloat((override?.focalLength || this.metadata.focalLength || '').replace(' mm', ''));
      if (!Number.isFinite(focalLength) || focalLength <= 0) return '';
      return (focalLength * SafeStorage.getNumberItem('focalLengthRatio', 1)).toFixed(0) + 'mm';
    }

    return !SafeStorage.getBooleanItem('focalLength35mmMode', true)
      ? override?.focalLength || this.metadata.focalLength || ''
      : override?.focalLengthIn35mm || this.metadata.focalLengthIn35mm || override?.focalLength || this.metadata.focalLength || '';
  }

  public get fNumber(): string {
    return overrideExifMetadata()?.fNumber || this.metadata.fNumber || '';
  }

  public get iso(): string {
    return overrideExifMetadata()?.iso || this.metadata.iso || '';
  }

  public get exposureTime(): string {
    return overrideExifMetadata()?.exposureTime || this.metadata.exposureTime || '';
  }

  public get takenAt(): string {
    const takenAt = parseTakenAt(overrideExifMetadata()?.takenAt || this.metadata.takenAt);
    if (!takenAt) return '';

    switch (SafeStorage.getItem('dateNotation', '2001/01/01 01:01:01') as string) {
      case '2001/01/01 01:01:01':
        return `${takenAt.getFullYear()}/${(takenAt.getMonth() + 1).toString().padStart(2, '0')}/${takenAt.getDate().toString().padStart(2, '0')} ${takenAt
          .getHours()
          .toString()
          .padStart(2, '0')}:${takenAt.getMinutes().toString().padStart(2, '0')}:${takenAt.getSeconds().toString().padStart(2, '0')}`;

      case '2001-01-01 01:01:01':
        return `${takenAt.getFullYear()}-${(takenAt.getMonth() + 1).toString().padStart(2, '0')}-${takenAt.getDate().toString().padStart(2, '0')} ${takenAt
          .getHours()
          .toString()
          .padStart(2, '0')}:${takenAt.getMinutes().toString().padStart(2, '0')}:${takenAt.getSeconds().toString().padStart(2, '0')}`;

      case '2001年01月01日 01時01分':
        return `${takenAt.getFullYear()}年${(takenAt.getMonth() + 1).toString().padStart(2, '0')}月${takenAt.getDate().toString().padStart(2, '0')}日 ${takenAt
          .getHours()
          .toString()
          .padStart(2, '0')}時${takenAt.getMinutes().toString().padStart(2, '0')}分`;

      case '2001년 01월 01일 01시 01분':
        return `${takenAt.getFullYear()}년 ${(takenAt.getMonth() + 1).toString().padStart(2, '0')}월 ${takenAt.getDate().toString().padStart(2, '0')}일 ${takenAt
          .getHours()
          .toString()
          .padStart(2, '0')}시 ${takenAt.getMinutes().toString().padStart(2, '0')}분`;

      case '2001/01/01':
        return `${takenAt.getFullYear()}/${(takenAt.getMonth() + 1).toString().padStart(2, '0')}/${takenAt.getDate().toString().padStart(2, '0')}`;

      case '2001-01-01':
        return `${takenAt.getFullYear()}-${(takenAt.getMonth() + 1).toString().padStart(2, '0')}-${takenAt.getDate().toString().padStart(2, '0')}`;

      case '2001年01月01日':
        return `${takenAt.getFullYear()}年${(takenAt.getMonth() + 1).toString().padStart(2, '0')}月${takenAt.getDate().toString().padStart(2, '0')}日`;

      case '2001년 01월 01일':
        return `${takenAt.getFullYear()}년 ${(takenAt.getMonth() + 1).toString().padStart(2, '0')}월 ${takenAt.getDate().toString().padStart(2, '0')}일`;

      case 'Jan 1, 2001':
        return `${['Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun', 'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec'][takenAt.getMonth()]} ${takenAt.getDate()}, ${takenAt.getFullYear()}`;

      default:
        return '';
    }
  }
}

export default Photo;

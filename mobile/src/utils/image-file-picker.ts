import { shouldUseNativePicker, pickFromLibraryNative, pickFromFilesNative } from './native-image-picker';

export type FileChangeEventLike = {
  target?: {
    files?: FileList | null;
  } | null;
};

export interface FileInputLike {
  type: string;
  accept: string;
  multiple: boolean;
  hidden?: boolean;
  files?: FileList | null;
  onchange: ((event: FileChangeEventLike) => void) | null;
  oncancel?: (() => void) | null;
  click: () => void;
  remove: () => void;
}

export interface ImageFilePickerDeps {
  createInput: () => FileInputLike;
  appendInput: (input: FileInputLike) => void;
  removeInput: (input: FileInputLike) => void;
  subscribeWindowFocus?: (handler: () => void) => () => void;
}

const FOCUS_FALLBACK_DELAY_MS = 1500;

const createDefaultDeps = (): ImageFilePickerDeps => ({
  createInput: () => document.createElement('input') as unknown as FileInputLike,
  appendInput: (input) => {
    document.body.appendChild(input as unknown as HTMLInputElement);
  },
  removeInput: (input) => {
    input.remove();
  },
  subscribeWindowFocus: (handler) => {
    window.addEventListener('focus', handler, { once: true });
    return () => window.removeEventListener('focus', handler);
  },
});

export interface OpenImageFilePickerOptions {
  multiple?: boolean;
  accept?: string;
}

/**
 * Open an HTML file input picker (used as fallback on non-iOS platforms).
 */
const openHtmlFilePicker = (deps: ImageFilePickerDeps = createDefaultDeps(), options: OpenImageFilePickerOptions = {}): Promise<File[]> => {
  return new Promise((resolve, reject) => {
    const input = deps.createInput();
    input.type = 'file';
    input.hidden = true;
    input.multiple = options.multiple ?? true;
    input.accept = options.accept ?? '.jpg,.jpeg,.png,.gif,.webp,.bmp,.tiff,.heic,.heif';

    let cleaned = false;
    let unsubscribeFocus: (() => void) | undefined;
    let focusTimer: ReturnType<typeof setTimeout> | undefined;

    const cleanup = () => {
      cleaned = true;
      input.onchange = null;
      input.oncancel = null;
      unsubscribeFocus?.();
      if (focusTimer !== undefined) clearTimeout(focusTimer);
      deps.removeInput(input);
    };

    const finish = (files: File[]) => {
      if (cleaned) return;
      cleanup();
      resolve(files);
    };

    input.onchange = (event) => {
      finish(event.target?.files ? Array.from(event.target.files) : []);
    };
    input.oncancel = () => finish([]);

    deps.appendInput(input);

    try {
      input.click();
      if (!cleaned) {
        unsubscribeFocus = deps.subscribeWindowFocus?.(() => {
          focusTimer = setTimeout(() => finish(input.files ? Array.from(input.files) : []), FOCUS_FALLBACK_DELAY_MS);
        });
      }
    } catch (error) {
      if (!cleaned) cleanup();
      reject(error);
    }
  });
};

/**
 * Open the photo library picker.
 * On iOS: Uses native PHPickerViewController (no camera option).
 * On other platforms: Falls back to HTML file input.
 */
export const openPhotoLibrary = async (
  deps: ImageFilePickerDeps = createDefaultDeps(),
  options: OpenImageFilePickerOptions = {}
): Promise<File[]> => {
  if (shouldUseNativePicker()) {
    try {
      return await pickFromLibraryNative();
    } catch (error) {
      console.error('Native photo library picker failed, falling back to file input:', error instanceof Error ? error.message : 'Unknown error');
    }
  }

  return openHtmlFilePicker(deps, options);
};

/**
 * Open the file browser picker.
 * On iOS: Uses native UIDocumentPickerViewController.
 * On other platforms: Falls back to HTML file input.
 */
export const openFileBrowser = async (
  deps: ImageFilePickerDeps = createDefaultDeps(),
  options: OpenImageFilePickerOptions = {}
): Promise<File[]> => {
  if (shouldUseNativePicker()) {
    try {
      return await pickFromFilesNative();
    } catch (error) {
      console.error('Native file browser failed, falling back to file input:', error instanceof Error ? error.message : 'Unknown error');
    }
  }

  return openHtmlFilePicker(deps, options);
};

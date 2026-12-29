import Photo from '../photo';
import free from './free';
import resize from './resize';
import { Store } from '../../store';
import { ThemeFunc } from './theme';
import { ThemeOptionInput } from '../../pages/theme/types/theme-option';
import { ensureFontsLoaded } from '../../fonts';
import { ensureMakerLogoLoaded, resolveStrapMakerAndModel } from '../../themes/07_STRAP/maker-logo';

const THEME_DARK_MODE_SUPPORTED_THEMES = new Set<string>([
  'Just frame',
  'Simple',
  'Strap',
  'One line',
  'Two line',
  'Shot on one line',
  'Shot on two line',
  'Monitor',
]);

const normalizeHex = (value: unknown): string => (typeof value === 'string' ? value.trim().toLowerCase() : '');

const applyThemeDarkMode = (option: ThemeOptionInput, store: Store): ThemeOptionInput => {
  const themeName = store.selectedThemeName;
  if (!themeName || !THEME_DARK_MODE_SUPPORTED_THEMES.has(themeName)) return option;

  const isDark = Boolean(store.themeDarkMode);
  const next = new Map(option) as ThemeOptionInput;

  if (themeName === 'Strap') {
    next.set('DARK_MODE', isDark);
    return next;
  }

  if (themeName === 'Monitor') {
    if (!isDark) {
      if (normalizeHex(next.get('BACKGROUND_COLOR')) === '#000000') {
        next.set('BACKGROUND_COLOR', '#ffffff');
      }
      if (normalizeHex(next.get('TEXT_COLOR')) === '#ffffff') {
        next.set('TEXT_COLOR', '#000000');
      }
    }
    return next;
  }

  if (isDark) {
    if (normalizeHex(next.get('BACKGROUND_COLOR')) === '#ffffff') {
      next.set('BACKGROUND_COLOR', '#000000');
    }
    if (normalizeHex(next.get('TEXT_COLOR')) === '#000000') {
      next.set('TEXT_COLOR', '#ffffff');
    }
  }

  return next;
};

const collectRequiredFonts = (option: ThemeOptionInput): string[] => {
  const fonts = ['Barlow'];
  const fontFamily = option.get('FONT_FAMILY');
  if (typeof fontFamily === 'string' && fontFamily.trim().length > 0) {
    fonts.push(fontFamily);
  }
  return fonts;
};

type RenderSource = CanvasImageSource & { width: number; height: number };

const loadImageElement = async (file: File): Promise<{ source: RenderSource; dispose: () => void }> => {
  const image = new Image();
  const objectUrl = URL.createObjectURL(file);
  const loadPromise = new Promise<void>((resolve, reject) => {
    image.onload = () => resolve();
    image.onerror = () => {
      URL.revokeObjectURL(objectUrl);
      reject(new Error(`Failed to decode image: ${file.name}`));
    };
  });

  image.src = objectUrl;

  try {
    await loadPromise;
    if (typeof image.decode === 'function') {
      await image.decode();
    }
    return { source: image as RenderSource, dispose: () => URL.revokeObjectURL(objectUrl) };
  } catch (error) {
    URL.revokeObjectURL(objectUrl);
    throw error;
  }
};

const render = async (func: ThemeFunc, photo: Photo, option: ThemeOptionInput, store: Store): Promise<HTMLCanvasElement> => {
  const optionWithThemeDarkMode = applyThemeDarkMode(option, store);
  const assetTasks: Promise<unknown>[] = [ensureFontsLoaded(collectRequiredFonts(optionWithThemeDarkMode))];

  if (store.selectedThemeName === 'Strap') {
    const { maker, model } = resolveStrapMakerAndModel(photo, store);
    assetTasks.push(ensureMakerLogoLoaded(maker, model, Boolean(optionWithThemeDarkMode.get('DARK_MODE'))));
  }

  const [, { source, dispose }] = await Promise.all([Promise.all(assetTasks), loadImageElement(photo.file)]);
  const renderPhoto = Object.create(photo, { image: { value: source as unknown as HTMLImageElement, enumerable: true } }) as Photo;

  try {
    let canvas = func(renderPhoto, optionWithThemeDarkMode, store);

    if (store.fixWatermark && store.watermark) {
      const context = canvas.getContext('2d')!;
      const fontSize = 100;
      context.fillStyle = '#ffffff';
      context.shadowColor = '#000000';
      context.shadowBlur = 10;
      context.font = `normal 500 ${fontSize}px Barlow`;
      context.textAlign = 'right';
      context.textBaseline = 'bottom';
      context.fillText(store.watermark, canvas.width - fontSize / 2, canvas.height - fontSize / 2);
      context.shadowBlur = 0;
    }

    if (store.enableFixImageWidth && store.fixImageWidth) {
      if (canvas.width > canvas.height) {
        const targetWidth = store.fixImageWidth > 4096 ? 4096 : store.fixImageWidth;
        const targetHeight = Math.max(1, Math.round((targetWidth * canvas.height) / canvas.width));
        const resized = resize(canvas, targetWidth, targetHeight);
        free(canvas);
        canvas = resized;
      } else {
        const targetHeight = store.fixImageWidth > 4096 ? 4096 : store.fixImageWidth;
        const targetWidth = Math.max(1, Math.round((targetHeight * canvas.width) / canvas.height));
        const resized = resize(canvas, targetWidth, targetHeight);
        free(canvas);
        canvas = resized;
      }
    }

    return canvas;
  } finally {
    dispose();
  }
};

export default render;

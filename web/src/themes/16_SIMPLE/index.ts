import Photo from '../../core/photo';
import { Store } from '../../store';
import sandbox from '../../core/drawing/sandbox';
import { ThemeFunc } from '../../core/drawing/theme';
import { ThemeOption, ThemeOptionInput } from '../../pages/theme/types/theme-option';
import Font from '../../fonts';
import { getShortMakerName } from '../../utils/short-maker-name';
import shrinkToFit from '../shrink-to-fit';

const SIMPLE_OPTIONS: ThemeOption[] = [
  { id: 'LABEL', type: 'string', default: '@username', description: 'ex. @username' },
  { id: 'FONT_FAMILY', type: 'select', options: ['Barlow', ...Object.values(Font)], default: 'Barlow', description: 'ex. din-alternate-bold, digital-7, Barlow, Arial, sans-serif' },
  { id: 'PADDING_INSIDE', type: 'boolean', default: false, description: 'enable to use inside padding' },
  { id: 'PADDING_TOP', type: 'number', default: 100, description: 'px' },
  { id: 'PADDING_BOTTOM', type: 'number', default: 400, description: 'px' },
  { id: 'PADDING_LEFT', type: 'number', default: 100, description: 'px' },
  { id: 'PADDING_RIGHT', type: 'number', default: 100, description: 'px' },
];

const SIMPLE_FUNC: ThemeFunc = (photo: Photo, input: ThemeOptionInput, store: Store) => {
  const LABEL = (input.get('LABEL') as string).trim();
  const FONT_FAMILY = (input.get('FONT_FAMILY') as string).trim();
  const PADDING_INSIDE = input.get('PADDING_INSIDE') as boolean;
  const PADDING_TOP = input.get('PADDING_TOP') as number;
  const PADDING_BOTTOM = input.get('PADDING_BOTTOM') as number;
  const PADDING_LEFT = input.get('PADDING_LEFT') as number;
  const PADDING_RIGHT = input.get('PADDING_RIGHT') as number;

  const THEME_DARK_MODE = Boolean(store.themeDarkMode);
  const BACKGROUND_COLOR = THEME_DARK_MODE ? '#000000' : '#ffffff';
  const PRIMARY_TEXT_COLOR = THEME_DARK_MODE ? '#ffffff' : '#000000';
  const SECONDARY_TEXT_COLOR = THEME_DARK_MODE ? '#888888' : '#a0a0a0';

  const canvas = sandbox(photo, {
    targetRatio: store.ratio,
    notCroppedMode: store.notCroppedMode,
    backgroundColor: BACKGROUND_COLOR,
    padding: PADDING_INSIDE ? { top: 0, right: 0, bottom: 0, left: 0 } : { top: PADDING_TOP, right: PADDING_RIGHT, bottom: PADDING_BOTTOM, left: PADDING_LEFT },
  });

  const context = canvas.getContext('2d')!;
  const maxTextWidth = Math.max(1, canvas.width - PADDING_LEFT - PADDING_RIGHT);
  context.textBaseline = 'middle';

  const fillCentered = (text: string, weight: number, startSize: number, y: number, color: string) => {
    if (!text) return;
    const fontOf = (size: number) => `${weight} ${size}px ${FONT_FAMILY}`;
    const size = shrinkToFit(startSize, (candidate) => {
      context.font = fontOf(candidate);
      return context.measureText(text).width > maxTextWidth;
    });
    context.fillStyle = color;
    context.textAlign = 'center';
    context.font = fontOf(size);
    context.fillText(text, canvas.width / 2, y);
  };

  fillCentered(LABEL, 300, 40, canvas.height - 60, SECONDARY_TEXT_COLOR);

  const isPortrait = photo.image.height > photo.image.width;
  const makerText = (isPortrait ? getShortMakerName(photo.make) : photo.make).trim();
  const modelText = (photo.model || '').trim();
  const titleY = canvas.height - PADDING_BOTTOM / 2 - 100;

  if (makerText && modelText) {
    const titleSize = shrinkToFit(100, (candidate) => {
      context.font = `700 ${candidate}px ${FONT_FAMILY}`;
      const makerW = context.measureText(`${makerText} `).width;
      context.font = `300 ${candidate}px ${FONT_FAMILY}`;
      const modelW = context.measureText(modelText).width;
      return makerW + modelW > maxTextWidth;
    });
    context.textAlign = 'left';
    context.fillStyle = PRIMARY_TEXT_COLOR;
    context.font = `700 ${titleSize}px ${FONT_FAMILY}`;
    const makerWidth = context.measureText(`${makerText} `).width;
    context.font = `300 ${titleSize}px ${FONT_FAMILY}`;
    const modelWidth = context.measureText(modelText).width;
    const startX = canvas.width / 2 - (makerWidth + modelWidth) / 2;
    context.font = `700 ${titleSize}px ${FONT_FAMILY}`;
    context.fillText(makerText, startX, titleY);
    context.font = `300 ${titleSize}px ${FONT_FAMILY}`;
    context.fillText(modelText, startX + makerWidth, titleY);
  } else if (makerText) {
    fillCentered(makerText, 700, 100, titleY, PRIMARY_TEXT_COLOR);
  } else if (modelText) {
    fillCentered(modelText, 300, 100, titleY, PRIMARY_TEXT_COLOR);
  }

  fillCentered(photo.takenAt, 300, 30, canvas.height - PADDING_BOTTOM / 2 + 80, SECONDARY_TEXT_COLOR);

  if (!store.disableExposureMeter) {
    const exposureText = [`${photo.iso}`, `${photo.focalLength}`, `${photo.fNumber}`, `${photo.exposureTime}`].filter(Boolean).join(' ∙ ');
    fillCentered(exposureText, 300, 50, canvas.height - PADDING_BOTTOM / 2, SECONDARY_TEXT_COLOR);
  }

  return canvas;
};

export { SIMPLE_FUNC, SIMPLE_OPTIONS };

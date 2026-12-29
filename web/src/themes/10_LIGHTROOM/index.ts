import Photo from '../../core/photo';
import { Store } from '../../store';
import sandbox from '../../core/drawing/sandbox';
import { ThemeFunc } from '../../core/drawing/theme';
import { ThemeOption, ThemeOptionInput } from '../../pages/theme/types/theme-option';
import Font from '../../fonts';
import { getShortMakerName } from '../../utils/short-maker-name';
import shrinkToFit from '../shrink-to-fit';

const LIGHTROOM_OPTIONS: ThemeOption[] = [
  { id: 'BACKGROUND_COLOR', type: 'color', default: '#1f1f1f', description: '#ffffff is white, #000000 is black' },
  { id: 'PADDING_TOP', type: 'number', default: 50, description: 'px' },
  { id: 'PADDING_BOTTOM', type: 'number', default: 150, description: 'px' },
  { id: 'PADDING_LEFT', type: 'number', default: 50, description: 'px' },
  { id: 'PADDING_RIGHT', type: 'number', default: 50, description: 'px' },
  { id: 'TEXT_COLOR', type: 'color', default: '#ffffff', description: '#ffffff is white, #000000 is black' },
  { id: 'FONT_STYLE', type: 'select', options: ['normal', 'italic'], default: 'normal', description: 'normal or italic' },
  { id: 'FONT_WEIGHT', type: 'range-slider', min: 100, max: 900, step: 100, default: 300, description: '100 - 900' },
  { id: 'FONT_SIZE', type: 'number', default: 50, description: 'px' },
  { id: 'FONT_FAMILY', type: 'select', options: ['Barlow', ...Object.values(Font)], default: 'Barlow', description: 'ex. din-alternate-bold, digital-7, Barlow, Arial, sans-serif' },
];

const LIGHTROOM_FUNC: ThemeFunc = (photo: Photo, input: ThemeOptionInput, store: Store) => {
  const BACKGROUND_COLOR = (input.get('BACKGROUND_COLOR') as string).trim();
  const PADDING_TOP = input.get('PADDING_TOP') as number;
  const PADDING_BOTTOM = input.get('PADDING_BOTTOM') as number;
  const PADDING_LEFT = input.get('PADDING_LEFT') as number;
  const PADDING_RIGHT = input.get('PADDING_RIGHT') as number;
  const TEXT_COLOR = input.get('TEXT_COLOR') as string;
  const FONT_STYLE = (input.get('FONT_STYLE') as string).trim();
  const FONT_WEIGHT = input.get('FONT_WEIGHT') as number;
  const FONT_SIZE = input.get('FONT_SIZE') as number;
  const FONT_FAMILY = (input.get('FONT_FAMILY') as string).trim();

  const canvas = sandbox(photo, {
    targetRatio: store.ratio,
    notCroppedMode: store.notCroppedMode,
    backgroundColor: BACKGROUND_COLOR,
    padding: { top: PADDING_TOP, right: PADDING_RIGHT, bottom: PADDING_BOTTOM, left: PADDING_LEFT },
  });

  const context = canvas.getContext('2d')!;
  context.fillStyle = TEXT_COLOR;
  context.textBaseline = 'middle';
  context.font = `${FONT_STYLE} ${FONT_WEIGHT} ${FONT_SIZE}px ${FONT_FAMILY}`;
  context.textAlign = 'left';

  // Check if portrait image
  const isPortrait = photo.image.height > photo.image.width;

  // For portrait: use shorter text and smaller spacing
  const textSpacing = isPortrait ? '  ' : '    ';

  // Use short maker name for portrait images
  const makerName = isPortrait ? getShortMakerName(photo.make) : photo.make;

  const exposureText = store.disableExposureMeter ? '' : [`${photo.iso}`, `${photo.exposureTime}`, photo.fNumber, `${photo.focalLength}`].filter(Boolean).join(textSpacing);
  const centerText = [makerName, photo.model, photo.lensModel]
    .filter(Boolean)
    .map((value) => value!.trim())
    .join(textSpacing);
  const takenAtText = photo.takenAt;

  const fontOf = (size: number) => `${FONT_STYLE} ${FONT_WEIGHT} ${size}px ${FONT_FAMILY}`;
  const widthOf = (size: number, text: string) => {
    context.font = fontOf(size);
    return text ? context.measureText(text).width : 0;
  };
  const gap = FONT_SIZE;
  const fontSize = shrinkToFit(FONT_SIZE, (size) => {
    const leftWidth = widthOf(size, exposureText);
    const rightWidth = widthOf(size, takenAtText);
    const leftEdge = PADDING_LEFT + (leftWidth ? leftWidth + gap : 0);
    const rightEdge = canvas.width - PADDING_RIGHT - (rightWidth ? rightWidth + gap : 0);
    return widthOf(size, centerText) > 2 * Math.min(canvas.width / 2 - leftEdge, rightEdge - canvas.width / 2);
  });
  context.font = fontOf(fontSize);

  if (!store.disableExposureMeter) {
    context.fillText(exposureText, PADDING_LEFT, canvas.height - PADDING_BOTTOM / 2);
  }

  context.textAlign = 'center';
  context.fillText(centerText, canvas.width / 2, canvas.height - PADDING_BOTTOM / 2);

  context.textAlign = 'right';
  context.fillText(takenAtText, canvas.width - PADDING_RIGHT, canvas.height - PADDING_BOTTOM / 2);

  return canvas;
};

export { LIGHTROOM_FUNC, LIGHTROOM_OPTIONS };

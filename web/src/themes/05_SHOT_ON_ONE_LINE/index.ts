import Photo from '../../core/photo';
import { Store } from '../../store';
import sandbox from '../../core/drawing/sandbox';
import { ThemeFunc } from '../../core/drawing/theme';
import { ThemeOption, ThemeOptionInput } from '../../pages/theme/types/theme-option';
import shrinkToFit from '../shrink-to-fit';

const SHOT_ON_ONE_LINE_OPTIONS: ThemeOption[] = [
  { id: 'BACKGROUND_COLOR', type: 'color', default: '#ffffff', description: '#ffffff is white, #000000 is black' },
  { id: 'TEXT_COLOR', type: 'color', default: '#000000', description: '#ffffff is white, #000000 is black' },
  { id: 'PADDING_TOP', type: 'number', default: 0, description: 'px' },
  { id: 'PADDING_BOTTOM', type: 'number', default: 0, description: 'px' },
  { id: 'PADDING_LEFT', type: 'number', default: 0, description: 'px' },
  { id: 'PADDING_RIGHT', type: 'number', default: 0, description: 'px' },
];

const SHOT_ON_ONE_LINE_FUNC: ThemeFunc = (photo: Photo, input: ThemeOptionInput, store: Store) => {
  const BACKGROUND_COLOR = (input.get('BACKGROUND_COLOR') as string).trim();
  const TEXT_COLOR = input.get('TEXT_COLOR') as string;
  const PADDING_TOP = input.get('PADDING_TOP') as number;
  const PADDING_BOTTOM = (input.get('PADDING_BOTTOM') as number) + 200;
  const PADDING_LEFT = input.get('PADDING_LEFT') as number;
  const PADDING_RIGHT = input.get('PADDING_RIGHT') as number;
  const FONT_SIZE = 70;

  const canvas = sandbox(photo, {
    targetRatio: store.ratio,
    notCroppedMode: store.notCroppedMode,
    backgroundColor: BACKGROUND_COLOR,
    padding: { top: PADDING_TOP, right: PADDING_RIGHT, bottom: PADDING_BOTTOM, left: PADDING_LEFT },
  });

  const context = canvas.getContext('2d')!;
  context.fillStyle = TEXT_COLOR;
  context.textBaseline = 'middle';

  // For portrait images, hide maker name to avoid duplication (e.g., "RICOH RICOH GR III")
  const isPortrait = photo.image.height > photo.image.width;

  const exposureText = store.disableExposureMeter
    ? ''
    : [`${photo.iso}`, `${photo.focalLength}`, `${photo.fNumber}`, `${photo.exposureTime}`]
        .filter(Boolean)
        .map((value) => value.trim())
        .join('  ');
  const modelText = [isPortrait ? '' : photo.make, photo.model, photo.lensModel]
    .filter(Boolean)
    .map((value) => value!.trim())
    .join(' ');

  const widthOf = (weight: number, size: number, text: string) => {
    context.font = `normal ${weight} ${size}px Barlow`;
    return context.measureText(text).width;
  };
  const maxLineWidth = canvas.width - FONT_SIZE * 2 - (exposureText ? FONT_SIZE : 0);
  const fontSize = shrinkToFit(FONT_SIZE, (size) => widthOf(100, size, 'Shot on  ') + widthOf(500, size, modelText) + widthOf(100, size, exposureText) > maxLineWidth);

  context.font = `normal 100 ${fontSize}px Barlow`;
  context.textAlign = 'right';

  if (!store.disableExposureMeter) {
    context.fillText(exposureText, canvas.width - FONT_SIZE, canvas.height - PADDING_BOTTOM / 2);
  }

  context.textAlign = 'left';
  context.font = `normal 100 ${fontSize}px Barlow`;
  context.fillText(`Shot on  `, FONT_SIZE, canvas.height - PADDING_BOTTOM / 2);
  const shotOnWidth = context.measureText('Shot on  ').width;

  context.font = `normal 500 ${fontSize}px Barlow`;
  context.fillText(modelText, shotOnWidth + FONT_SIZE, canvas.height - PADDING_BOTTOM / 2);

  return canvas;
};

export { SHOT_ON_ONE_LINE_FUNC, SHOT_ON_ONE_LINE_OPTIONS };

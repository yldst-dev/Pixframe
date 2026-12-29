import Photo from '../../core/photo';
import { Store } from '../../store';
import sandbox from '../../core/drawing/sandbox';
import { ThemeFunc } from '../../core/drawing/theme';
import { ThemeOption, ThemeOptionInput } from '../../pages/theme/types/theme-option';
import { getShortMakerName } from '../../utils/short-maker-name';
import { getLoadedMakerLogo, resolveStrapMakerAndModel } from './maker-logo';

const DEFAULT_TEMPLATE2 = '{MAKER}{BODY}';

const STRAP_OPTIONS: ThemeOption[] = [
  { id: 'ARTIST', type: 'string', default: '', description: 'your name' },
  { id: 'DARK_MODE', type: 'boolean', default: false, description: 'enable to use dark mode' },
  { id: 'SECONDARY_TEXT_FONT_WEIGHT', type: 'range-slider', min: 100, max: 900, step: 100, default: 300, description: '100 - 900' },
  { id: 'PADDING_TOP', type: 'number', default: 0, description: 'px' },
  { id: 'PADDING_BOTTOM', type: 'number', default: 0, description: 'px' },
  { id: 'PADDING_LEFT', type: 'number', default: 0, description: 'px' },
  { id: 'PADDING_RIGHT', type: 'number', default: 0, description: 'px' },
  { id: 'TEMPLATE1', type: 'string', default: '{ISO}{MM}{F}{SEC}' },
  { id: 'TEMPLATE2', type: 'string', default: DEFAULT_TEMPLATE2 },
  { id: 'TEMPLATE3', type: 'string', default: '{TAKEN_AT}' },
  { id: 'TEMPLATE4', type: 'string', default: '{LENS}' },
];

const renderTemplate = (template: string, makerName: string, photo: Photo, store: Store): string =>
  template
    .split('}')
    .map((part) => `${part}}`)
    .map((part) =>
      part
        .replace(/{MAKER}/g, makerName)
        .replace(/{BODY}/g, photo.model || '')
        .replace(/{LENS}/g, photo.lensModel || '')
        .replace(/{ISO}/g, store.disableExposureMeter ? '' : photo.iso || '')
        .replace(/{MM}/g, store.disableExposureMeter ? '' : photo.focalLength || '')
        .replace(/{F}/g, store.disableExposureMeter ? '' : photo.fNumber || '')
        .replace(/{SEC}/g, store.disableExposureMeter ? '' : photo.exposureTime || '')
        .replace(/{TAKEN_AT}/g, photo.takenAt || '')
        .replace(/}/g, '')
        .trim()
    )
    .filter(Boolean)
    .join(' ');

const STRAP_FUNC: ThemeFunc = (photo: Photo, input: ThemeOptionInput, store: Store) => {
  const ARTIST = (input.get('ARTIST') as string).trim();
  const DARK_MODE = input.get('DARK_MODE') as boolean;
  const SECONDARY_TEXT_FONT_WEIGHT = input.get('SECONDARY_TEXT_FONT_WEIGHT') as number;
  const PADDING_TOP = input.get('PADDING_TOP') as number;
  const PADDING_BOTTOM = (input.get('PADDING_BOTTOM') as number) + 300;
  const PADDING_LEFT = input.get('PADDING_LEFT') as number;
  const PADDING_RIGHT = input.get('PADDING_RIGHT') as number;
  const TEMPLATE1 = (input.get('TEMPLATE1') as string).trim();
  const TEMPLATE2 = (input.get('TEMPLATE2') as string).trim();
  const TEMPLATE3 = (input.get('TEMPLATE3') as string).trim();
  const TEMPLATE4 = (input.get('TEMPLATE4') as string).trim();
  const FONT_SIZE = 70;
  const BACKGROUND_COLOR = DARK_MODE ? '#000000' : '#ffffff';
  const PRIMARY_TEXT_COLOR = DARK_MODE ? '#ffffff' : '#000000';
  const SECONDARY_TEXT_COLOR = DARK_MODE ? '#888888' : '#333333';

  const isPortrait = photo.image.height > photo.image.width;
  const makerName = isPortrait ? getShortMakerName(photo.make) : photo.make;

  const text1 = renderTemplate(TEMPLATE1, makerName, photo, store);
  const text2 = renderTemplate(TEMPLATE2, makerName, photo, store);
  const text3 = renderTemplate(TEMPLATE3, makerName, photo, store);
  const text4 = renderTemplate(TEMPLATE4, makerName, photo, store);

  const canvas = sandbox(photo, {
    targetRatio: store.ratio,
    notCroppedMode: store.notCroppedMode,
    backgroundColor: BACKGROUND_COLOR,
    padding: { top: PADDING_TOP, right: PADDING_RIGHT, bottom: PADDING_BOTTOM, left: PADDING_LEFT },
  });
  const context = canvas.getContext('2d')!;
  context.textBaseline = 'middle';
  const strapCenterY = canvas.height - PADDING_BOTTOM / 2;
  const topLineY = strapCenterY - FONT_SIZE / 2;
  const bottomLineY = strapCenterY + FONT_SIZE / 2;

  context.textAlign = 'left';
  context.font = `normal 500 ${FONT_SIZE}px Barlow`;
  context.fillStyle = PRIMARY_TEXT_COLOR;
  const leftPrimaryText = text1;
  if (leftPrimaryText) {
    context.fillText(leftPrimaryText, FONT_SIZE, topLineY);
  }
  const leftPrimaryWidth = leftPrimaryText ? context.measureText(leftPrimaryText).width : 0;

  const leftSecondaryText = ARTIST ? `Shot by © ${ARTIST}` : text3;
  context.font = `normal ${SECONDARY_TEXT_FONT_WEIGHT} ${FONT_SIZE}px Barlow`;
  context.fillStyle = SECONDARY_TEXT_COLOR;
  if (leftSecondaryText) {
    context.fillText(leftSecondaryText, FONT_SIZE, bottomLineY);
  }
  const leftSecondaryWidth = leftSecondaryText ? context.measureText(leftSecondaryText).width : 0;
  const leftWidth = Math.max(leftPrimaryWidth, leftSecondaryWidth);

  let targetLogoHeight = FONT_SIZE * 2.5;
  const TARGET_LOGO_WIDTH = 500;
  const MIN_INLINE_LOGO_WIDTH = FONT_SIZE * 2;
  const { maker, model } = resolveStrapMakerAndModel(photo, store);
  const logo = getLoadedMakerLogo(maker, model, DARK_MODE);

  context.textAlign = 'right';
  const usesDefaultModelTemplate = TEMPLATE2 === DEFAULT_TEMPLATE2;
  let makerModelText = logo && isPortrait && usesDefaultModelTemplate ? (photo.model || '').trim() : text2;
  context.font = `normal 500 ${FONT_SIZE}px Barlow`;
  let topWidth = makerModelText ? context.measureText(makerModelText).width : 0;

  context.font = `normal ${SECONDARY_TEXT_FONT_WEIGHT} ${FONT_SIZE}px Barlow`;
  const lensModelText = text4;
  const bottomWidth = lensModelText ? context.measureText(lensModelText).width : 0;

  const measureLogoRoom = (currentTopWidth: number) => {
    const rightWidth = Math.max(currentTopWidth, bottomWidth);
    const rightBlockLeft = canvas.width - FONT_SIZE - rightWidth;
    const maxLogoRight = rightBlockLeft - FONT_SIZE * 2;
    const minLogoLeft = FONT_SIZE + leftWidth + FONT_SIZE;
    return { rightBlockLeft, maxLogoRight, availableLogoWidth: maxLogoRight - minLogoLeft };
  };

  let layout = measureLogoRoom(topWidth);

  if (logo && layout.availableLogoWidth < MIN_INLINE_LOGO_WIDTH && usesDefaultModelTemplate) {
    const compactModelText = (photo.model || '').trim();
    if (compactModelText && compactModelText !== makerModelText) {
      makerModelText = compactModelText;
      context.font = `normal 500 ${FONT_SIZE}px Barlow`;
      topWidth = context.measureText(makerModelText).width;
      layout = measureLogoRoom(topWidth);
    }
  }

  const useFallbackLogoPlacement = Boolean(logo) && layout.availableLogoWidth < MIN_INLINE_LOGO_WIDTH;
  if (useFallbackLogoPlacement && makerModelText) {
    makerModelText = '';
    topWidth = 0;
    layout = measureLogoRoom(topWidth);
  }

  context.fillStyle = PRIMARY_TEXT_COLOR;
  context.font = `normal 500 ${FONT_SIZE}px Barlow`;
  if (makerModelText) {
    context.fillText(makerModelText, canvas.width - FONT_SIZE, topLineY);
  }

  context.fillStyle = SECONDARY_TEXT_COLOR;
  context.font = `normal ${SECONDARY_TEXT_FONT_WEIGHT} ${FONT_SIZE}px Barlow`;
  if (lensModelText) {
    context.fillText(lensModelText, canvas.width - FONT_SIZE, bottomLineY);
  }

  const hasRightText = Boolean(makerModelText || lensModelText);
  if (hasRightText && !useFallbackLogoPlacement) {
    const dividerX = layout.rightBlockLeft - FONT_SIZE;
    context.beginPath();
    context.moveTo(dividerX, topLineY - FONT_SIZE / 2);
    context.lineTo(dividerX, bottomLineY + FONT_SIZE / 2);
    context.strokeStyle = SECONDARY_TEXT_COLOR;
    context.lineWidth = 2;
    context.stroke();
  }

  if (logo) {
    if (!useFallbackLogoPlacement) {
      let logoWidth = (logo.naturalWidth / logo.naturalHeight) * targetLogoHeight;
      const maxLogoWidth = Math.min(TARGET_LOGO_WIDTH, layout.availableLogoWidth);
      if (logoWidth > maxLogoWidth) {
        logoWidth = maxLogoWidth;
        targetLogoHeight = (logo.naturalHeight / logo.naturalWidth) * logoWidth;
      }
      context.drawImage(logo, layout.maxLogoRight - logoWidth, strapCenterY - targetLogoHeight / 2, logoWidth, targetLogoHeight);
    } else {
      let fallbackHeight = lensModelText ? FONT_SIZE * 1.15 : FONT_SIZE * 2;
      let logoWidth = (logo.naturalWidth / logo.naturalHeight) * fallbackHeight;
      const rightEdgeLimit = Math.max(FONT_SIZE * 3, canvas.width - FONT_SIZE * 2 - leftPrimaryWidth - FONT_SIZE);
      const fallbackMaxWidth = Math.min(TARGET_LOGO_WIDTH, rightEdgeLimit);
      if (logoWidth > fallbackMaxWidth) {
        logoWidth = fallbackMaxWidth;
        fallbackHeight = (logo.naturalHeight / logo.naturalWidth) * logoWidth;
      }
      const fallbackY = lensModelText ? topLineY - fallbackHeight / 2 : strapCenterY - fallbackHeight / 2;
      context.drawImage(logo, canvas.width - FONT_SIZE - logoWidth, fallbackY, logoWidth, fallbackHeight);
    }
  }

  return canvas;
};

export { STRAP_FUNC, STRAP_OPTIONS };

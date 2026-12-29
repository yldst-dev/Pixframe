import Photo from '../../core/photo';
import { ThemeFunc } from '../../core/drawing/theme';
import { ThemeOption } from '../../pages/theme/types/theme-option';
import { MAX_SIZE } from '../../core/drawing/sandbox';

const CINEMASCOPE_OPTIONS: ThemeOption[] = [];

const CINEMASCOPE_FUNC: ThemeFunc = (photo: Photo) => {
  const canvas = document.createElement('canvas');

  canvas.width = MAX_SIZE;
  canvas.height = Math.round(MAX_SIZE * (1 / 2.35) * 1.311875);

  const visibleHeight = MAX_SIZE * (1 / 2.35);
  const letterbox = (canvas.height - visibleHeight) / 2;
  const ctx = canvas.getContext('2d')!;

  ctx.fillStyle = '#000000';
  ctx.fillRect(0, 0, canvas.width, canvas.height);

  const scale = Math.max(canvas.width / photo.image.width, visibleHeight / photo.image.height);
  const drawWidth = photo.image.width * scale;
  const drawHeight = photo.image.height * scale;
  ctx.drawImage(photo.image, 0, 0, photo.image.width, photo.image.height, (canvas.width - drawWidth) / 2, (canvas.height - drawHeight) / 2, drawWidth, drawHeight);
  ctx.fillRect(0, 0, canvas.width, letterbox);
  ctx.fillRect(0, canvas.height - letterbox, canvas.width, letterbox);

  return canvas;
};

export { CINEMASCOPE_FUNC, CINEMASCOPE_OPTIONS };

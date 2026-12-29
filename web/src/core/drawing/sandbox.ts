import Photo from '../photo';

export const MAX_SIZE = 4096;

interface SandboxOptions {
  backgroundColor: string;
  padding: { top: number; bottom: number; left: number; right: number };
  targetRatio: string;
  notCroppedMode: boolean;
}

const sanitizePadding = (value: number): number => (Number.isFinite(value) && value > 0 ? value : 0);

const clampPaddingPair = (first: number, second: number, limit: number): [number, number] => {
  const maxTotal = Math.max(0, limit - 1);
  const total = first + second;
  if (total <= maxTotal || total <= 0) return [first, second];
  const scale = maxTotal / total;
  return [Math.floor(first * scale), Math.floor(second * scale)];
};

const sandbox = (photo: Photo, options: SandboxOptions): HTMLCanvasElement => {
  const { image } = photo;
  const { backgroundColor, padding, targetRatio, notCroppedMode } = options;
  const rawTop = sanitizePadding(padding.top);
  const rawBottom = sanitizePadding(padding.bottom);
  const rawLeft = sanitizePadding(padding.left);
  const rawRight = sanitizePadding(padding.right);

  const canvas = document.createElement('canvas');

  if (targetRatio === 'free') {
    const [left, right] = clampPaddingPair(rawLeft, rawRight, MAX_SIZE);
    const [top, bottom] = clampPaddingPair(rawTop, rawBottom, MAX_SIZE);
    const scale = Math.min((MAX_SIZE - left - right) / image.width, (MAX_SIZE - top - bottom) / image.height);
    const imageWidth = Math.max(1, image.width * scale);
    const imageHeight = Math.max(1, image.height * scale);

    canvas.width = Math.max(1, Math.round(imageWidth + left + right));
    canvas.height = Math.max(1, Math.round(imageHeight + top + bottom));

    const context = canvas.getContext('2d')!;
    context.fillStyle = backgroundColor;
    context.fillRect(0, 0, canvas.width, canvas.height);
    context.drawImage(image, left, top, imageWidth, imageHeight);
  } else {
    const ratio = targetRatio.split(':').map((value) => Number(value));

    if (ratio.length !== 2 || !Number.isFinite(ratio[0]) || !Number.isFinite(ratio[1]) || ratio[0] <= 0 || ratio[1] <= 0) {
      throw new Error('Invalid target ratio');
    }

    if (ratio[0] > ratio[1]) {
      canvas.width = MAX_SIZE;
      canvas.height = Math.max(1, Math.round((ratio[1] / ratio[0]) * MAX_SIZE));
    } else {
      canvas.width = Math.max(1, Math.round((ratio[0] / ratio[1]) * MAX_SIZE));
      canvas.height = MAX_SIZE;
    }

    const [left, right] = clampPaddingPair(rawLeft, rawRight, canvas.width);
    const [top, bottom] = clampPaddingPair(rawTop, rawBottom, canvas.height);

    const context = canvas.getContext('2d')!;
    context.fillStyle = backgroundColor;
    context.fillRect(0, 0, canvas.width, canvas.height);

    const areaWidth = Math.max(1, canvas.width - left - right);
    const areaHeight = Math.max(1, canvas.height - top - bottom);

    if (!notCroppedMode) {
      const scale = Math.max(areaWidth / image.width, areaHeight / image.height);
      const imageWidth = image.width * scale;
      const imageHeight = image.height * scale;
      context.drawImage(image, 0, 0, image.width, image.height, left + (areaWidth - imageWidth) / 2, top + (areaHeight - imageHeight) / 2, imageWidth, imageHeight);
      context.fillRect(0, 0, canvas.width, top);
      context.fillRect(0, canvas.height - bottom, canvas.width, bottom);
      context.fillRect(0, 0, left, canvas.height);
      context.fillRect(canvas.width - right, 0, right, canvas.height);
    } else {
      let imageWidth = areaWidth;
      let imageHeight = areaHeight;
      if (image.width / image.height > areaWidth / areaHeight) {
        imageHeight = (image.height / image.width) * imageWidth;
      } else {
        imageWidth = (image.width / image.height) * imageHeight;
      }
      context.drawImage(
        image,
        0,
        0,
        image.width,
        image.height,
        left + (areaWidth - imageWidth) / 2,
        top + (areaHeight - imageHeight) / 2,
        imageWidth,
        imageHeight
      );
    }
  }

  return canvas;
};

export default sandbox;

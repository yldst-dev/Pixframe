import Photo from '../../../../core/photo';

const SIMPLE_FUNC = (
  photos: Photo[],
  options: {
    backgroundColor: string;
    ratio: string;
    numberOfRow: number;
    numberOfColumn: number;
    paddingTop: number;
    paddingBottom: number;
    paddingLeft: number;
    paddingRight: number;
    marginEach: number;
  },
): HTMLCanvasElement => {
  const { backgroundColor, ratio, numberOfRow, numberOfColumn, paddingTop, paddingBottom, paddingLeft, paddingRight, marginEach } = options;

  const ratioArray = ratio.split(':').map((value) => Number(value));
  if (ratioArray.length !== 2 || !Number.isFinite(ratioArray[0]) || !Number.isFinite(ratioArray[1]) || ratioArray[0] <= 0 || ratioArray[1] <= 0) {
    throw new Error('Invalid collage aspect ratio');
  }

  const rows = Math.max(1, Math.floor(numberOfRow));
  const cols = Math.max(1, Math.floor(numberOfColumn));
  const canvas = document.createElement('canvas');
  const MAX_SIZE = 4096;

  if (ratioArray[0] > ratioArray[1]) {
    canvas.width = MAX_SIZE;
    canvas.height = Math.max(1, Math.floor(MAX_SIZE * (ratioArray[1] / ratioArray[0])));
  } else {
    canvas.width = Math.max(1, Math.floor(MAX_SIZE * (ratioArray[0] / ratioArray[1])));
    canvas.height = MAX_SIZE;
  }

  const width = (canvas.width - paddingLeft - paddingRight - marginEach * (cols - 1)) / cols;
  const height = (canvas.height - paddingTop - paddingBottom - marginEach * (rows - 1)) / rows;
  if (!(width > 0 && height > 0)) {
    throw new Error('Padding and spacing exceed collage canvas dimensions');
  }

  const context = canvas.getContext('2d')!;
  context.fillStyle = backgroundColor;
  context.fillRect(0, 0, canvas.width, canvas.height);

  const length = Math.min(photos.length, rows * cols);

  for (let i = 0; i < length; i++) {
    const photo = photos[i];
    if (!photo) break;
    const image = photo.image;
    const imageWidth = image.naturalWidth || image.width;
    const imageHeight = image.naturalHeight || image.height;
    if (!(imageWidth > 0 && imageHeight > 0)) continue;

    const x = paddingLeft + (i % cols) * (width + marginEach);
    const y = paddingTop + Math.floor(i / cols) * (height + marginEach);
    const imageRatio = imageWidth / imageHeight;

    if (imageRatio > width / height) {
      const cropWidth = imageHeight * (width / height);
      context.drawImage(image, (imageWidth - cropWidth) / 2, 0, cropWidth, imageHeight, x, y, width, height);
    } else {
      const cropHeight = imageWidth * (height / width);
      context.drawImage(image, 0, (imageHeight - cropHeight) / 2, imageWidth, cropHeight, x, y, width, height);
    }
  }

  return canvas;
};

export default SIMPLE_FUNC;

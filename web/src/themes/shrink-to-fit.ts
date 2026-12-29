const shrinkToFit = (startSize: number, isOverflowing: (size: number) => boolean, minSize = 20): number => {
  let size = startSize;
  while (size > minSize && isOverflowing(size)) {
    size -= 2;
  }
  return size;
};

export default shrinkToFit;

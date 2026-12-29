import { Tags } from 'exifreader';
import { getShortMakerName } from '../../utils/short-maker-name';

const KNOWN_35MM_SCALE_FACTORS: Record<string, number> = {
  'canon|canon powershot v1': 50 / 25.6,
  'canon|powershot v1': 50 / 25.6,
};

interface NumericTagLike {
  description?: string;
  value?: unknown;
}

const getTagNumber = (tag: NumericTagLike | undefined): number | undefined => {
  const value = tag?.value;
  if (typeof value === 'number') {
    return Number.isFinite(value) ? value : undefined;
  }

  if (Array.isArray(value)) {
    if (value.length >= 2 && typeof value[0] === 'number' && typeof value[1] === 'number' && value[1] !== 0) {
      return value[0] / value[1];
    }
    if (value.length === 1 && typeof value[0] === 'number') {
      return value[0];
    }
  }

  const description = tag?.description;
  if (typeof description === 'string') {
    const parsed = Number(description.match(/[\d.]+/)?.[0]);
    return Number.isFinite(parsed) ? parsed : undefined;
  }

  return undefined;
};

const getIsoValue = (tag: NumericTagLike | undefined): number | undefined => {
  const value = tag?.value;
  if (typeof value === 'number' && Number.isFinite(value) && value > 0) {
    return Math.round(value);
  }

  if (Array.isArray(value)) {
    const firstValid = value.find((item): item is number => typeof item === 'number' && Number.isFinite(item) && item > 0);
    if (firstValid !== undefined) {
      return Math.round(firstValid);
    }
  }

  if (typeof tag?.description === 'string') {
    const parsed = Number(tag.description.match(/\d+/)?.[0]);
    if (Number.isFinite(parsed) && parsed > 0) {
      return Math.round(parsed);
    }
  }

  return undefined;
};

const stripLeadingBrand = (model: string, prefix: string): string => {
  if (!prefix) return model;
  const escaped = prefix.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
  const pattern = new RegExp(`^${escaped}(?:[\\s-]+|$)`, 'i');
  if (!pattern.test(model)) return model;
  const stripped = model.replace(pattern, '').trim();
  return stripped || model;
};

const formatFocalLength = (value: number): string => {
  const roundedInteger = Math.round(value);
  if (Math.abs(value - roundedInteger) < 0.05) {
    return `${roundedInteger}mm`;
  }

  return `${Number(value.toFixed(1))}mm`;
};

const formatTakenAt = (description: string | undefined): string | undefined => {
  const match = description?.trim().match(/^(\d{4}):(\d{2}):(\d{2}) (\d{2}:\d{2}:\d{2})/);
  if (!match || Number(match[2]) < 1 || Number(match[2]) > 12 || Number(match[3]) < 1 || Number(match[3]) > 31) {
    return undefined;
  }

  return `${match[1]}-${match[2]}-${match[3]} ${match[4]}`;
};

const getKnown35mmScaleFactor = (make: string | undefined, model: string | undefined): number | undefined => {
  const key = `${make || ''}|${model || ''}`.toLowerCase();
  return KNOWN_35MM_SCALE_FACTORS[key];
};

class ExifMetadata {
  public make: string | undefined;
  public model: string | undefined;
  public lensModel: string | undefined;
  public focalLength: string | undefined;
  public focalLengthIn35mm: string | undefined;
  public fNumber: string | undefined;
  public iso: string | undefined;
  public exposureTime: string | undefined;
  public takenAt: string | undefined;

  constructor(metadata: Tags) {
    const make = metadata?.Make?.description?.trim();
    const rawModel = metadata?.Model?.description?.trim();
    let model = rawModel;

    if (make && model) {
      model = stripLeadingBrand(model, make);
      const shortMake = getShortMakerName(make);
      if (shortMake && shortMake.toLowerCase() !== make.toLowerCase()) {
        model = stripLeadingBrand(model, shortMake);
      }
    }

    this.make = make;
    this.model = model;

    const focalLengthValue = getTagNumber(metadata?.FocalLength);
    const focalLength = focalLengthValue ? formatFocalLength(focalLengthValue) : metadata?.FocalLength?.description?.replace(' mm', 'mm');
    const focalLength35mmFilmValue = getTagNumber(metadata?.FocalLengthIn35mmFilm);
    const uprightFocalLength35mmValue = getTagNumber(metadata?.UprightFocalLength35mm);
    const known35mmScaleFactor = getKnown35mmScaleFactor(make, rawModel) ?? getKnown35mmScaleFactor(make, model);
    const focalLengthIn35mmValue = focalLength35mmFilmValue || uprightFocalLength35mmValue || (focalLengthValue && known35mmScaleFactor ? focalLengthValue * known35mmScaleFactor : undefined);
    const focalLengthIn35mm = focalLengthIn35mmValue ? formatFocalLength(focalLengthIn35mmValue) : undefined;
    const fNumber = metadata?.FNumber?.description?.replace('f/', 'F');

    let lensInfo: string | undefined =
      metadata?.LensModel?.description ||
      metadata?.LensSpec?.description ||
      metadata?.LensSpecification?.description ||
      metadata?.Lens?.description ||
      metadata?.LensInfo?.description;

    if (lensInfo === '8.8-25.7 mm f/2.8' || lensInfo === '8.8-25.7 mm f/1.8-2.8') {
      lensInfo = '24-70mm F1.8-2.8';
    }

    if (!lensInfo) {
      const fallbackLensParts: string[] = [];
      const fl = focalLengthIn35mm || focalLength;
      if (fl) fallbackLensParts.push(fl);
      if (fNumber) fallbackLensParts.push(fNumber);
      const fallbackLens = fallbackLensParts.join(' ');
      lensInfo = fallbackLens || undefined;
    }

    this.lensModel = this.model && this.model.length >= 2 ? lensInfo?.replace(this.model, '')?.trim() : lensInfo;
    this.focalLength = focalLength;
    this.focalLengthIn35mm = focalLengthIn35mm;
    this.fNumber = fNumber;
    const isoValue = getIsoValue(metadata?.ISOSpeedRatings) ?? getIsoValue((metadata as Record<string, NumericTagLike | undefined>)?.PhotographicSensitivity);
    this.iso = isoValue !== undefined ? `ISO${isoValue}` : undefined;
    this.exposureTime = metadata?.ExposureTime?.description ? metadata?.ExposureTime?.description + 's' : undefined;
    this.takenAt = formatTakenAt(metadata?.DateTimeOriginal?.description);
  }
}

export default ExifMetadata;

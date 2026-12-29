import Photo from '../../core/photo';
import overrideExifMetadata from '../../core/exif-metadata/override-exif-metadata';
import { Store } from '../../store';

export interface MakerLogo {
  key: string;
  file: string;
  matchTokens?: RegExp;
  matchPhrase?: RegExp;
  modelOnlyTokens?: RegExp;
}

const MAKER_LOGOS: MakerLogo[] = [
  { key: 'APPLE', file: 'apple', matchTokens: /^APPLE$/, modelOnlyTokens: /^(?:IPHONE|IPAD)$/ },
  { key: 'CANON', file: 'canon', matchTokens: /^CANON/ },
  { key: 'CONTAX', file: 'contax', matchTokens: /^CONTAX$/ },
  { key: 'DJI', file: 'dji', matchTokens: /^DJI$/ },
  { key: 'EPSON', file: 'epson', matchTokens: /^EPSON$/ },
  { key: 'FUJI', file: 'fujifilm', matchTokens: /^FUJI/ },
  { key: 'GOLDSTAR', file: 'goldstar', matchPhrase: /\bGOLD\s*STAR\b/ },
  { key: 'HASSELBLAD', file: 'hasselblad', matchTokens: /^HASSELBLAD$/ },
  { key: 'LEICA', file: 'leica', matchTokens: /^(?:LEICA|LEITZ)$/ },
  { key: 'LG', file: 'lg', matchTokens: /^(?:LG|LGE)$/ },
  { key: 'MAMIYA', file: 'mamiya', matchTokens: /^MAMIYA$/ },
  { key: 'NIKON', file: 'nikon', matchTokens: /^NIKON$/ },
  { key: 'OLYMPUS', file: 'olympus', matchTokens: /^OLYMPUS$/ },
  { key: 'OM', file: 'om', matchPhrase: /\bOM\s*(?:DIGITAL|SYSTEM)\b/, matchTokens: /^OM$/ },
  { key: 'PANASONIC', file: 'lumix', matchTokens: /^(?:PANASONIC|LUMIX)$/ },
  { key: 'PHASEONE', file: 'phaseone', matchPhrase: /\bPHASE\s*ONE\b/ },
  { key: 'PENTAX', file: 'pentax', matchTokens: /^PENTAX$/ },
  { key: 'RICOH', file: 'ricoh', matchTokens: /^RICOH$/ },
  { key: 'SAMSUNG', file: 'samsung', matchTokens: /^SAMSUNG$/ },
  { key: 'SIGMA', file: 'sigma', matchTokens: /^SIGMA$/ },
  { key: 'SONY', file: 'sony', matchTokens: /^SONY$/ },
];

const normalizeText = (value: string | undefined): { phrase: string; tokens: string[] } => {
  const upper = (value ?? '').toUpperCase().trim();
  const tokens = upper.split(/[^A-Z0-9]+/).filter(Boolean);
  return { phrase: tokens.join(' '), tokens };
};

const matchesLogo = (logo: MakerLogo, value: string | undefined, includeModelOnly: boolean): boolean => {
  const { phrase, tokens } = normalizeText(value);
  if (tokens.length === 0) return false;
  if (logo.matchPhrase?.test(phrase)) return true;
  if (logo.matchTokens && tokens.some((token) => logo.matchTokens!.test(token))) return true;
  if (includeModelOnly && logo.modelOnlyTokens && tokens.some((token) => logo.modelOnlyTokens!.test(token))) return true;
  return false;
};

const matchText = (value: string | undefined, includeModelOnly: boolean): MakerLogo | undefined =>
  MAKER_LOGOS.find((logo) => matchesLogo(logo, value, includeModelOnly));

const findMakerLogo = (maker: string | undefined, model: string | undefined): MakerLogo | undefined => {
  const makerMatch = matchText(maker, false);

  if (makerMatch?.key === 'RICOH') {
    const pentax = MAKER_LOGOS.find((logo) => logo.key === 'PENTAX');
    if (pentax && matchesLogo(pentax, model, true)) {
      return pentax;
    }
  }

  if (makerMatch) {
    return makerMatch;
  }

  return matchText(model, true);
};

const loadedLogos = new Map<string, HTMLImageElement>();
const pendingLogoLoads = new Map<string, Promise<HTMLImageElement | null>>();

const getLogoCacheKey = (logo: MakerLogo, isDarkMode: boolean): string => `${logo.key}_${isDarkMode ? 'DARK' : 'LIGHT'}`;

const getLogoPath = (logo: MakerLogo, isDarkMode: boolean): string => `/maker/${isDarkMode ? 'dark' : 'light'}/${logo.file}.png`;

const resolveStrapMakerAndModel = (photo: Photo, store: Store): { maker: string | undefined; model: string | undefined } => {
  const override = overrideExifMetadata();
  const maker = override?.make || store.overrideCameraMaker.trim() || photo.metadata.make;
  const model = override?.model || store.overrideCameraModel.trim() || photo.metadata.model;
  return { maker, model };
};

const ensureMakerLogoLoaded = async (maker: string | undefined, model: string | undefined, isDarkMode: boolean): Promise<HTMLImageElement | null> => {
  if (typeof Image === 'undefined') return null;

  const makerLogo = findMakerLogo(maker, model);
  if (!makerLogo) return null;

  const cacheKey = getLogoCacheKey(makerLogo, isDarkMode);
  const cached = loadedLogos.get(cacheKey);
  if (cached && cached.complete && cached.naturalWidth > 0) {
    return cached;
  }

  const pending = pendingLogoLoads.get(cacheKey);
  if (pending) {
    return pending;
  }

  const task = new Promise<HTMLImageElement | null>((resolve) => {
    const image = new Image();
    image.onload = () => {
      const finalize = () => {
        pendingLogoLoads.delete(cacheKey);
        if (image.naturalWidth > 0) {
          loadedLogos.set(cacheKey, image);
          resolve(image);
        } else {
          resolve(null);
        }
      };

      if (typeof image.decode === 'function') {
        image.decode().then(finalize).catch(finalize);
      } else {
        finalize();
      }
    };
    image.onerror = () => {
      pendingLogoLoads.delete(cacheKey);
      resolve(null);
    };
    image.src = getLogoPath(makerLogo, isDarkMode);
  });

  pendingLogoLoads.set(cacheKey, task);
  return task;
};

const getLoadedMakerLogo = (maker: string | undefined, model: string | undefined, isDarkMode: boolean): HTMLImageElement | undefined => {
  const makerLogo = findMakerLogo(maker, model);
  if (!makerLogo) return undefined;

  const image = loadedLogos.get(getLogoCacheKey(makerLogo, isDarkMode));
  return image?.complete && image.naturalWidth > 0 ? image : undefined;
};

export { MAKER_LOGOS, findMakerLogo, resolveStrapMakerAndModel, ensureMakerLogoLoaded, getLoadedMakerLogo };

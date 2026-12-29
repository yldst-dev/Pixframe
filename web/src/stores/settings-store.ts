import { create } from 'zustand';
import { SupportedLanguage, OverrideMetadata } from '../types';
import { SafeStorage } from '../utils/safe-storage';
import themes from '../themes';

/**
 * Application settings state
 * Handles export settings, metadata configuration, and user preferences
 */
export interface SettingsState {
  // Language and localization
  language: SupportedLanguage;
  dateNotation: string;

  // Export settings
  quality: number;
  exportToJpeg: boolean;
  maintainExif: boolean;
  fixImageWidth: number;
  enableFixImageWidth: boolean;
  ratio: string;
  notCroppedMode: boolean;

  // Camera and lens settings
  showCameraMaker: boolean;
  showCameraModel: boolean;
  showLensModel: boolean;
  overrideCameraMaker: string;
  overrideCameraModel: string;
  overrideLensModel: string;

  // EXIF and metadata
  focalLength35mmMode: boolean;
  focalLengthRatioMode: boolean;
  focalLengthRatio: number;
  disableExposureMeter: boolean;
  overrideMetadataIndex: number | null;
  overridableMetadata: OverrideMetadata[];

  // Watermark
  fixWatermark: boolean;
  watermark: string;

  // Theme
  selectedThemeName: string;
  themeDarkMode: boolean;
}

export interface SettingsActions {
  setLanguage: (language: SupportedLanguage) => void;
  setDateNotation: (dateNotation: string) => void;
  setQuality: (quality: number) => void;
  setExportToJpeg: (exportToJpeg: boolean) => void;
  setMaintainExif: (maintainExif: boolean) => void;
  setFixImageWidth: (fixImageWidth: number) => void;
  setEnableFixImageWidth: (enableFixImageWidth: boolean) => void;
  setRatio: (ratio: string) => void;
  setNotCroppedMode: (notCroppedMode: boolean) => void;
  setShowCameraMaker: (showCameraMaker: boolean) => void;
  setShowCameraModel: (showCameraModel: boolean) => void;
  setShowLensModel: (showLensModel: boolean) => void;
  setOverrideCameraMaker: (overrideCameraMaker: string) => void;
  setOverrideCameraModel: (overrideCameraModel: string) => void;
  setOverrideLensModel: (overrideLensModel: string) => void;
  setFocalLength35mmMode: (focalLength35mmMode: boolean) => void;
  setFocalLengthRatioMode: (focalLengthRatioMode: boolean) => void;
  setFocalLengthRatio: (focalLengthRatio: number) => void;
  setDisableExposureMeter: (disableExposureMeter: boolean) => void;
  setOverrideMetadataIndex: (overrideMetadataIndex: number | null) => void;
  setOverridableMetadata: (overridableMetadata: OverrideMetadata[]) => void;
  setFixWatermark: (fixWatermark: boolean) => void;
  setWatermark: (watermark: string) => void;
  setSelectedThemeName: (name: string) => void;
  setThemeDarkMode: (themeDarkMode: boolean) => void;
}

export type SettingsStore = SettingsState & SettingsActions;

const DEFAULT_FIX_IMAGE_WIDTH = 1920;
const MAX_FIX_IMAGE_WIDTH = 4096;

const resolveFixImageWidth = (value: number): number => (Number.isFinite(value) && value > 0 ? Math.min(value, MAX_FIX_IMAGE_WIDTH) : DEFAULT_FIX_IMAGE_WIDTH);

const parseStoredMetadataList = (): OverrideMetadata[] => {
  const stored = SafeStorage.getJSONItem<unknown>('overridableMetadata', []);
  return Array.isArray(stored) ? (stored as OverrideMetadata[]) : [];
};

const parseStoredMetadataIndex = (listLength: number): number | null => {
  const raw = SafeStorage.getItem('overrideMetadataIndex', '').trim();
  if (!/^\d+$/.test(raw)) return null;
  const parsed = Number.parseInt(raw, 10);
  return Number.isInteger(parsed) && parsed >= 0 && parsed < listLength ? parsed : null;
};

const initialOverridableMetadata = parseStoredMetadataList();

export const useSettingsStore = create<SettingsStore>((set) => ({
  language: SafeStorage.getItem('language', 'en') as SupportedLanguage,
  dateNotation: SafeStorage.getItem('dateNotation', '2001/01/01 01:01:01'),
  quality: SafeStorage.getNumberItem('quality', 0.95),
  exportToJpeg: SafeStorage.getBooleanItem('exportToJpeg', true),
  maintainExif: SafeStorage.getBooleanItem('maintainExif', false),
  fixImageWidth: resolveFixImageWidth(SafeStorage.getIntItem('fixImageWidth', DEFAULT_FIX_IMAGE_WIDTH)),
  enableFixImageWidth: SafeStorage.getBooleanItem('enableFixImageWidth', false),
  ratio: SafeStorage.getItem('ratio', 'free'),
  notCroppedMode: SafeStorage.getBooleanItem('notCroppedMode', false),
  showCameraMaker: SafeStorage.getBooleanItem('showCameraMaker', true),
  showCameraModel: SafeStorage.getBooleanItem('showCameraModel', true),
  showLensModel: SafeStorage.getBooleanItem('showLensModel', true),
  overrideCameraMaker: SafeStorage.getItem('overrideCameraMaker', ''),
  overrideCameraModel: SafeStorage.getItem('overrideCameraModel', ''),
  overrideLensModel: SafeStorage.getItem('overrideLensModel', ''),
  focalLength35mmMode: SafeStorage.getBooleanItem('focalLength35mmMode', true),
  focalLengthRatioMode: SafeStorage.getBooleanItem('focalLengthRatioMode', false),
  focalLengthRatio: SafeStorage.getNumberItem('focalLengthRatio', 1),
  disableExposureMeter: SafeStorage.getBooleanItem('disableExposureMeter', false),
  overrideMetadataIndex: parseStoredMetadataIndex(initialOverridableMetadata.length),
  overridableMetadata: initialOverridableMetadata,
  fixWatermark: SafeStorage.getBooleanItem('fixWatermark', false),
  watermark: SafeStorage.getItem('watermark', ''),
  selectedThemeName: (() => {
    const savedTheme = SafeStorage.getItem('selectedThemeName', '');
    return themes.find(theme => theme.name === savedTheme)?.name || 'No frame';
  })(),
  themeDarkMode: SafeStorage.getBooleanItem('themeDarkMode', false),

  setLanguage: (language: SupportedLanguage) =>
    set(() => {
      SafeStorage.setItem('language', language);
      return { language };
    }),

  setDateNotation: (dateNotation: string) =>
    set(() => {
      SafeStorage.setItem('dateNotation', dateNotation);
      return { dateNotation };
    }),

  setQuality: (quality: number) =>
    set(() => {
      SafeStorage.setNumberItem('quality', quality);
      return { quality };
    }),

  setExportToJpeg: (exportToJpeg: boolean) =>
    set(() => {
      SafeStorage.setBooleanItem('exportToJpeg', exportToJpeg);
      return { exportToJpeg };
    }),

  setMaintainExif: (maintainExif: boolean) =>
    set(() => {
      SafeStorage.setBooleanItem('maintainExif', maintainExif);
      return { maintainExif };
    }),

  setFixImageWidth: (fixImageWidth: number) =>
    set(() => {
      const resolvedWidth = resolveFixImageWidth(fixImageWidth);
      SafeStorage.setNumberItem('fixImageWidth', resolvedWidth);
      return { fixImageWidth: resolvedWidth };
    }),

  setEnableFixImageWidth: (enableFixImageWidth: boolean) =>
    set(() => {
      SafeStorage.setBooleanItem('enableFixImageWidth', enableFixImageWidth);
      return { enableFixImageWidth };
    }),

  setRatio: (ratio: string) =>
    set(() => {
      SafeStorage.setItem('ratio', ratio);
      return { ratio };
    }),

  setNotCroppedMode: (notCroppedMode: boolean) =>
    set(() => {
      SafeStorage.setBooleanItem('notCroppedMode', notCroppedMode);
      return { notCroppedMode };
    }),

  setShowCameraMaker: (showCameraMaker: boolean) =>
    set(() => {
      SafeStorage.setBooleanItem('showCameraMaker', showCameraMaker);
      return { showCameraMaker };
    }),

  setShowCameraModel: (showCameraModel: boolean) =>
    set(() => {
      SafeStorage.setBooleanItem('showCameraModel', showCameraModel);
      return { showCameraModel };
    }),

  setShowLensModel: (showLensModel: boolean) =>
    set(() => {
      SafeStorage.setBooleanItem('showLensModel', showLensModel);
      return { showLensModel };
    }),

  setOverrideCameraMaker: (overrideCameraMaker: string) =>
    set(() => {
      SafeStorage.setItem('overrideCameraMaker', overrideCameraMaker);
      return { overrideCameraMaker };
    }),

  setOverrideCameraModel: (overrideCameraModel: string) =>
    set(() => {
      SafeStorage.setItem('overrideCameraModel', overrideCameraModel);
      return { overrideCameraModel };
    }),

  setOverrideLensModel: (overrideLensModel: string) =>
    set(() => {
      SafeStorage.setItem('overrideLensModel', overrideLensModel);
      return { overrideLensModel };
    }),

  setFocalLength35mmMode: (focalLength35mmMode: boolean) =>
    set(() => {
      SafeStorage.setBooleanItem('focalLength35mmMode', focalLength35mmMode);
      return { focalLength35mmMode };
    }),

  setFocalLengthRatioMode: (focalLengthRatioMode: boolean) =>
    set(() => {
      SafeStorage.setBooleanItem('focalLengthRatioMode', focalLengthRatioMode);
      return { focalLengthRatioMode };
    }),

  setFocalLengthRatio: (focalLengthRatio: number) =>
    set(() => {
      SafeStorage.setNumberItem('focalLengthRatio', focalLengthRatio);
      return { focalLengthRatio };
    }),

  setDisableExposureMeter: (disableExposureMeter: boolean) =>
    set(() => {
      SafeStorage.setBooleanItem('disableExposureMeter', disableExposureMeter);
      return { disableExposureMeter };
    }),

  setOverrideMetadataIndex: (overrideMetadataIndex: number | null) =>
    set(() => {
      if (overrideMetadataIndex === null) SafeStorage.removeItem('overrideMetadataIndex');
      else SafeStorage.setItem('overrideMetadataIndex', overrideMetadataIndex.toString());
      return { overrideMetadataIndex };
    }),

  setOverridableMetadata: (overridableMetadata: OverrideMetadata[]) =>
    set(() => {
      SafeStorage.setJSONItem('overridableMetadata', overridableMetadata);
      return { overridableMetadata };
    }),

  setFixWatermark: (fixWatermark: boolean) =>
    set(() => {
      SafeStorage.setBooleanItem('fixWatermark', fixWatermark);
      return { fixWatermark };
    }),

  setWatermark: (watermark: string) =>
    set(() => {
      SafeStorage.setItem('watermark', watermark);
      return { watermark };
    }),

  setSelectedThemeName: (selectedThemeName: string) =>
    set(() => {
      SafeStorage.setItem('selectedThemeName', selectedThemeName);
      return { selectedThemeName };
    }),

  setThemeDarkMode: (themeDarkMode: boolean) =>
    set(() => {
      SafeStorage.setBooleanItem('themeDarkMode', themeDarkMode);
      return { themeDarkMode };
    }),
}));

if (typeof window !== 'undefined') {
  window.addEventListener('storage', (event) => {
    if (event.key !== 'overridableMetadata' && event.key !== 'overrideMetadataIndex') return;
    const overridableMetadata = parseStoredMetadataList();
    const overrideMetadataIndex = parseStoredMetadataIndex(overridableMetadata.length);
    useSettingsStore.setState({ overridableMetadata, overrideMetadataIndex });
  });
}

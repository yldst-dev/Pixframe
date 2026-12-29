import Photo from '../core/photo';
import type { LoadingProgress, PhotoIntakeReport } from '../stores/ui-store';

export type SupportedLanguage = 'en' | 'ja' | 'ko' | 'zh-CN';

export interface OverrideMetadata {
  [key: string]: string;
}

export interface ThemeOptionBase {
  id: string;
  description?: string;
  default: unknown;
}

export interface ColorThemeOption extends ThemeOptionBase {
  type: 'color';
  default: string;
}

export interface NumberThemeOption extends ThemeOptionBase {
  type: 'number';
  default: number;
  min?: number;
  max?: number;
  step?: number;
}

export interface StringThemeOption extends ThemeOptionBase {
  type: 'string';
  default: string;
}

export interface SelectThemeOption extends ThemeOptionBase {
  type: 'select';
  default: string;
  options: string[];
}

export interface BooleanThemeOption extends ThemeOptionBase {
  type: 'boolean';
  default: boolean;
}

export interface RangeSliderThemeOption extends ThemeOptionBase {
  type: 'range-slider';
  default: number;
  min: number;
  max: number;
  step?: number;
}

export type ThemeOption = 
  | ColorThemeOption 
  | NumberThemeOption 
  | StringThemeOption 
  | SelectThemeOption 
  | BooleanThemeOption 
  | RangeSliderThemeOption;

export interface StoreState {
  overrideMetadataIndex: number | null;
  overridableMetadata: OverrideMetadata[];
  addOverridableMetadataPopup: boolean;
  language: SupportedLanguage;
  darkMode: boolean;
  quality: number;
  dateNotation: string;
  fixImageWidth: number;
  enableFixImageWidth: boolean;
  showCameraMaker: boolean;
  showCameraModel: boolean;
  showLensModel: boolean;
  overrideCameraMaker: string;
  overrideCameraModel: string;
  overrideLensModel: string;
  selectedThemeName: string;
  themeDarkMode: boolean;
  photos: Photo[];
  queuedFiles: File[];
  loading: boolean;
  loadingProgress: LoadingProgress;
  photoIntakeReport: PhotoIntakeReport | null;
  fixWatermark: boolean;
  watermark: string;
  exportToJpeg: boolean;
  maintainExif: boolean;
  focalLength35mmMode: boolean;
  focalLengthRatioMode: boolean;
  focalLengthRatio: number;
  disableExposureMeter: boolean;
  ratio: string;
  notCroppedMode: boolean;
}

export interface StoreActions {
  setOverrideMetadataIndex: (overrideMetadataIndex: number | null) => void;
  setOverridableMetadata: (overridableMetadata: OverrideMetadata[]) => void;
  setAddOverridableMetadataPopup: (opened: boolean) => void;
  setLanguage: (language: SupportedLanguage) => void;
  setDarkMode: (darkMode: boolean) => void;
  setQuality: (quality: number) => void;
  setDateNotation: (dateNotation: string) => void;
  setFixImageWidth: (fixImageWidth: number) => void;
  setEnableFixImageWidth: (enableFixImageWidth: boolean) => void;
  setShowCameraMaker: (showCameraMaker: boolean) => void;
  setShowCameraModel: (showCameraModel: boolean) => void;
  setShowLensModel: (showLensModel: boolean) => void;
  setOverrideCameraMaker: (overrideCameraMaker: string) => void;
  setOverrideCameraModel: (overrideCameraModel: string) => void;
  setOverrideLensModel: (overrideLensModel: string) => void;
  setSelectedThemeName: (name: string) => void;
  setThemeDarkMode: (themeDarkMode: boolean) => void;
  addPhotos: (photos: Photo[]) => void;
  removePhoto: (index: number) => void;
  clearAllPhotos: () => void;
  enqueueFiles: (files: File[]) => void;
  takeQueuedFiles: (count: number) => File[];
  setLoading: (loading: boolean) => void;
  setLoadingProgress: (progress: LoadingProgress) => void;
  setPhotoIntakeReport: (report: PhotoIntakeReport | null) => void;
  setFixWatermark: (fixWatermark: boolean) => void;
  setWatermark: (watermark: string) => void;
  setExportToJpeg: (exportToJpeg: boolean) => void;
  setMaintainExif: (maintainExif: boolean) => void;
  setFocalLength35mmMode: (focalLength35mmMode: boolean) => void;
  setFocalLengthRatioMode: (focalLengthRatioMode: boolean) => void;
  setFocalLengthRatio: (focalLengthRatio: number) => void;
  setDisableExposureMeter: (disableExposureMeter: boolean) => void;
  setRatio: (ratio: string) => void;
  setNotCroppedMode: (notCroppedMode: boolean) => void;
}

export interface Store extends StoreState, StoreActions {}

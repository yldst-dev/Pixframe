import { create } from 'zustand';
import type { PhotoIntakeReport } from '../core/photo-intake';
import { SafeStorage } from '../utils/safe-storage';

export type { IntakeFailure, IntakeFailureReason } from '../core/intake-failure';
export type { PhotoIntakeReport } from '../core/photo-intake';

export interface LoadingProgress {
  current: number;
  total: number;
  currentFileName: string;
}

const DEFAULT_LOADING_PROGRESS: LoadingProgress = {
  current: 0,
  total: 0,
  currentFileName: '',
};

export type SettingsTab = 'theme' | 'output' | 'display' | 'app';

export interface UIState {
  settingsTab: SettingsTab;
  settingsTabRequestId: number;
  addOverridableMetadataPopup: boolean;
  loading: boolean;
  loadingProgress: LoadingProgress;
  photoIntakeReport: PhotoIntakeReport | null;
  darkMode: boolean;
  isShortcutsOpen: boolean;
}

export interface UIActions {
  setShortcutsOpen: (opened: boolean) => void;
  setSettingsTab: (tab: SettingsTab) => void;
  setAddOverridableMetadataPopup: (opened: boolean) => void;
  setLoading: (loading: boolean) => void;
  setLoadingProgress: (progress: LoadingProgress) => void;
  setPhotoIntakeReport: (report: PhotoIntakeReport | null) => void;
  setDarkMode: (darkMode: boolean) => void;
}

export type UIStore = UIState & UIActions;

export const useUIStore = create<UIStore>((set) => ({
  settingsTab: 'theme',
  settingsTabRequestId: 0,
  addOverridableMetadataPopup: false,
  loading: false,
  loadingProgress: DEFAULT_LOADING_PROGRESS,
  photoIntakeReport: null,
  darkMode: SafeStorage.getBooleanItem('darkMode', false),
  isShortcutsOpen: false,

  setShortcutsOpen: (opened: boolean) => set({ isShortcutsOpen: opened }),
  setSettingsTab: (tab: SettingsTab) => set((state) => ({ settingsTab: tab, settingsTabRequestId: state.settingsTabRequestId + 1 })),
  setAddOverridableMetadataPopup: (opened: boolean) => set({ addOverridableMetadataPopup: opened }),
  setLoading: (loading: boolean) => set({ loading, loadingProgress: DEFAULT_LOADING_PROGRESS }),
  setLoadingProgress: (progress: LoadingProgress) => set({ loadingProgress: progress }),
  setPhotoIntakeReport: (report: PhotoIntakeReport | null) => set({ photoIntakeReport: report }),
  setDarkMode: (darkMode: boolean) =>
    set(() => {
      try {
        document.getElementById('theme')!.className = darkMode ? 'dark' : 'light';
        SafeStorage.setBooleanItem('darkMode', darkMode);
      } catch (error) {
        console.error('Failed to update dark mode:', error);
      }
      return { darkMode };
    }),
}));

try {
  const initialDarkMode = useUIStore.getState().darkMode;
  document.getElementById('theme')!.className = initialDarkMode ? 'dark' : 'light';
} catch (error) {
  console.error('Failed to initialize dark mode:', error);
}

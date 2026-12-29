import { useCallback, useMemo, useState } from 'react';
import { useTranslation } from 'react-i18next';
import { supportLanguages } from '../../../locales';
import { useSettingsStore } from '../../../stores/settings-store';
import { useUIStore } from '../../../stores/ui-store';
import type { SupportedLanguage } from '../../../types';
import { resolveLandingContent } from '../application/get-landing-content';
import type { LandingLanguageOption, ShowcaseSceneId } from '../domain/entities';
import type { LandingRepositoryPort } from '../domain/ports';
import { defaultLandingRepository } from '../infrastructure/static-landing-repository';

const LANGUAGE_OPTIONS: readonly LandingLanguageOption[] = [
  { code: 'ko', label: '한국어' },
  { code: 'en', label: 'English' },
  { code: 'ja', label: '日本語' },
  { code: 'zh-CN', label: '简体中文' },
];

const isSupportedLanguage = (value: string): value is SupportedLanguage => supportLanguages.includes(value);

export const useLandingController = (repository: LandingRepositoryPort = defaultLandingRepository) => {
  const { i18n } = useTranslation();
  const darkMode = useUIStore((state) => state.darkMode);
  const setDarkMode = useUIStore((state) => state.setDarkMode);
  const setLanguage = useSettingsStore((state) => state.setLanguage);
  const [selectedSceneId, setSelectedSceneId] = useState<ShowcaseSceneId>(() => (darkMode ? 'dark-frame' : 'light-frame'));

  const content = useMemo(() => resolveLandingContent(repository, selectedSceneId), [repository, selectedSceneId]);

  const currentLanguage = i18n.resolvedLanguage ?? 'ko';

  const selectScene = useCallback((sceneId: ShowcaseSceneId) => {
    setSelectedSceneId(sceneId);
  }, []);

  const toggleDarkMode = useCallback(() => {
    const nextDarkMode = !darkMode;
    setDarkMode(nextDarkMode);
    setSelectedSceneId(nextDarkMode ? 'dark-frame' : 'light-frame');
  }, [darkMode, setDarkMode]);

  const selectLanguage = useCallback(
    (languageCode: string) => {
      if (!isSupportedLanguage(languageCode)) return;
      void i18n.changeLanguage(languageCode);
      setLanguage(languageCode);
    },
    [i18n, setLanguage]
  );

  return {
    actions: content.actions,
    scenes: content.scenes,
    activeScene: content.activeScene,
    repositoryUrl: content.repositoryUrl,
    selectScene,
    darkMode,
    toggleDarkMode,
    currentLanguage,
    languageOptions: LANGUAGE_OPTIONS,
    selectLanguage,
  };
};

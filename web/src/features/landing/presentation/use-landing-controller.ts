import { useCallback, useEffect, useMemo, useState } from 'react';
import { useTranslation } from 'react-i18next';
import { supportLanguages } from '../../../locales';
import { useSettingsStore } from '../../../stores/settings-store';
import { useUIStore } from '../../../stores/ui-store';
import type { SupportedLanguage } from '../../../types';
import { resolveLandingContent } from '../application/get-landing-content';
import { loadLatestApkChecksum } from '../application/get-latest-apk-checksum';
import type { ApkChecksumState, LandingLanguageOption, ShowcaseSceneId } from '../domain/entities';
import type { ApkReleaseGatewayPort, LandingRepositoryPort } from '../domain/ports';
import { defaultApkReleaseGateway } from '../infrastructure/github-apk-checksum-gateway';
import { defaultLandingRepository } from '../infrastructure/static-landing-repository';

const LANGUAGE_OPTIONS: readonly LandingLanguageOption[] = [
  { code: 'ko', label: '한국어' },
  { code: 'en', label: 'English' },
  { code: 'ja', label: '日本語' },
  { code: 'zh-CN', label: '简体中文' },
];

const isSupportedLanguage = (value: string): value is SupportedLanguage => supportLanguages.includes(value);

export const useLandingController = (
  repository: LandingRepositoryPort = defaultLandingRepository,
  apkGateway: ApkReleaseGatewayPort = defaultApkReleaseGateway
) => {
  const { i18n } = useTranslation();
  const darkMode = useUIStore((state) => state.darkMode);
  const setDarkMode = useUIStore((state) => state.setDarkMode);
  const setLanguage = useSettingsStore((state) => state.setLanguage);
  const [selectedSceneId, setSelectedSceneId] = useState<ShowcaseSceneId>(() => (darkMode ? 'dark-frame' : 'light-frame'));
  const [apkChecksumState, setApkChecksumState] = useState<ApkChecksumState>({ status: 'loading' });

  const content = useMemo(() => resolveLandingContent(repository, selectedSceneId), [repository, selectedSceneId]);

  useEffect(() => {
    const controller = new AbortController();
    let isActive = true;

    void loadLatestApkChecksum(apkGateway, controller.signal)
      .then((checksum) => {
        if (!isActive) return;
        if (checksum) {
          setApkChecksumState({ status: 'ready', checksum });
        } else {
          setApkChecksumState({ status: 'unavailable', fallbackUrl: content.releasesUrl });
        }
      })
      .catch(() => {
        if (!isActive || controller.signal.aborted) return;
        setApkChecksumState({ status: 'unavailable', fallbackUrl: content.releasesUrl });
      });

    return () => {
      isActive = false;
      controller.abort();
    };
  }, [apkGateway, content.releasesUrl]);

  const actions = useMemo(() => {
    if (apkChecksumState.status !== 'ready') {
      return content.actions;
    }
    return content.actions.map((action) => (action.id === 'download-apk' ? { ...action, href: apkChecksumState.checksum.downloadUrl } : action));
  }, [apkChecksumState, content.actions]);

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
    actions,
    scenes: content.scenes,
    activeScene: content.activeScene,
    repositoryUrl: content.repositoryUrl,
    apkChecksumState,
    selectScene,
    darkMode,
    toggleDarkMode,
    currentLanguage,
    languageOptions: LANGUAGE_OPTIONS,
    selectLanguage,
  };
};

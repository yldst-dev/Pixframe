import { useCallback, useEffect, useMemo, useState } from 'react';
import { useTranslation } from 'react-i18next';
import { supportLanguages } from '../../../locales';
import { useSettingsStore } from '../../../stores/settings-store';
import { useUIStore } from '../../../stores/ui-store';
import type { SupportedLanguage } from '../../../types';
import {
  detectBrowserClientPlatform,
  resolveDefaultDownloadPlatform,
  resolveDefaultShowcaseScene,
} from '../application/detect-client-platform';
import { resolveLandingContent } from '../application/get-landing-content';
import { loadLatestReleaseArtifacts } from '../application/get-latest-apk-checksum';
import type {
  LandingLanguageOption,
  MobileDownloadPlatform,
  PlatformDownloadOption,
  ReleaseDownloadState,
  ShowcaseSceneId,
} from '../domain/entities';
import type { LandingRepositoryPort, ReleaseGatewayPort } from '../domain/ports';
import { defaultReleaseGateway } from '../infrastructure/github-apk-checksum-gateway';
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
  releaseGateway: ReleaseGatewayPort = defaultReleaseGateway
) => {
  const { i18n } = useTranslation();
  const darkMode = useUIStore((state) => state.darkMode);
  const setDarkMode = useUIStore((state) => state.setDarkMode);
  const setLanguage = useSettingsStore((state) => state.setLanguage);

  const clientPlatform = useMemo(() => detectBrowserClientPlatform(), []);
  const [selectedDownloadPlatform, setSelectedDownloadPlatform] = useState<MobileDownloadPlatform>(() =>
    resolveDefaultDownloadPlatform(clientPlatform)
  );
  const [selectedSceneId, setSelectedSceneId] = useState<ShowcaseSceneId>(() => resolveDefaultShowcaseScene(clientPlatform));
  const [releaseState, setReleaseState] = useState<ReleaseDownloadState>({ status: 'loading' });

  const content = useMemo(() => resolveLandingContent(repository, selectedSceneId), [repository, selectedSceneId]);

  useEffect(() => {
    const controller = new AbortController();
    let isActive = true;

    void loadLatestReleaseArtifacts(releaseGateway, content.defaultIpaUrl, content.altStoreSourceUrl, controller.signal)
      .then((release) => {
        if (!isActive) return;
        if (release) {
          setReleaseState({ status: 'ready', release });
        } else {
          setReleaseState({ status: 'unavailable', fallbackUrl: content.releasesUrl });
        }
      })
      .catch(() => {
        if (!isActive || controller.signal.aborted) return;
        setReleaseState({ status: 'unavailable', fallbackUrl: content.releasesUrl });
      });

    return () => {
      isActive = false;
      controller.abort();
    };
  }, [releaseGateway, content.defaultIpaUrl, content.altStoreSourceUrl, content.releasesUrl]);

  const downloadOptions = useMemo<readonly PlatformDownloadOption[]>(() => {
    const apkHref = releaseState.status === 'ready' ? releaseState.release.android.downloadUrl : content.defaultApkUrl;
    const ipaHref = releaseState.status === 'ready' ? releaseState.release.ios.downloadUrl : content.defaultIpaUrl;

    const androidOption: PlatformDownloadOption = {
      platform: 'android',
      href: apkHref,
      fileName: 'Pixframe-android.apk',
      labelKey: 'landing.download-apk',
      fallbackLabel: 'Download Android (APK)',
    };
    const iosOption: PlatformDownloadOption = {
      platform: 'ios',
      href: ipaHref,
      fileName: 'Pixframe-altstore.ipa',
      labelKey: 'landing.download-ipa',
      fallbackLabel: 'Download iOS (IPA)',
    };

    return selectedDownloadPlatform === 'ios' ? [iosOption, androidOption] : [androidOption, iosOption];
  }, [releaseState, content.defaultApkUrl, content.defaultIpaUrl, selectedDownloadPlatform]);

  const activeDownload = downloadOptions[0];
  const altStoreSourceUrl =
    releaseState.status === 'ready' && releaseState.release.ios.altStoreSourceUrl
      ? releaseState.release.ios.altStoreSourceUrl
      : content.altStoreSourceUrl;

  const currentLanguage = i18n.resolvedLanguage ?? 'ko';

  const selectScene = useCallback((sceneId: ShowcaseSceneId) => {
    setSelectedSceneId(sceneId);
  }, []);

  const selectDownloadPlatform = useCallback((platform: MobileDownloadPlatform) => {
    setSelectedDownloadPlatform(platform);
    setSelectedSceneId(platform);
  }, []);

  const toggleDarkMode = useCallback(() => {
    setDarkMode(!darkMode);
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
    appRoute: content.appRoute,
    activeDownload,
    downloadOptions,
    selectedDownloadPlatform,
    selectDownloadPlatform,
    altStoreSourceUrl,
    scenes: content.scenes,
    activeScene: content.activeScene,
    repositoryUrl: content.repositoryUrl,
    releaseState,
    selectScene,
    darkMode,
    toggleDarkMode,
    currentLanguage,
    languageOptions: LANGUAGE_OPTIONS,
    selectLanguage,
  };
};

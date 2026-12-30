import React, { useId } from 'react';
import { useTranslation } from 'react-i18next';
import type { LandingRepositoryPort, ReleaseGatewayPort } from '../domain/ports';
import ApkChecksumBar from './components/apk-checksum-bar';
import LandingActions from './components/landing-actions';
import LandingHeader from './components/landing-header';
import ShowcaseStage from './components/showcase-stage';
import { useLandingController } from './use-landing-controller';

interface LandingViewProps {
  repository?: LandingRepositoryPort;
  releaseGateway?: ReleaseGatewayPort;
}

const LandingView: React.FC<LandingViewProps> = ({ repository, releaseGateway }) => {
  const { t } = useTranslation();
  const headingId = useId();
  const {
    appRoute,
    activeDownload,
    downloadOptions,
    selectedDownloadPlatform,
    selectDownloadPlatform,
    altStoreSourceUrl,
    scenes,
    activeScene,
    repositoryUrl,
    releaseState,
    selectScene,
    darkMode,
    toggleDarkMode,
    currentLanguage,
    languageOptions,
    selectLanguage,
  } = useLandingController(repository, releaseGateway);

  return (
    <div className="landing-shell h-[100dvh] overflow-y-auto bg-[#F5F6F8] text-[#111318] dark:bg-[#0E1014] dark:text-[#F4F5F7]">
      <div className="mx-auto flex min-h-[100dvh] w-full max-w-[1180px] flex-col px-5 sm:px-10 lg:px-12">
        <LandingHeader
          repositoryUrl={repositoryUrl}
          darkMode={darkMode}
          onToggleDarkMode={toggleDarkMode}
          currentLanguage={currentLanguage}
          languageOptions={languageOptions}
          onSelectLanguage={selectLanguage}
        />

        <main className="flex flex-1 flex-col justify-center pb-8 pt-2 sm:pb-8 lg:pb-10 lg:pt-2">
          <section aria-labelledby={headingId} className="flex flex-col gap-6">
            <div className="grid grid-cols-1 gap-5 lg:grid-cols-[minmax(0,1fr)_500px] lg:items-end lg:gap-10">
              <div className="min-w-0">
                <h1 id={headingId} className="landing-display text-[30px] font-semibold leading-[1.15] sm:text-[40px] lg:text-[44px]">
                  {t('landing.headline', 'Frame your photos with camera details')}
                </h1>
              </div>

              <div className="flex min-w-0 flex-col gap-3">
                <p className="text-[15px] leading-6 text-[#555B68] dark:text-[#A1A7B3]">
                  {t('landing.subtitle', 'Keep original quality while adding clean borders and camera metadata.')}
                </p>
                <LandingActions
                  appRoute={appRoute}
                  activeDownload={activeDownload}
                  downloadOptions={downloadOptions}
                  altStoreSourceUrl={altStoreSourceUrl}
                  onSelectDownloadPlatform={selectDownloadPlatform}
                />
                <ApkChecksumBar state={releaseState} platform={selectedDownloadPlatform} altStoreSourceUrl={altStoreSourceUrl} />
              </div>
            </div>

            <ShowcaseStage scenes={scenes} activeScene={activeScene} onSelectScene={selectScene} />
          </section>
        </main>
      </div>
    </div>
  );
};

export default LandingView;

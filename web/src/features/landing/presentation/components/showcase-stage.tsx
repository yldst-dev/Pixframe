import React from 'react';
import { useTranslation } from 'react-i18next';
import type { ShowcaseScene, ShowcaseSceneId } from '../../domain/entities';

interface ShowcaseStageProps {
  scenes: readonly ShowcaseScene[];
  activeScene: ShowcaseScene;
  onSelectScene: (sceneId: ShowcaseSceneId) => void;
}

const ShowcaseStage: React.FC<ShowcaseStageProps> = ({ scenes, activeScene, onSelectScene }) => {
  const { t } = useTranslation();

  return (
    <div className="relative w-full">
      <div className="landing-stage-frame relative aspect-[16/10] w-full overflow-hidden border border-[#111318]/12 bg-[#ECEEF1] sm:aspect-video lg:aspect-auto lg:h-[clamp(350px,54dvh,520px)] dark:border-white/12 dark:bg-[#14161A]">
        {scenes.map((scene) => {
          const isActive = scene.id === activeScene.id;
          return (
            <img
              key={scene.id}
              src={scene.imageSrc}
              alt={t(scene.altKey, scene.fallbackAlt)}
              width={1600}
              height={900}
              decoding="async"
              fetchPriority={isActive ? 'high' : 'low'}
              aria-hidden={!isActive}
              data-active={isActive ? 'true' : 'false'}
              className={`landing-stage-image absolute inset-0 h-full w-full object-contain px-3 pb-4 pt-3 sm:px-6 sm:pb-16 sm:pt-4 ${isActive ? 'opacity-100' : 'pointer-events-none opacity-0'}`}
            />
          );
        })}
      </div>

      <div
        role="radiogroup"
        aria-label={t('landing.scene-selector-label', 'Platform app preview')}
        className="mt-3 grid w-full grid-flow-col auto-cols-fr border border-[#111318]/15 bg-white p-1 sm:absolute sm:bottom-4 sm:left-4 sm:mt-0 sm:w-auto sm:min-w-[336px] dark:border-white/15 dark:bg-[#111318]"
      >
        {scenes.map((scene) => {
          const isSelected = scene.id === activeScene.id;
          return (
            <button
              key={scene.id}
              type="button"
              role="radio"
              aria-checked={isSelected}
              onClick={() => onSelectScene(scene.id)}
              className={`relative inline-flex min-h-11 items-center justify-center whitespace-nowrap px-4 py-2.5 text-[14px] font-semibold leading-5 transition-colors duration-150 ease-out focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2 focus-visible:ring-offset-background sm:px-5 ${
                isSelected ? 'bg-[#111318] text-white dark:bg-[#F4F5F7] dark:text-[#111318]' : 'bg-transparent text-[#555B68] hover:bg-[#ECEEF2] hover:text-[#111318] dark:text-[#A1A7B3] dark:hover:bg-[#1B1F27] dark:hover:text-[#F4F5F7]'
              }`}
            >
              <span aria-hidden="true" className={`absolute inset-y-2.5 left-0 w-[3px] bg-[#C83226] transition-opacity duration-200 ${isSelected ? 'opacity-100' : 'opacity-0'}`} />
              <span>{t(scene.labelKey, scene.fallbackLabel)}</span>
            </button>
          );
        })}
      </div>
    </div>
  );
};

export default ShowcaseStage;

import type { LandingContent, ShowcaseSceneId } from '../domain/entities';
import type { LandingRepositoryPort } from '../domain/ports';

export const resolveLandingContent = (repository: LandingRepositoryPort, requestedSceneId?: ShowcaseSceneId): LandingContent => {
  const actions = repository.getActions();
  const scenes = repository.getScenes();
  if (scenes.length === 0) {
    throw new Error('Landing showcase requires at least one scene.');
  }

  const activeScene = (requestedSceneId ? scenes.find((scene) => scene.id === requestedSceneId) : undefined) ?? scenes[0];

  return {
    actions,
    scenes,
    activeScene,
    repositoryUrl: repository.getRepositoryUrl(),
    releasesUrl: repository.getReleasesUrl(),
  };
};

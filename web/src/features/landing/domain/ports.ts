import type { LandingAction, ShowcaseScene } from './entities';

export interface LandingRepositoryPort {
  getActions(): readonly LandingAction[];
  getScenes(): readonly ShowcaseScene[];
  getRepositoryUrl(): string;
}

export type LandingActionId = 'open-app' | 'download-apk';

export type LandingActionKind = 'internal' | 'download';

export type LandingActionEmphasis = 'primary' | 'secondary';

export interface LandingAction {
  readonly id: LandingActionId;
  readonly href: string;
  readonly kind: LandingActionKind;
  readonly emphasis: LandingActionEmphasis;
  readonly labelKey: string;
  readonly fallbackLabel: string;
  readonly downloadFileName?: string;
}

export type ShowcaseSceneId = 'light-frame' | 'dark-frame';

export interface ShowcaseScene {
  readonly id: ShowcaseSceneId;
  readonly imageSrc: string;
  readonly labelKey: string;
  readonly fallbackLabel: string;
  readonly altKey: string;
  readonly fallbackAlt: string;
}

export interface LandingLanguageOption {
  readonly code: string;
  readonly label: string;
}

export interface LandingContent {
  readonly actions: readonly LandingAction[];
  readonly scenes: readonly ShowcaseScene[];
  readonly activeScene: ShowcaseScene;
  readonly repositoryUrl: string;
}

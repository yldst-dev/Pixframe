export type IntakeFailureReason = 'unsupported' | 'decode-failed' | 'heic-failed' | 'unknown';

export interface IntakeFailure {
  name: string;
  reason: IntakeFailureReason;
}

export class PhotoCreateError extends Error {
  public readonly reason: IntakeFailureReason;

  constructor(reason: IntakeFailureReason, message: string) {
    super(message);
    this.name = 'PhotoCreateError';
    this.reason = reason;
  }
}

export const getFailureReason = (error: unknown): IntakeFailureReason => (error instanceof PhotoCreateError ? error.reason : 'unknown');

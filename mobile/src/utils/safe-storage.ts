import { App } from '@capacitor/app';
import { Capacitor } from '@capacitor/core';
import { Preferences } from '@capacitor/preferences';

const NATIVE_KEY_PREFIX = 'ls:';

export class SafeStorage {
  private static hydrated = false;
  private static lifecycleReady = false;
  private static readonly volatileItems = new Map<string, string>();
  private static readonly reportedFailures = new Set<string>();

  private static isNativePlatform(): boolean {
    return Capacitor.isNativePlatform();
  }

  private static report(action: string, key: string | undefined, error: unknown): void {
    const reason = error instanceof Error ? error.message : 'Unknown error';
    const signature = `${action}:${key ?? ''}:${reason}`;
    if (this.reportedFailures.has(signature)) return;
    this.reportedFailures.add(signature);
    console.error(`localStorage ${action} failed${key === undefined ? '' : ` for key: ${key}`}: ${reason}`);
  }

  private static toNativeKey(key: string): string {
    return `${NATIVE_KEY_PREFIX}${key}`;
  }

  private static fromNativeKey(key: string): string {
    return key.startsWith(NATIVE_KEY_PREFIX) ? key.slice(NATIVE_KEY_PREFIX.length) : key;
  }

  private static async setNativeItem(key: string, value: string): Promise<void> {
    if (!this.isNativePlatform()) return;
    await Preferences.set({ key: this.toNativeKey(key), value });
  }

  private static async removeNativeItem(key: string): Promise<void> {
    if (!this.isNativePlatform()) return;
    await Preferences.remove({ key: this.toNativeKey(key) });
  }

  private static mirrorToNative(operation: Promise<void>, action: string, key: string): void {
    operation.catch((error: unknown) => this.report(`native ${action}`, key, error));
  }

  private static writeLocal(key: string, value: string): boolean {
    try {
      localStorage.setItem(key, value);
      this.volatileItems.delete(key);
      return true;
    } catch (error) {
      this.volatileItems.set(key, value);
      this.report('write', key, error);
      return false;
    }
  }

  private static readRaw(key: string): string | null {
    const volatileItem = this.volatileItems.get(key);
    if (volatileItem !== undefined) return volatileItem;

    try {
      return localStorage.getItem(key);
    } catch (error) {
      this.report('read', key, error);
      return null;
    }
  }

  static async hydrateFromNative(): Promise<void> {
    if (this.hydrated) return;
    this.hydrated = true;

    if (!this.isNativePlatform()) return;

    try {
      const { keys } = await Preferences.keys();
      const nativeKeys = keys.filter((key) => key.startsWith(NATIVE_KEY_PREFIX));
      await Promise.all(
        nativeKeys.map(async (nativeKey) => {
          const { value } = await Preferences.get({ key: nativeKey });
          if (value === null) return;
          this.writeLocal(this.fromNativeKey(nativeKey), value);
        })
      );
    } catch (error) {
      console.error('Failed to hydrate storage from native preferences', error);
    }
  }

  static async flushToNative(): Promise<void> {
    if (!this.isNativePlatform()) return;

    try {
      await Promise.all(
        this.keys().map(async (key) => {
          const value = this.readRaw(key);
          if (value === null) return;
          await this.setNativeItem(key, value);
        })
      );
    } catch (error) {
      console.error('Failed to flush local storage into native preferences', error);
    }
  }

  static async setupLifecycleSync(): Promise<void> {
    if (this.lifecycleReady || !this.isNativePlatform()) return;
    this.lifecycleReady = true;

    await App.addListener('appStateChange', ({ isActive }) => {
      if (!isActive) {
        void this.flushToNative();
      }
    });
  }

  static getItem<T = string>(key: string, fallback: T): T {
    const item = this.readRaw(key);
    return item === null ? fallback : (item as T);
  }

  static getJSONItem<T>(key: string, fallback: T): T {
    const item = this.readRaw(key);
    if (item === null) return fallback;

    try {
      return JSON.parse(item) as T;
    } catch (error) {
      this.report('parse', key, error);
      return fallback;
    }
  }

  static getBooleanItem(key: string, fallback = false): boolean {
    const value = this.getItem(key, fallback.toString());
    return value === 'true';
  }

  static getNumberItem(key: string, fallback = 0): number {
    const value = this.getItem(key, fallback.toString());
    const parsed = parseFloat(value);
    return Number.isNaN(parsed) ? fallback : parsed;
  }

  static getIntItem(key: string, fallback = 0): number {
    const value = this.getItem(key, fallback.toString());
    const parsed = parseInt(value, 10);
    return Number.isNaN(parsed) ? fallback : parsed;
  }

  static setItem(key: string, value: string): boolean {
    const stored = this.writeLocal(key, value);
    this.mirrorToNative(this.setNativeItem(key, value), 'write', key);
    return stored;
  }

  static setJSONItem<T>(key: string, value: T): boolean {
    let serialized: string;
    try {
      serialized = JSON.stringify(value);
    } catch (error) {
      this.report('serialize', key, error);
      return false;
    }

    return this.setItem(key, serialized);
  }

  static setBooleanItem(key: string, value: boolean): boolean {
    return this.setItem(key, value.toString());
  }

  static setNumberItem(key: string, value: number): boolean {
    return this.setItem(key, value.toString());
  }

  static removeItem(key: string): void {
    this.volatileItems.delete(key);

    try {
      localStorage.removeItem(key);
    } catch (error) {
      this.report('remove', key, error);
    }
    this.mirrorToNative(this.removeNativeItem(key), 'remove', key);
  }

  static clear(): void {
    const keys = this.keys();
    this.volatileItems.clear();

    try {
      localStorage.clear();
    } catch (error) {
      this.report('clear', undefined, error);
    }
    keys.forEach((key) => {
      this.mirrorToNative(this.removeNativeItem(key), 'remove', key);
    });
  }

  static keys(): string[] {
    try {
      return Array.from(new Set([...Object.keys(localStorage), ...this.volatileItems.keys()]));
    } catch (error) {
      this.report('keys', undefined, error);
      return Array.from(this.volatileItems.keys());
    }
  }
}

export async function initializeSafeStorage(): Promise<void> {
  await SafeStorage.hydrateFromNative();
  await SafeStorage.setupLifecycleSync();
}

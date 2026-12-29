export class SafeStorage {
  private static readonly volatileItems = new Map<string, string>();
  private static readonly reportedFailures = new Set<string>();

  private static report(action: string, key: string | undefined, error: unknown): void {
    const reason = error instanceof Error ? error.message : 'Unknown error';
    const signature = `${action}:${key ?? ''}:${reason}`;
    if (this.reportedFailures.has(signature)) return;
    this.reportedFailures.add(signature);
    console.error(`localStorage ${action} failed${key === undefined ? '' : ` for key: ${key}`}: ${reason}`);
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

  static getBooleanItem(key: string, fallback: boolean = false): boolean {
    const value = this.getItem(key, fallback.toString());
    return value === 'true';
  }

  static getNumberItem(key: string, fallback: number = 0): number {
    const value = this.getItem(key, fallback.toString());
    const parsed = parseFloat(value);
    return isNaN(parsed) ? fallback : parsed;
  }

  static getIntItem(key: string, fallback: number = 0): number {
    const value = this.getItem(key, fallback.toString());
    const parsed = parseInt(value, 10);
    return isNaN(parsed) ? fallback : parsed;
  }

  static setItem(key: string, value: string): boolean {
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
  }

  static clear(): void {
    this.volatileItems.clear();

    try {
      localStorage.clear();
    } catch (error) {
      this.report('clear', undefined, error);
    }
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

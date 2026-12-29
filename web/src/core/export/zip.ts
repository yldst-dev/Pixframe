import JSZip from 'jszip';
import { sanitizeFileNameSegment } from './format';

export class ZipWriter {
  private readonly zip = new JSZip();
  private bytes = 0;

  get size(): number {
    return this.bytes;
  }

  addFile(file: { blob: Blob; filename: string }): void {
    const now = new Date();
    const localDate = new Date(now.getTime() - now.getTimezoneOffset() * 60000);
    const safeName = sanitizeFileNameSegment(file.filename, 'photo');
    this.zip.file(this.uniqueFilename(safeName), file.blob, { date: localDate });
    this.bytes += file.blob.size;
  }

  private uniqueFilename(filename: string): string {
    if (!this.zip.file(filename)) return filename;
    const dot = filename.lastIndexOf('.');
    const base = dot > 0 ? filename.slice(0, dot) : filename;
    const extension = dot > 0 ? filename.slice(dot) : '';
    let index = 2;
    while (this.zip.file(`${base} (${index})${extension}`)) index += 1;
    return `${base} (${index})${extension}`;
  }

  async finalize(): Promise<Blob> {
    return await this.zip.generateAsync({ type: 'blob' });
  }
}

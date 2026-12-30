# Export Pipeline

## Goals

- Keep PNG export lossless
- Process files sequentially
- Release canvas and object URLs immediately after use
- Keep the WebAssembly boundary limited to PNG encoding
- Keep browser save logic isolated from the export core

## Module Layout

- `web/src/core/export/*`

### Core

- `format.ts`
  - Resolves export MIME type, extension, and JPEG quality
- `encode.ts`
  - Uses `@jsquash/png` for PNG encoding
  - Uses native `canvas.toBlob()` for JPEG encoding
- `theme-options.ts`
  - Merges theme defaults with current overrides
- `sequential-photo-export.ts`
  - Renders, encodes, and yields one file at a time
- `zip.ts`
  - Accepts binary blobs and creates ZIP output
- `blob.ts`
  - Converts between `Blob` and object URLs

### Browser Adapters

- `core/file-system/download.ts`
  - Accepts `Blob | string`
  - Saves via `file-saver` with normalized timestamps
- `core/file-system/compress.ts`
  - Accepts `Blob | string`
  - Normalizes inputs to `Blob` and writes ZIP output as `Blob`

## Contracts

### Export Encoder

- Input
  - `HTMLCanvasElement`
  - `ExportFormat`
  - `quality: number`
- Output
  - `Promise<Blob>`

### Sequential Export

- Input
  - `photos`
  - `store`
  - `themeFunc`
  - `themeName`
  - `themeOptions`
  - optional `onProgress`
- Output
  - `AsyncGenerator<{ filename: string; blob: Blob; mimeType: 'image/png' | 'image/jpeg' }>`

### Download Adapter

- Input
  - `filename`
  - `Blob | string`
- Behavior
  - Browser: save with `file-saver`

## Processing Rules

1. Build theme options once per export action.
2. Render one photo.
3. Encode one blob.
4. Save or append to ZIP immediately.
5. Free the canvas in the same iteration.
6. Revoke object URLs when cache entries are replaced or evicted.

## Test Strategy

- Type contract check
  - `npx tsc -p web/tsconfig.json --noEmit`
- Lint
  - `cd web && npm run lint`
- Build
  - `cd web && npm run build`
- Security
  - `cd web && npm audit --omit=dev`

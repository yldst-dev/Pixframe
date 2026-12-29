import { Capacitor } from '@capacitor/core';
import { useTranslation } from 'react-i18next';
import { IoDownloadOutline } from 'react-icons/io5';
import Button from '../../../../components/ui/button';
import convert from '../../../../core/drawing/convert';
import free from '../../../../core/drawing/free';
import compress from '../../../../core/file-system/compress';
import download from '../../../../core/file-system/download';
import saveNativeBatch from '../../../../core/file-system/save-native-batch';
import type Photo from '../../../../core/photo';
import { showToast } from '../../../../core/toast';
import { useSettingsStore } from '../../../../stores/settings-store';
import { useStore } from '../store';
import SIMPLE_FUNC from '../theme/SIMPLE';

const isValidRatio = (ratio: string): boolean => {
  const parts = ratio.split(':').map(Number);
  return parts.length === 2 && parts.every((value) => Number.isFinite(value) && value > 0);
};

const DownloadPhotoButton = () => {
  const { t } = useTranslation();
  const photoCount = useStore((state) => state.photos.length);
  const rowCount = useStore((state) => state.numberOfRow);
  const columnCount = useStore((state) => state.numberOfColumn);
  const isLoading = useStore((state) => state.loading);
  const collageCount = Math.ceil(photoCount / (rowCount * columnCount));

  const handleDownload = async () => {
    const { photos, loading, setLoading, setLoadingProgress, backgroundColor, ratio, numberOfRow, numberOfColumn, paddingTop, paddingBottom, paddingLeft, paddingRight, marginEach } = useStore.getState();
    if (photos.length === 0 || loading) return;

    if (!isValidRatio(ratio)) {
      showToast({ message: t('lab.ratio-invalid', 'Enter the aspect ratio as width:height, for example 4:5.'), variant: 'error' });
      return;
    }

    const { exportToJpeg, quality } = useSettingsStore.getState();
    const type = exportToJpeg ? 'image/jpeg' : 'image/png';
    const extension = exportToJpeg ? 'jpg' : 'png';
    const resolveFileName = (index: number): string => `collage-${index}.${extension}`;

    const renderGroup = async (group: Photo[]): Promise<Blob> => {
      await Promise.all(group.map((photo) => photo.loadImage()));
      const canvas = SIMPLE_FUNC(group, { backgroundColor, ratio, numberOfRow, numberOfColumn, paddingTop, paddingBottom, paddingLeft, paddingRight, marginEach });
      try {
        return await convert(canvas, { type, quality });
      } finally {
        free(canvas);
      }
    };

    setLoading(true);
    try {
      const groups: Photo[][] = [];
      for (let i = 0; i < photos.length; i += numberOfRow * numberOfColumn) {
        groups.push(photos.slice(i, i + numberOfRow * numberOfColumn));
      }
      setLoadingProgress({ current: 0, total: groups.length, currentFileName: '' });
      await new Promise((resolve) => setTimeout(resolve, 100));

      if (Capacitor.isNativePlatform()) {
        const result = await saveNativeBatch(
          {
            total: groups.length,
            getFileName: resolveFileName,
            getFile: async (index: number) => ({ filename: resolveFileName(index), data: await renderGroup(groups[index]) }),
          },
          {
            onProgress: (completed, total) => {
              const safeCompleted = Math.min(Math.max(completed, 0), total);
              setLoadingProgress({ current: safeCompleted, total, currentFileName: resolveFileName(safeCompleted > 0 ? safeCompleted - 1 : 0) });
            },
          },
        );

        if (result.failed.length > 0) {
          console.error(`Native collage save failed for ${result.failed.length} files`, result.failed);
          showToast({ message: t('error.download_failed', 'Download failed. Please try again.'), variant: 'error', durationMs: 6000 });
          return;
        }
      } else if (groups.length === 1) {
        setLoadingProgress({ current: 1, total: 1, currentFileName: `collage.${extension}` });
        await download(`collage.${extension}`, await renderGroup(groups[0]));
      } else {
        const files: { filename: string; data: Blob }[] = [];
        for (const [index, group] of groups.entries()) {
          setLoadingProgress({ current: index + 1, total: groups.length, currentFileName: resolveFileName(index) });
          files.push({ filename: resolveFileName(index), data: await renderGroup(group) });
        }
        await download('images.zip', await compress(files));
      }

      showToast({ message: t('toast.download-complete', 'Download complete. {{count}} exported.', { count: groups.length }) });
    } catch (error) {
      console.error(`Collage export failed (photos: ${photos.length})`, error instanceof Error ? error.message : 'Unknown error');
      showToast({ message: t('error.download_failed', 'Download failed. Please try again.'), variant: 'error', durationMs: 6000 });
    } finally {
      setLoading(false);
    }
  };

  return (
    <Button variant="outline" size="lg" disabled={photoCount === 0 || isLoading} onClick={() => void handleDownload()}>
      <IoDownloadOutline size={20} aria-hidden="true" />
      {t('root.download', 'Download')}
      <span className="tabular-nums text-muted-foreground">{collageCount}</span>
    </Button>
  );
};

export default DownloadPhotoButton;

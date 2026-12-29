import { Media } from '@capacitor-community/media';
import { Capacitor } from '@capacitor/core';
import saveAs from 'file-saver';
import { blobToDataUrl } from '../export/blob';

type DownloadData = Blob | string;

const withDownloadTimestamp = (filename: string, data: DownloadData): DownloadData => {
  if (!(data instanceof Blob)) {
    return data;
  }

  return new File([data], filename, {
    lastModified: Date.now(),
    type: data.type,
  });
};

const resolveNativePath = async (data: DownloadData): Promise<string> => {
  if (typeof data === 'string') {
    return data;
  }

  return await blobToDataUrl(data);
};

const isGalleryData = (data: DownloadData): boolean => typeof data === 'string' || data.type === '' || data.type.startsWith('image/');

export default async function download(filename: string, data: DownloadData): Promise<void> {
  const useNativeGallery = Capacitor.isNativePlatform() && isGalleryData(data);

  if (useNativeGallery) {
    const { albums } = await Media.getAlbums();
    if (!albums.map((album) => album.name).includes('EXIF Frame')) {
      await Media.createAlbum({ name: 'EXIF Frame' });
    }
  }

  switch (useNativeGallery ? Capacitor.getPlatform() : 'web') {
    case 'ios': {
      const path = await resolveNativePath(data);
      await Media.savePhoto({
        fileName: filename,
        path,
        albumIdentifier: (await Media.getAlbums()).albums.find((album) => album.name === 'EXIF Frame')?.identifier,
      });
      break;
    }

    case 'android': {
      const path = await resolveNativePath(data);
      const uniquePrefix = typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function' ? crypto.randomUUID().slice(0, 8) : Date.now().toString(36);
      await Media.savePhoto({
        fileName: `${uniquePrefix}_${filename}`,
        path,
        albumIdentifier: (await Media.getAlbums()).albums.find((album) => album.name === 'EXIF Frame')?.identifier,
      });
      break;
    }

    case 'web':
      saveAs(withDownloadTimestamp(filename, data), filename);
      break;
  }
}

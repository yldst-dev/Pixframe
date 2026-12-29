import { create } from 'zustand';
import Photo from '../core/photo';

const revokePhotoUrls = (photos: Photo[]) => {
  photos.forEach((photo) => photo.dispose());
};

export interface PhotoState {
  photos: Photo[];
  queuedFiles: File[];
}

export interface PhotoActions {
  addPhotos: (photos: Photo[]) => void;
  removePhoto: (index: number) => void;
  clearAllPhotos: () => void;
  enqueueFiles: (files: File[]) => void;
  takeQueuedFiles: (count: number) => File[];
}

export type PhotoStore = PhotoState & PhotoActions;

export const usePhotoStore = create<PhotoStore>((set) => ({
  photos: [],
  queuedFiles: [],

  addPhotos: (photos: Photo[]) =>
    set((state) => ({
      photos: [...state.photos, ...photos],
    })),
  removePhoto: (index: number) =>
    set((state) => {
      const removedPhoto = state.photos[index];
      if (removedPhoto) {
        revokePhotoUrls([removedPhoto]);
      }
      return {
        photos: state.photos.filter((_, i) => i !== index),
      };
    }),
  clearAllPhotos: () =>
    set((state) => {
      if (state.photos.length > 0) {
        revokePhotoUrls(state.photos);
      }
      return { photos: [] };
    }),
  enqueueFiles: (files: File[]) =>
    set((state) => ({
      queuedFiles: [...state.queuedFiles, ...files],
    })),
  takeQueuedFiles: (count: number) => {
    let queuedFiles: File[] = [];
    set((state) => {
      const takeCount = Math.max(0, Math.floor(count));
      queuedFiles = state.queuedFiles.slice(0, takeCount);
      return {
        queuedFiles: state.queuedFiles.slice(takeCount),
      };
    });
    return queuedFiles;
  },
}));

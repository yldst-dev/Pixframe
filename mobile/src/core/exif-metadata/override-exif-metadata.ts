import { SafeStorage } from '../../utils/safe-storage';

const overrideExifMetadata = () => {
  const overridableMetadata = SafeStorage.getJSONItem<unknown>('overridableMetadata', []);
  if (!Array.isArray(overridableMetadata)) return null;

  const rawIndex = SafeStorage.getItem('overrideMetadataIndex', '');
  if (!/^\d+$/.test(rawIndex.trim())) return null;

  const index = Number.parseInt(rawIndex, 10);
  if (!Number.isInteger(index) || index < 0 || index >= overridableMetadata.length) {
    return null;
  }

  const candidate = overridableMetadata[index];
  return candidate && typeof candidate === 'object' ? (candidate as Record<string, string>) : null;
};

export default overrideExifMetadata;

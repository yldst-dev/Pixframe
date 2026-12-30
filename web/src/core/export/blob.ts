export const createObjectUrl = (blob: Blob): string => URL.createObjectURL(blob);

export const revokeObjectUrl = (url?: string | null): void => {
  if (!url) {
    return;
  }

  URL.revokeObjectURL(url);
};

export const inputToBlob = async (input: Blob | string): Promise<Blob> => {
  if (input instanceof Blob) {
    return input;
  }

  const response = await fetch(input);

  if (!response.ok) {
    throw new Error('Failed to convert input to blob');
  }

  return await response.blob();
};

import saveAs from 'file-saver';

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

export default async function download(filename: string, data: DownloadData): Promise<void> {
  saveAs(withDownloadTimestamp(filename, data), filename);
}

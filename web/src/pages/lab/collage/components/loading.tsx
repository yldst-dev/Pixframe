import { LoadingOverlay } from '../../../convert/components/loading';
import { useStore } from '../store';

const Loading = () => {
  const loading = useStore((state) => state.loading);
  const loadingProgress = useStore((state) => state.loadingProgress);

  if (!loading) return null;

  return <LoadingOverlay current={loadingProgress.current} total={loadingProgress.total} currentFileName={loadingProgress.currentFileName} />;
};

export default Loading;

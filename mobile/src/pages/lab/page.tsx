import { useTranslation } from 'react-i18next';
import PageShell from '../page-shell';
import Collage from './collage/main';

const LabPage = () => {
  const { t } = useTranslation();

  return (
    <PageShell title={t('lab', 'Laboratory')} description={t('lab.description', 'The experimental function may appear like the wind and disappear without a sound.')}>
      <Collage />
    </PageShell>
  );
};

export default LabPage;

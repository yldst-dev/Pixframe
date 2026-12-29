import { useTranslation } from 'react-i18next';
import PageShell from './page-shell';

const SPONSORS = [
  '자바시티',
  'doer',
  '행복한삐에로',
  'Conan',
  '탑뚜기',
  '문학톺아보기',
  '므암',
  'FEMMK',
  '잠실귀요밍',
  '장비그래퍼',
  'iPhone_',
  '깅깅깅',
  '아풀사',
  '이훈',
  '끄밍',
  '말샨',
  'Sierra206',
  '리드님',
  'xszkimx',
];

const SponsorsPage = () => {
  const { t } = useTranslation();

  return (
    <PageShell title={t('root.sponsors', 'Sponsors')}>
      <section className="space-y-4">
        <h2 className="text-sm font-semibold leading-5">
          {t('thank-you-for-your-support', 'Thank you for your support')}
          <span className="ml-2 font-normal tabular-nums text-muted-foreground">{SPONSORS.length}</span>
        </h2>
        <ul className="grid grid-cols-2 gap-x-6 border-t border-border">
          {SPONSORS.map((name) => (
            <li key={name} className="truncate border-b border-border py-3 text-[13px] leading-5">
              {name}
            </li>
          ))}
        </ul>
        <p className="text-[13px] leading-5 text-muted-foreground">
          {t(
            'root.sponsor-description',
            'We would like to introduce you to those who have supported us through a temporary sponsorship function from May 2024 to November 2024. The amount of money you gave us was used to extend the Apple developer account and purchase coffee to help us develop it. We sincerely thank you for your support.',
          )}
        </p>
      </section>
    </PageShell>
  );
};

export default SponsorsPage;

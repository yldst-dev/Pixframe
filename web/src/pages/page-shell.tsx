import React from 'react';
import { useTranslation } from 'react-i18next';
import { IoArrowBack } from 'react-icons/io5';
import { useLocation, useNavigate } from 'react-router-dom';

interface PageShellProps {
  title: string;
  description?: string;
  children: React.ReactNode;
}

const PageShell: React.FC<PageShellProps> = ({ title, description, children }) => {
  const { t } = useTranslation();
  const navigate = useNavigate();
  const location = useLocation();

  const handleBack = () => {
    if (location.key === 'default') {
      navigate('/app');
      return;
    }
    navigate(-1);
  };

  return (
    <div className="h-[100dvh] overflow-y-auto bg-background text-foreground">
      <header className="sticky top-0 z-10 border-b border-border bg-background pt-[env(safe-area-inset-top)]">
        <div className="mx-auto flex h-14 w-full max-w-2xl items-center pl-[max(1rem,env(safe-area-inset-left))] pr-[max(1rem,env(safe-area-inset-right))]">
          <button
            type="button"
            onClick={handleBack}
            className="-ml-3 inline-flex h-11 items-center gap-2 px-3 text-[13px] font-semibold leading-5 transition-colors duration-150 ease-out hover:bg-muted focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2 focus-visible:ring-offset-background"
          >
            <IoArrowBack size={18} aria-hidden="true" />
            {t('back', 'Back')}
          </button>
        </div>
      </header>
      <main className="mx-auto w-full max-w-2xl pb-[calc(env(safe-area-inset-bottom)_+_3rem)] pl-[max(1rem,env(safe-area-inset-left))] pr-[max(1rem,env(safe-area-inset-right))] pt-8">
        <h1 className="text-[20px] font-semibold leading-7">{title}</h1>
        {description && <p className="mt-1 text-[13px] leading-5 text-muted-foreground">{description}</p>}
        <div className="mt-8">{children}</div>
      </main>
    </div>
  );
};

export default PageShell;

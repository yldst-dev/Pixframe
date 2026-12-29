import React from 'react';
import { useTranslation } from 'react-i18next';
import { IoArrowBack } from 'react-icons/io5';
import { useLocation, useNavigate } from 'react-router-dom';
import Button from '../components/ui/button';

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
      navigate('/');
      return;
    }
    navigate(-1);
  };

  return (
    <div className="h-[100dvh] overflow-y-auto bg-background text-foreground">
      <header className="sticky top-0 z-10 border-b border-border bg-background pl-[env(safe-area-inset-left)] pr-[env(safe-area-inset-right)] pt-[env(safe-area-inset-top)]">
        <div className="mx-auto flex h-14 w-full max-w-2xl items-center px-2">
          <Button variant="ghost" size="lg" className="px-3" onClick={handleBack}>
            <IoArrowBack size={18} aria-hidden="true" />
            {t('back', 'Back')}
          </Button>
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

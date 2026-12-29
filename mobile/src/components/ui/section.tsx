import React, { useId } from 'react';

interface SectionProps {
  title: string;
  description?: string;
  count?: number;
  action?: React.ReactNode;
  children: React.ReactNode;
}

const Section: React.FC<SectionProps> = ({ title, description, count, action, children }) => {
  const titleId = useId();

  return (
    <section aria-labelledby={titleId} className="border-t border-border py-5 first:border-t-0 first:pt-0 last:pb-0">
      <div className="mb-4 flex min-h-11 items-center justify-between gap-3">
        <div className="min-w-0">
          <h3 id={titleId} className="text-[14px] leading-5 font-semibold text-foreground">
            {title}
            {count !== undefined && <span className="ml-2 font-normal tabular-nums text-muted-foreground">{count}</span>}
          </h3>
          {description && <p className="text-[12px] leading-4 text-muted-foreground">{description}</p>}
        </div>
        {action}
      </div>
      <div className="flex flex-col gap-4">{children}</div>
    </section>
  );
};

export default Section;

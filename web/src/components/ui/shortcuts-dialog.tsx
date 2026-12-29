import React from 'react';
import { useTranslation } from 'react-i18next';
import Dialog from './dialog';

interface ShortcutsDialogProps {
  isOpen: boolean;
  onClose: () => void;
}

const isApplePlatform = (): boolean => typeof navigator !== 'undefined' && /Mac|iPhone|iPad/i.test(navigator.platform);

const Key: React.FC<{ children: React.ReactNode }> = ({ children }) => (
  <kbd className="inline-flex h-6 min-w-6 items-center justify-center border border-border bg-muted px-1.5 text-xs font-semibold tabular-nums text-foreground">{children}</kbd>
);

const Keys: React.FC<{ keys: string[]; separator: string }> = ({ keys, separator }) => (
  <span className="flex items-center gap-1">
    {keys.map((key, index) => (
      <React.Fragment key={key}>
        {index > 0 && <span className="text-xs text-muted-foreground">{separator}</span>}
        <Key>{key}</Key>
      </React.Fragment>
    ))}
  </span>
);

const ShortcutsDialog: React.FC<ShortcutsDialogProps> = ({ isOpen, onClose }) => {
  const { t } = useTranslation();
  const modifierKey = isApplePlatform() ? 'Cmd' : 'Ctrl';
  const orLabel = t('shortcuts.or', 'or');

  const rows: { label: string; keys: string[] }[] = [
    { label: t('shortcuts.previous-photo', 'Previous photo'), keys: ['↑', '←'] },
    { label: t('shortcuts.next-photo', 'Next photo'), keys: ['↓', '→'] },
    { label: t('shortcuts.delete-photo', 'Delete selected photo'), keys: ['Delete', 'Backspace'] },
    { label: t('shortcuts.add-photos', 'Add photos'), keys: [`${modifierKey} + O`] },
    { label: t('shortcuts.paste-photos', 'Paste photos'), keys: [`${modifierKey} + V`] },
    { label: t('shortcuts.toggle-photos', 'Show or hide the photos panel'), keys: ['['] },
    { label: t('shortcuts.toggle-settings', 'Show or hide the settings panel'), keys: [']'] },
    { label: t('shortcuts.open-shortcuts', 'Show keyboard shortcuts'), keys: ['?'] },
    { label: t('shortcuts.close-dialog', 'Close a dialog'), keys: ['Esc'] },
  ];

  return (
    <Dialog isOpen={isOpen} onClose={onClose} title={t('shortcuts.title', 'Keyboard shortcuts')} className="max-w-lg" bodyClassName="p-0" closeOnBackdropClick>
      <dl className="divide-y divide-border">
        {rows.map((row) => (
          <div key={row.label} className="flex items-center justify-between gap-4 px-4 py-3">
            <dt className="text-[13px] leading-5 text-foreground">{row.label}</dt>
            <dd>
              <Keys keys={row.keys} separator={orLabel} />
            </dd>
          </div>
        ))}
      </dl>
    </Dialog>
  );
};

export default ShortcutsDialog;

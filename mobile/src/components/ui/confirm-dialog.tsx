import React, { useRef } from 'react';
import { useTranslation } from 'react-i18next';
import Button from './button';
import Dialog from './dialog';

interface ConfirmDialogProps {
  isOpen: boolean;
  title: string;
  message: string;
  confirmLabel: string;
  cancelLabel?: string;
  isDestructive?: boolean;
  onConfirm: () => void;
  onClose: () => void;
}

const ConfirmDialog: React.FC<ConfirmDialogProps> = ({ isOpen, title, message, confirmLabel, cancelLabel, isDestructive = false, onConfirm, onClose }) => {
  const { t } = useTranslation();
  const cancelRef = useRef<HTMLButtonElement>(null);

  return (
    <Dialog isOpen={isOpen} onClose={onClose} title={title} initialFocusRef={cancelRef} closeOnBackdropClick>
      <div className="flex flex-col gap-6">
        <p className="text-[13px] leading-5 text-muted-foreground">{message}</p>
        <div className="flex justify-end gap-2">
          <Button ref={cancelRef} variant="outline" onClick={onClose}>
            {cancelLabel ?? t('common.cancel', 'Cancel')}
          </Button>
          <Button variant={isDestructive ? 'danger' : 'primary'} onClick={onConfirm}>
            {confirmLabel}
          </Button>
        </div>
      </div>
    </Dialog>
  );
};

export default ConfirmDialog;

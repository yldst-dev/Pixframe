const DECIMAL_SEPARATOR = /\.|,/;

const isNegativeInput = (value: string): boolean => /^\s*-/.test(value);

const clampNumber = (value: number, min: number, max?: number): number => {
  const floored = Math.max(value, min);
  return max === undefined ? floored : Math.min(floored, max);
};

export const normalizeIntegerInput = (value: string): string => {
  const [integerPart = ''] = value.split(DECIMAL_SEPARATOR);
  const digits = integerPart.replace(/\D/g, '');
  if (!digits) return '';
  return digits.replace(/^0+(?=\d)/, '');
};

export const parseIntegerInput = (value: string, fallback: number, min = 0, max?: number): number => {
  const parsed = Number.parseInt(normalizeIntegerInput(value), 10);
  const signed = isNegativeInput(value) ? -parsed : parsed;
  return clampNumber(Number.isFinite(signed) ? signed : fallback, min, max);
};

export const normalizeDecimalInput = (value: string): string => {
  const [integerPart = '', ...fractionParts] = value.split(DECIMAL_SEPARATOR);
  const integerDigits = integerPart.replace(/\D/g, '').replace(/^0+(?=\d)/, '');

  if (fractionParts.length === 0) {
    return integerDigits;
  }

  return `${integerDigits || '0'}.${fractionParts.join('').replace(/\D/g, '')}`;
};

export const parseDecimalInput = (value: string, fallback: number, min = 0, max?: number): number => {
  const parsed = Number.parseFloat(normalizeDecimalInput(value));
  const signed = isNegativeInput(value) ? -parsed : parsed;
  return clampNumber(Number.isFinite(signed) ? signed : fallback, min, max);
};

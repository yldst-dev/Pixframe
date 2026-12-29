type StringOption = {
  type: 'string';
  default: string;
};

type NumberOption = {
  type: 'number';
  default: number;
};

type BooleanOption = {
  type: 'boolean';
  default: boolean;
};

type SelectOption = {
  type: 'select';
  default: string;
  options: string[];
};

type RangeSliderOption = {
  type: 'range-slider';
  default: number;
  min: number;
  max: number;
  step: number;
};

type ColorOption = {
  type: 'color';
  default: string;
};

type ThemeOption = (StringOption | NumberOption | BooleanOption | SelectOption | RangeSliderOption | ColorOption) & {
  id: string;
  description?: string;
};

type ThemeOptionInput = Map<string, string | number | boolean>;

export type { ThemeOption, ThemeOptionInput };

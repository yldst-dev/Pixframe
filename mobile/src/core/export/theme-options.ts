import { ThemeOption, ThemeOptionInput } from '../../pages/theme/types/theme-option';

export const resolveThemeOptions = (definitions: ThemeOption[], overrides: ThemeOptionInput): ThemeOptionInput => {
  const themeOptions: ThemeOptionInput = new Map();
  const definitionMap = new Map<string, ThemeOption>();

  definitions.forEach((option) => {
    themeOptions.set(option.id, option.default);
    definitionMap.set(option.id, option);
  });

  overrides.forEach((value, key) => {
    const definition = definitionMap.get(key);
    if (!definition) return;
    if (typeof value !== typeof definition.default) return;
    if (typeof value === 'number' && !Number.isFinite(value)) return;
    themeOptions.set(key, value);
  });

  return themeOptions;
};

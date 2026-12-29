import i18n from 'i18next';
import ko from './translations/ko.json';
import en from './translations/en.json';
import ja from './translations/ja.json';
import zh_CN from './translations/zh-CN.json';
import { initReactI18next } from 'react-i18next';
import LanguageDetector from 'i18next-browser-languagedetector';
import { SafeStorage } from '../utils/safe-storage';

const supportLanguages = ['en', 'ja', 'ko', 'zh-CN'];

export { supportLanguages };

const syncDocumentLanguage = (): void => {
  document.documentElement.lang = i18n.resolvedLanguage || i18n.language;
};

i18n.on('languageChanged', syncDocumentLanguage);

i18n
  .use(LanguageDetector)
  .use(initReactI18next)
  .init({
    fallbackLng: 'en',
    lng: SafeStorage.getItem('language', '') || undefined,
    supportedLngs: supportLanguages,
    interpolation: { escapeValue: false },
    debug: false,
    resources: {
      en: { translation: en },
      ja: { translation: ja },
      ko: { translation: ko },
      'zh-CN': { translation: zh_CN },
    },
  });

syncDocumentLanguage();

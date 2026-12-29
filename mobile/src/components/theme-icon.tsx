import React from 'react';

interface ThemeIconProps {
  name: string;
  size?: number;
  className?: string;
}

const renderThemeGlyph = (name: string): React.ReactNode => {
  switch (name) {
    case 'No frame':
      return (
        <>
          <rect x="2" y="2" width="16" height="16" />
          <path d="M2 14.25L6.75 9.5L10.75 13.5L13.75 10.5L18 14.75" />
          <circle cx="13.5" cy="6.25" r="1.25" fill="currentColor" stroke="none" />
        </>
      );

    case 'Just frame':
      return (
        <>
          <rect x="2" y="2" width="16" height="16" />
          <rect x="5.25" y="5.25" width="9.5" height="9.5" fill="currentColor" fillOpacity="0.2" />
        </>
      );

    case 'Simple':
      return (
        <>
          <rect x="2" y="1.75" width="16" height="16.5" />
          <rect x="4.5" y="4" width="11" height="7.25" fill="currentColor" fillOpacity="0.2" />
          <path d="M6.25 14H13.75" strokeWidth="1.75" />
          <path d="M8 16.25H12" strokeWidth="1.25" opacity="0.65" />
        </>
      );

    case 'Strap':
      return (
        <>
          <rect x="1.75" y="2" width="16.5" height="16" />
          <rect x="1.75" y="2" width="16.5" height="10.25" fill="currentColor" fillOpacity="0.16" />
          <path d="M3.5 15.1H7.25" strokeWidth="1.35" />
          <rect x="9" y="13.85" width="2.75" height="2.5" fill="currentColor" stroke="none" />
          <path d="M13.25 13.75V16.5" strokeWidth="1.1" />
          <path d="M14.75 15.1H16.75" strokeWidth="1.35" />
        </>
      );

    case 'One line':
      return (
        <>
          <rect x="2" y="1.75" width="16" height="16.5" />
          <rect x="4.25" y="3.75" width="11.5" height="9" fill="currentColor" fillOpacity="0.2" />
          <path d="M4.5 15.5H15.5" strokeWidth="1.5" />
        </>
      );

    case 'Two line':
      return (
        <>
          <rect x="2" y="1.75" width="16" height="16.5" />
          <rect x="4.25" y="3.5" width="11.5" height="7.75" fill="currentColor" fillOpacity="0.2" />
          <path d="M4.5 13.75H15.5" strokeWidth="1.4" />
          <path d="M6.25 16.25H13.75" strokeWidth="1.25" opacity="0.7" />
        </>
      );

    case 'Shot on one line':
      return (
        <>
          <rect x="1.75" y="2" width="16.5" height="16" />
          <rect x="1.75" y="2" width="16.5" height="10.75" fill="currentColor" fillOpacity="0.16" />
          <circle cx="4.25" cy="15.35" r="1.15" fill="currentColor" stroke="none" />
          <path d="M6.5 15.35H10" strokeWidth="1.5" />
          <path d="M12.75 15.35H16.5" strokeWidth="1.25" opacity="0.7" />
        </>
      );

    case 'Shot on two line':
      return (
        <>
          <rect x="2" y="1.75" width="16" height="16.5" />
          <rect x="3.75" y="3.75" width="12.5" height="7.5" fill="currentColor" fillOpacity="0.2" />
          <circle cx="5.75" cy="13.85" r="1.1" fill="currentColor" stroke="none" />
          <path d="M8 13.85H14.5" strokeWidth="1.5" />
          <path d="M6.25 16.25H13.75" strokeWidth="1.2" opacity="0.7" />
        </>
      );

    case 'Film':
      return (
        <>
          <rect x="1.75" y="2.5" width="16.5" height="15" />
          <path d="M5.5 2.5V17.5M14.5 2.5V17.5" strokeWidth="1.25" />
          <rect x="3" y="4.5" width="1.25" height="1.75" fill="currentColor" stroke="none" />
          <rect x="3" y="9.1" width="1.25" height="1.75" fill="currentColor" stroke="none" />
          <rect x="3" y="13.75" width="1.25" height="1.75" fill="currentColor" stroke="none" />
          <rect x="15.75" y="4.5" width="1.25" height="1.75" fill="currentColor" stroke="none" />
          <rect x="15.75" y="9.1" width="1.25" height="1.75" fill="currentColor" stroke="none" />
          <rect x="15.75" y="13.75" width="1.25" height="1.75" fill="currentColor" stroke="none" />
          <path d="M8.5 14.5H12.75" strokeWidth="1.4" />
        </>
      );

    case 'Monitor':
      return (
        <>
          <rect x="1.75" y="2" width="16.5" height="16" />
          <rect x="1.75" y="2" width="16.5" height="10.75" fill="currentColor" fillOpacity="0.16" />
          <path d="M3.5 15.35H5.5M7.35 15.35H9.35M11.15 15.35H13.15M14.75 15.35H16.5" strokeWidth="1.6" />
        </>
      );

    case 'Lightroom':
      return (
        <>
          <rect x="1.75" y="2" width="16.5" height="16" />
          <rect x="3.75" y="3.75" width="12.5" height="9" fill="currentColor" fillOpacity="0.2" />
          <path d="M3.5 15.5H6" strokeWidth="1.25" opacity="0.75" />
          <path d="M7.75 15.5H12.25" strokeWidth="1.75" />
          <path d="M14 15.5H16.5" strokeWidth="1.25" opacity="0.75" />
        </>
      );

    case 'Custom One Line':
      return (
        <>
          <rect x="2" y="2" width="16" height="16" fill="currentColor" fillOpacity="0.12" />
          <path d="M4.75 14.25H13" strokeWidth="1.6" />
          <path d="M15 12.25V16.25" strokeWidth="1.4" />
        </>
      );

    case 'Custom Two Line':
      return (
        <>
          <rect x="2" y="2" width="16" height="16" fill="currentColor" fillOpacity="0.12" />
          <path d="M4.75 11.75H15.25" strokeWidth="1.5" />
          <path d="M4.75 14.75H12.5" strokeWidth="1.5" />
          <path d="M14.75 13V16.5" strokeWidth="1.4" />
        </>
      );

    case 'Poster':
      return (
        <>
          <rect x="3" y="1.75" width="14" height="16.5" />
          <path d="M5.25 4.75H8.5" strokeWidth="1.15" opacity="0.65" />
          <path d="M5.25 7.5H13.5" strokeWidth="2" />
          <path d="M5.25 10.25H11" strokeWidth="2" />
          <path d="M5.25 14.25H10.5" strokeWidth="1.4" />
          <path d="M5.25 16.25H12.5" strokeWidth="1.1" opacity="0.65" />
        </>
      );

    case 'Tip':
      return (
        <>
          <rect x="2" y="1.75" width="16" height="16.5" />
          <path d="M8 4.75H12" strokeWidth="2" />
          <path d="M5.25 7.5H14.75" strokeWidth="1.4" />
          <path d="M6.25 12.75H13.75" strokeWidth="1.2" opacity="0.7" />
          <path d="M5.25 15.5H6.5M8.25 15.5H9.5M10.75 15.5H12M13.5 15.5H14.75" strokeWidth="1.5" />
        </>
      );

    case 'Cinema Scope':
      return (
        <>
          <rect x="1.75" y="2.75" width="16.5" height="14.5" />
          <rect x="1.75" y="2.75" width="16.5" height="3.5" fill="currentColor" stroke="none" />
          <rect x="1.75" y="13.75" width="16.5" height="3.5" fill="currentColor" stroke="none" />
        </>
      );

    default:
      return <rect x="2" y="2" width="16" height="16" />;
  }
};

const ThemeIcon: React.FC<ThemeIconProps> = ({ name, size = 16, className = '' }) => (
  <svg
    width={size}
    height={size}
    viewBox="0 0 20 20"
    fill="none"
    stroke="currentColor"
    strokeWidth="1.5"
    strokeLinecap="square"
    strokeLinejoin="miter"
    aria-hidden="true"
    className={`shrink-0 ${className}`}
  >
    {renderThemeGlyph(name)}
  </svg>
);

export default ThemeIcon;

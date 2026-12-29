const SHORT_MAKER_RULES: { match: RegExp; shortName: string }[] = [
  { match: /\bPENTAX\b/, shortName: 'PENTAX' },
  { match: /\bRICOH\b/, shortName: 'RICOH' },
  { match: /\bOM\s*(?:DIGITAL|SYSTEM)\b|\bOM$/, shortName: 'OM SYSTEM' },
  { match: /\bOLYMPUS\b/, shortName: 'OLYMPUS' },
  { match: /\bSONY\b/, shortName: 'SONY' },
  { match: /\bCANON\b/, shortName: 'CANON' },
  { match: /\bNIKON\b/, shortName: 'NIKON' },
  { match: /\bFUJI(?:FILM)?\b/, shortName: 'FUJIFILM' },
  { match: /\bLUMIX\b/, shortName: 'LUMIX' },
  { match: /\bPANASONIC\b/, shortName: 'PANASONIC' },
  { match: /\bSAMSUNG\b/, shortName: 'SAMSUNG' },
  { match: /\bSIGMA\b/, shortName: 'SIGMA' },
  { match: /\b(?:LEICA|LEITZ)\b/, shortName: 'LEICA' },
  { match: /\bHASSELBLAD\b/, shortName: 'HASSELBLAD' },
  { match: /\bPHASE\s*ONE\b/, shortName: 'PHASE ONE' },
  { match: /\bDJI\b/, shortName: 'DJI' },
  { match: /\bAPPLE\b/, shortName: 'APPLE' },
  { match: /\bGOLD\s*STAR\b/, shortName: 'GOLDSTAR' },
  { match: /\b(?:LG|LGE)\b/, shortName: 'LG' },
  { match: /\bEPSON\b/, shortName: 'EPSON' },
  { match: /\bMAMIYA\b/, shortName: 'MAMIYA' },
  { match: /\bCONTAX\b/, shortName: 'CONTAX' },
];

export function getShortMakerName(make: string): string {
  if (!make) return '';

  const upperMake = make.toUpperCase().trim();
  if (!upperMake) return '';

  const matched = SHORT_MAKER_RULES.find((rule) => rule.match.test(upperMake));
  if (matched) {
    return matched.shortName;
  }

  const firstWord = upperMake.split(/[\s,]+/)[0];
  return firstWord || upperMake;
}

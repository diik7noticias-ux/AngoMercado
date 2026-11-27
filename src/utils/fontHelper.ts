export type PostFont = 'sans' | 'serif' | 'mono';

export function parsePostDescription(description: string = "") {
  if (!description) return { font: 'sans' as PostFont, text: "" };
  const fontMatch = description.match(/\[font:(sans|serif|mono)\]$/);
  if (fontMatch) {
    const font = fontMatch[1] as PostFont;
    const cleanText = description.replace(/\[font:(sans|serif|mono)\]$/, "").trim();
    return { font, text: cleanText };
  }
  return { font: 'sans' as PostFont, text: description };
}

export function formatPostDescription(text: string, font: PostFont): string {
  return `${text.trim()} [font:${font}]`;
}

export function getFontClassName(font: PostFont): string {
  switch (font) {
    case 'serif':
      return 'font-serif italic';
    case 'mono':
      return 'font-mono tracking-tight';
    case 'sans':
    default:
      return 'font-sans';
  }
}

export function getFontDisplayName(font: PostFont): string {
  switch (font) {
    case 'serif':
      return 'Elegante (Serif)';
    case 'mono':
      return 'Retro (Mono)';
    case 'sans':
    default:
      return 'Padrão (Sans)';
  }
}

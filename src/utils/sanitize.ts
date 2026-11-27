import DOMPurify from 'dompurify';

export const sanitizeString = (input: string | undefined | null): string => {
  if (!input) return '';
  return DOMPurify.sanitize(input, { ALLOWED_TAGS: [], ALLOWED_ATTR: [] });
};

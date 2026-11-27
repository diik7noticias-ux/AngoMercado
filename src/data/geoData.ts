import { Country, Province, Municipality, Neighborhood, Category } from '../types';

export const COUNTRIES: Country[] = [
  { id: 'ao', name: 'Angola', code: 'AO' },
  { id: 'pt', name: 'Portugal', code: 'PT' },
  { id: 'br', name: 'Brasil', code: 'BR' },
  { id: 'mz', name: 'Moçambique', code: 'MZ' },
  { id: 'cv', name: 'Cabo Verde', code: 'CV' },
  { id: 'st', name: 'São Tomé e Príncipe', code: 'ST' },
  { id: 'gw', name: 'Guiné-Bissau', code: 'GW' },
  { id: 'gq', name: 'Guiné Equatorial', code: 'GQ' }
];

export const PROVINCES: Province[] = [
  // Angola
  { id: 'ao-luanda', countryId: 'ao', name: 'Luanda' },
  { id: 'ao-benguela', countryId: 'ao', name: 'Benguela' },
  { id: 'ao-huambo', countryId: 'ao', name: 'Huambo' },
  { id: 'ao-huila', countryId: 'ao', name: 'Huíla' },
  { id: 'ao-cabinda', countryId: 'ao', name: 'Cabinda' },
  { id: 'ao-kwanza-sul', countryId: 'ao', name: 'Cuanza Sul' },
  { id: 'ao-namibe', countryId: 'ao', name: 'Namibe' },
  { id: 'ao-moxico', countryId: 'ao', name: 'Moxico' },
  { id: 'ao-zanze', countryId: 'ao', name: 'Uíge' },
  // Portugal
  { id: 'pt-lisboa', countryId: 'pt', name: 'Lisboa' },
  { id: 'pt-porto', countryId: 'pt', name: 'Porto' },
  { id: 'pt-setubal', countryId: 'pt', name: 'Setúbal' },
  { id: 'pt-braga', countryId: 'pt', name: 'Braga' },
  { id: 'pt-faro', countryId: 'pt', name: 'Faro' },
  // Brasil
  { id: 'br-sp', countryId: 'br', name: 'São Paulo' },
  { id: 'br-rj', countryId: 'br', name: 'Rio de Janeiro' },
  { id: 'br-ba', countryId: 'br', name: 'Bahia' },
  { id: 'br-mg', countryId: 'br', name: 'Minas Gerais' },
  // Moçambique
  { id: 'mz-maputo', countryId: 'mz', name: 'Maputo' },
  { id: 'mz-sofala', countryId: 'mz', name: 'Sofala' },
  { id: 'mz-nampula', countryId: 'mz', name: 'Nampula' },
  // Cabo Verde
  { id: 'cv-santiago', countryId: 'cv', name: 'Santiago' },
  { id: 'cv-sao-vicente', countryId: 'cv', name: 'São Vicente' }
];

export const MUNICIPALITIES: Municipality[] = [
  // Luanda
  { id: 'ao-luanda-belas', provinceId: 'ao-luanda', name: 'Belas' },
  { id: 'ao-luanda-cazenga', provinceId: 'ao-luanda', name: 'Cazenga' },
  { id: 'ao-luanda-viana', provinceId: 'ao-luanda', name: 'Viana' },
  { id: 'ao-luanda-talatona', provinceId: 'ao-luanda', name: 'Talatona' },
  { id: 'ao-luanda-luanda', provinceId: 'ao-luanda', name: 'Luanda Central' },
  { id: 'ao-luanda-cacuaco', provinceId: 'ao-luanda', name: 'Cacuaco' },
  { id: 'ao-luanda-kilamba-kiaxi', provinceId: 'ao-luanda', name: 'Kilamba Kiaxi' },
  // Benguela
  { id: 'ao-benguela-benguela', provinceId: 'ao-benguela', name: 'Benguela' },
  { id: 'ao-benguela-lobito', provinceId: 'ao-benguela', name: 'Lobito' },
  // Lisboa
  { id: 'pt-lisboa-lisboa', provinceId: 'pt-lisboa', name: 'Lisboa' },
  { id: 'pt-lisboa-cascais', provinceId: 'pt-lisboa', name: 'Cascais' },
  { id: 'pt-lisboa-sintra', provinceId: 'pt-lisboa', name: 'Sintra' },
  // São Paulo
  { id: 'br-sp-sp', provinceId: 'br-sp', name: 'São Paulo Capital' },
  { id: 'br-sp-campinas', provinceId: 'br-sp', name: 'Campinas' },
  // Maputo
  { id: 'mz-maputo-maputo', provinceId: 'mz-maputo', name: 'Maputo Cidade' },
  { id: 'mz-maputo-matola', provinceId: 'mz-maputo', name: 'Matola' }
];

export const INITIAL_NEIGHBORHOODS: Neighborhood[] = [
  { id: 'n1', municipalityId: 'ao-luanda-talatona', name: 'Kilamba', count: 42 },
  { id: 'n2', municipalityId: 'ao-luanda-talatona', name: 'Patriota', count: 28 },
  { id: 'n3', municipalityId: 'ao-luanda-viana', name: 'Zango 1', count: 35 },
  { id: 'n4', municipalityId: 'ao-luanda-viana', name: 'Zango 0', count: 19 },
  { id: 'n5', municipalityId: 'ao-luanda-belas', name: 'Kilamba Central', count: 50 },
  { id: 'n6', municipalityId: 'ao-luanda-cazenga', name: 'Kalawenda', count: 15 },
  { id: 'n7', municipalityId: 'ao-luanda-luanda', name: 'Maianga', count: 31 },
  { id: 'n8', municipalityId: 'ao-luanda-luanda', name: 'Alvalade', count: 22 },
  { id: 'n9', municipalityId: 'pt-lisboa-lisboa', name: 'Alfama', count: 18 },
  { id: 'n10', municipalityId: 'pt-lisboa-cascais', name: 'Estoril', count: 12 },
  { id: 'n11', municipalityId: 'br-sp-sp', name: 'Pinheiros', count: 24 }
];

export const CATEGORIES: Category[] = [
  { id: 'cat-1', name: 'Eletrónicos' },
  { id: 'cat-2', name: 'Imóveis' },
  { id: 'cat-3', name: 'Veículos' },
  { id: 'cat-4', name: 'Móveis' },
  { id: 'cat-5', name: 'Roupas' },
  { id: 'cat-6', name: 'Animais' },
  { id: 'cat-7', name: 'Outros' }
];

export const CATEGORY_KEYWORDS: { keyword: string; weight: number; categoryId: string }[] = [
  // Eletrónicos
  { keyword: 'telefone', weight: 10, categoryId: 'cat-1' },
  { keyword: 'celular', weight: 10, categoryId: 'cat-1' },
  { keyword: 'iphone', weight: 12, categoryId: 'cat-1' },
  { keyword: 'samsung', weight: 10, categoryId: 'cat-1' },
  { keyword: 'computador', weight: 10, categoryId: 'cat-1' },
  { keyword: 'laptop', weight: 10, categoryId: 'cat-1' },
  { keyword: 'tv', weight: 8, categoryId: 'cat-1' },
  { keyword: 'televisao', weight: 8, categoryId: 'cat-1' },
  { keyword: 'fones', weight: 8, categoryId: 'cat-1' },
  { keyword: 'tablet', weight: 10, categoryId: 'cat-1' },
  // Imóveis
  { keyword: 'casa', weight: 12, categoryId: 'cat-2' },
  { keyword: 'apartamento', weight: 12, categoryId: 'cat-2' },
  { keyword: 'quarto', weight: 8, categoryId: 'cat-2' },
  { keyword: 'terreno', weight: 12, categoryId: 'cat-2' },
  { keyword: 'aluguer', weight: 10, categoryId: 'cat-2' },
  { keyword: 'aluga-se', weight: 10, categoryId: 'cat-2' },
  { keyword: 'venda de casa', weight: 15, categoryId: 'cat-2' },
  // Veículos
  { keyword: 'carro', weight: 12, categoryId: 'cat-3' },
  { keyword: 'viatura', weight: 12, categoryId: 'cat-3' },
  { keyword: 'moto', weight: 10, categoryId: 'cat-3' },
  { keyword: 'motorizada', weight: 10, categoryId: 'cat-3' },
  { keyword: 'toyota', weight: 12, categoryId: 'cat-3' },
  { keyword: 'hyundai', weight: 10, categoryId: 'cat-3' },
  { keyword: 'pneu', weight: 8, categoryId: 'cat-3' },
  // Móveis
  { keyword: 'sofa', weight: 10, categoryId: 'cat-4' },
  { keyword: 'mesa', weight: 8, categoryId: 'cat-4' },
  { keyword: 'cama', weight: 10, categoryId: 'cat-4' },
  { keyword: 'armario', weight: 10, categoryId: 'cat-4' },
  { keyword: 'cadeira', weight: 8, categoryId: 'cat-4' },
  // Roupas
  { keyword: 'sapato', weight: 10, categoryId: 'cat-5' },
  { keyword: 'tenis', weight: 10, categoryId: 'cat-5' },
  { keyword: 'vestido', weight: 10, categoryId: 'cat-5' },
  { keyword: 'camisa', weight: 8, categoryId: 'cat-5' },
  { keyword: 'calca', weight: 8, categoryId: 'cat-5' },
  // Animais
  { keyword: 'cao', weight: 10, categoryId: 'cat-6' },
  { keyword: 'cachorro', weight: 10, categoryId: 'cat-6' },
  { keyword: 'gato', weight: 10, categoryId: 'cat-6' },
  { keyword: 'filhote', weight: 8, categoryId: 'cat-6' },
  { keyword: 'passaro', weight: 8, categoryId: 'cat-6' }
];

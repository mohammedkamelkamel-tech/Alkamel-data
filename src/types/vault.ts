export type DeviceCategory =
  | 'MikroTik'
  | 'Ubiquiti'
  | 'Router'
  | 'FTP'
  | 'Website'
  | 'Other';

export type VaultFilter =
  | 'ALL'
  | 'FAVORITES'
  | 'MikroTik'
  | 'Ubiquiti'
  | 'Router'
  | 'Website'
  | 'FTP_OTHER';

export interface CredentialItem {
  id: string;
  label: string;
  username: string;
  password: string;
}

export interface DeviceItem {
  id: string;
  title: string;
  url: string;
  category: DeviceCategory;
  notes: string;
  isFavorite: boolean;
  createdAt: number;
  updatedAt: number;
  credentials: CredentialItem[];
}

export interface ImportedAccount {
  label: string;
  username: string;
  password: string;
  isDuplicateInVault?: boolean;
}

export interface ImportedDeviceGroup {
  groupId: string;
  title: string;
  url: string;
  category: DeviceCategory;
  notes: string;
  accounts: ImportedAccount[];
  isExistingDevice?: boolean;
  csvDuplicatesSkipped?: number;
  selected: boolean;
}

export const ALL_CATEGORIES: DeviceCategory[] = [
  'MikroTik',
  'Ubiquiti',
  'Router',
  'FTP',
  'Website',
  'Other',
];

export const CATEGORY_LABELS: Record<DeviceCategory, string> = {
  MikroTik: 'مايكروتك',
  Ubiquiti: 'يوبيكويتي',
  Router: 'راوتر',
  FTP: 'FTP',
  Website: 'موقع ويب',
  Other: 'أخرى',
};

export const FILTER_TABS: Array<{ id: VaultFilter; label: string }> = [
  { id: 'ALL', label: 'الكل' },
  { id: 'FAVORITES', label: 'المفضلة' },
  { id: 'MikroTik', label: 'MikroTik' },
  { id: 'Ubiquiti', label: 'Ubiquiti' },
  { id: 'Router', label: 'راوتر' },
  { id: 'Website', label: 'مواقع ويب' },
  { id: 'FTP_OTHER', label: 'FTP / أخرى' },
];

export function formatAccountCountArabic(count: number): string {
  if (count === 0) return 'لا توجد حسابات';
  if (count === 1) return 'حساب واحد';
  if (count === 2) return 'حسابان';
  if (count >= 3 && count <= 10) return `${count} حسابات`;
  return `${count} حساب`;
}

export function ensureUrlScheme(rawUrl: string): string {
  const trimmed = rawUrl.trim();
  if (!trimmed) return '';
  const lower = trimmed.toLowerCase();
  const hasScheme =
    lower.startsWith('http://') ||
    lower.startsWith('https://') ||
    lower.startsWith('ftp://') ||
    lower.startsWith('ftps://') ||
    lower.startsWith('sftp://') ||
    lower.startsWith('ssh://');
  return hasScheme ? trimmed : `http://${trimmed}`;
}

export function normalizeUrlKey(rawUrl: string): string {
  const trimmed = rawUrl.trim();
  if (!trimmed) return '';
  try {
    const u = new URL(ensureUrlScheme(trimmed));
    const scheme = u.protocol.replace(':', '').toLowerCase();
    const host = u.hostname.toLowerCase().replace(/^www\./, '');
    const port =
      u.port &&
      !(scheme === 'http' && u.port === '80') &&
      !(scheme === 'https' && u.port === '443')
        ? `:${u.port}`
        : '';
    return `${scheme}://${host}${port}`;
  } catch {
    return trimmed.toLowerCase().replace(/\/+$/, '');
  }
}

export function extractHostDisplay(rawUrl: string): string {
  const trimmed = rawUrl.trim();
  if (!trimmed) return 'جهاز شبكة';
  try {
    const u = new URL(ensureUrlScheme(trimmed));
    return u.port ? `${u.hostname}:${u.port}` : u.hostname;
  } catch {
    return trimmed.replace(/^[a-z]+:\/\//i, '').split('/')[0] || trimmed;
  }
}

export function detectDeviceCategory(
  url: string,
  name = '',
  usernames: string[] = []
): DeviceCategory {
  const lowerUrl = url.trim().toLowerCase();
  const lowerName = name.trim().toLowerCase();
  const lowerUsers = usernames.map((u) => u.trim().toLowerCase());

  if (
    lowerUrl.startsWith('ftp://') ||
    lowerUrl.startsWith('ftps://') ||
    lowerUrl.startsWith('sftp://') ||
    lowerName.includes('ftp')
  ) {
    return 'FTP';
  }

  if (
    lowerUrl.includes('mynetname.net') ||
    lowerUrl.includes(':808') ||
    lowerUrl.includes(':8080') ||
    lowerUrl.includes(':82') ||
    lowerUrl.includes(':8291') ||
    lowerName.includes('mikrotik') ||
    lowerName.includes('مايكروتك') ||
    lowerName.includes('ميكروتك') ||
    lowerName.includes('winbox') ||
    lowerName.includes('دمج') ||
    lowerUsers.includes('sadmin')
  ) {
    return 'MikroTik';
  }

  if (
    lowerName.includes('ubiquiti') ||
    lowerName.includes('ubnt') ||
    lowerName.includes('nano') ||
    lowerName.includes('نانو') ||
    lowerName.includes('برج') ||
    lowerName.includes('airos') ||
    lowerName.includes('unifi') ||
    lowerName.includes('litebeam') ||
    lowerName.includes('powerbeam') ||
    lowerName.includes('rocket') ||
    lowerUsers.includes('ubnt')
  ) {
    return 'Ubiquiti';
  }

  const privateIpRegex = /(^|\/\/)(192\.168\.|10\.|172\.(1[6-9]|2\d|3[01])\.)/;
  if (privateIpRegex.test(lowerUrl)) {
    if (
      lowerUrl.includes('192.168.') &&
      (lowerName.includes('sector') ||
        lowerName.includes('ap') ||
        lowerName.includes('station'))
    ) {
      return 'Ubiquiti';
    }
    return 'Router';
  }

  if (/(^|\/\/)(\d{1,3}\.){3}\d{1,3}(:\d+)?(\/|$)/.test(lowerUrl)) {
    return 'Router';
  }

  if (
    lowerUrl.startsWith('http://') ||
    lowerUrl.startsWith('https://') ||
    lowerUrl.includes('.')
  ) {
    return 'Website';
  }

  return 'Other';
}

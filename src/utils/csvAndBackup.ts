import {
  ALL_CATEGORIES,
  detectDeviceCategory,
  DeviceCategory,
  DeviceItem,
  extractHostDisplay,
  ImportedDeviceGroup,
  normalizeUrlKey,
} from '../types/vault';

function makeId(): string {
  if (typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function') {
    return crypto.randomUUID();
  }
  return `${Date.now()}-${Math.random().toString(36).slice(2, 10)}`;
}

function parseRfc4180Csv(content: string): string[][] {
  const rows: string[][] = [];
  let currentRow: string[] = [];
  let field = '';
  let inQuotes = false;

  for (let i = 0; i < content.length; i++) {
    const ch = content[i];
    if (inQuotes) {
      if (ch === '"') {
        if (i + 1 < content.length && content[i + 1] === '"') {
          field += '"';
          i++;
        } else {
          inQuotes = false;
        }
      } else {
        field += ch;
      }
    } else {
      if (ch === '"') {
        inQuotes = true;
      } else if (ch === ',') {
        currentRow.push(field);
        field = '';
      } else if (ch === '\r' || ch === '\n') {
        if (ch === '\r' && i + 1 < content.length && content[i + 1] === '\n') {
          i++;
        }
        currentRow.push(field);
        field = '';
        if (currentRow.some((cell) => cell.trim() !== '')) {
          rows.push(currentRow);
        }
        currentRow = [];
      } else {
        field += ch;
      }
    }
  }

  if (field.length > 0 || currentRow.length > 0) {
    currentRow.push(field);
    if (currentRow.some((cell) => cell.trim() !== '')) {
      rows.push(currentRow);
    }
  }

  return rows;
}

function buildAccountLabel(username: string, index: number): string {
  const lower = username.trim().toLowerCase();
  if (['admin', 'administrator', 'root', 'sadmin'].includes(lower)) {
    return 'حساب الإدارة';
  }
  if (lower === 'ubnt') return 'حساب Ubiquiti';
  if (['user', 'guest', 'viewer'].includes(lower)) return 'حساب مراقبة';
  return index === 1 ? 'الحساب الرئيسي' : `حساب #${index}`;
}

export function buildAccountDedupKey(username: string, password: string): string {
  const normalizedUser = username.trim().toLowerCase();
  return normalizedUser ? `u:${normalizedUser}` : `p:${password}`;
}

export function parseChromePasswordsCsv(csvText: string): ImportedDeviceGroup[] {
  const cleaned = csvText.replace(/^\uFEFF/, '');
  const rows = parseRfc4180Csv(cleaned);
  if (rows.length < 2) return [];

  const header = rows[0].map((c) => c.trim().toLowerCase());
  const nameIdx = header.findIndex((h) => h === 'name' || h === 'title');
  const urlIdx = header.findIndex((h) =>
    ['url', 'origin', 'website', 'login_uri'].includes(h)
  );
  const userIdx = header.findIndex((h) =>
    ['username', 'user', 'login_username'].includes(h)
  );
  const passIdx = header.findIndex((h) =>
    ['password', 'pass', 'login_password'].includes(h)
  );
  const noteIdx = header.findIndex((h) => h === 'note' || h === 'notes');

  if (urlIdx === -1 || userIdx === -1 || passIdx === -1) {
    return [];
  }

  const grouped = new Map<
    string,
    {
      title: string;
      url: string;
      notes: string[];
      accounts: Array<{ label: string; username: string; password: string }>;
      seenUserKeys: Set<string>;
      csvDuplicatesSkipped: number;
    }
  >();

  for (let i = 1; i < rows.length; i++) {
    const row = rows[i];
    const rawUrl = (row[urlIdx] ?? '').trim();
    const username = (row[userIdx] ?? '').trim();
    const password = row[passIdx] ?? '';
    const rawName = nameIdx >= 0 ? (row[nameIdx] ?? '').trim() : '';
    const rawNote = noteIdx >= 0 ? (row[noteIdx] ?? '').trim() : '';

    if (!rawUrl && !rawName) continue;
    if (!username && !password) continue;

    const effectiveUrl = (rawUrl || rawName).replace(/\/+$/, '');
    const key = normalizeUrlKey(effectiveUrl) || effectiveUrl.toLowerCase();
    const userKey = buildAccountDedupKey(username, password);

    const existing = grouped.get(key);
    if (!existing) {
      const host = extractHostDisplay(effectiveUrl);
      const title =
        !rawName || rawName.toLowerCase() === effectiveUrl.toLowerCase()
          ? host
          : rawName;
      grouped.set(key, {
        title,
        url: effectiveUrl,
        notes: rawNote ? [rawNote] : [],
        accounts: [
          {
            label: buildAccountLabel(username, 1),
            username,
            password,
          },
        ],
        seenUserKeys: new Set([userKey]),
        csvDuplicatesSkipped: 0,
      });
    } else {
      if (rawNote && !existing.notes.includes(rawNote)) {
        existing.notes.push(rawNote);
      }
      if (!existing.seenUserKeys.has(userKey)) {
        existing.seenUserKeys.add(userKey);
        existing.accounts.push({
          label: buildAccountLabel(username, existing.accounts.length + 1),
          username,
          password,
        });
      } else {
        existing.csvDuplicatesSkipped += 1;
      }
    }
  }

  return Array.from(grouped.values()).map((g) => ({
    groupId: makeId(),
    title: g.title,
    url: g.url,
    category: detectDeviceCategory(
      g.url,
      g.title,
      g.accounts.map((a) => a.username)
    ),
    notes: g.notes.join(' | '),
    accounts: g.accounts,
    isExistingDevice: false,
    csvDuplicatesSkipped: g.csvDuplicatesSkipped,
    selected: true,
  }));
}

export function annotateCsvGroupsAgainstVault(
  groups: ImportedDeviceGroup[],
  existingDevices: DeviceItem[]
): ImportedDeviceGroup[] {
  const existingByUrl = new Map<string, DeviceItem>();
  existingDevices.forEach((d) => existingByUrl.set(normalizeUrlKey(d.url), d));

  return groups.map((group) => {
    const existing = existingByUrl.get(normalizeUrlKey(group.url));
    if (!existing) {
      return {
        ...group,
        isExistingDevice: false,
        selected: group.accounts.length > 0,
      };
    }
    const existingKeys = new Set(
      existing.credentials.map((c) => buildAccountDedupKey(c.username, c.password))
    );
    const annotatedAccounts = group.accounts.map((acc) => ({
      ...acc,
      isDuplicateInVault: existingKeys.has(
        buildAccountDedupKey(acc.username, acc.password)
      ),
    }));
    const hasNewAccounts = annotatedAccounts.some((a) => !a.isDuplicateInVault);
    return {
      ...group,
      title: existing.title,
      category: existing.category,
      accounts: annotatedAccounts,
      isExistingDevice: true,
      selected: hasNewAccounts,
    };
  });
}

export function serializeVaultToJson(devices: DeviceItem[]): string {
  return JSON.stringify(
    {
      app: 'com.alkamel.networkvault',
      version: 1,
      exportedAt: Date.now(),
      devices: devices.map((d) => ({
        title: d.title,
        url: d.url,
        category: d.category,
        notes: d.notes,
        isFavorite: d.isFavorite,
        createdAt: d.createdAt,
        updatedAt: d.updatedAt,
        credentials: d.credentials.map((c) => ({
          label: c.label,
          username: c.username,
          password: c.password,
        })),
      })),
    },
    null,
    2
  );
}

export function parseVaultJsonBackup(jsonText: string): DeviceItem[] {
  const parsed = JSON.parse(jsonText);
  if (!parsed || !Array.isArray(parsed.devices)) {
    throw new Error('صيغة ملف النسخة الاحتياطية غير صالحة');
  }
  const now = Date.now();
  return parsed.devices.map((raw: Record<string, unknown>) => {
    const rawCat = String(raw.category ?? 'Other');
    const category: DeviceCategory = ALL_CATEGORIES.includes(rawCat as DeviceCategory)
      ? (rawCat as DeviceCategory)
      : 'Other';
    const rawCreds = Array.isArray(raw.credentials) ? raw.credentials : [];
    return {
      id: makeId(),
      title: String(raw.title ?? '').trim() || 'جهاز شبكة',
      url: String(raw.url ?? '').trim(),
      category,
      notes: String(raw.notes ?? ''),
      isFavorite: Boolean(raw.isFavorite),
      createdAt: typeof raw.createdAt === 'number' ? raw.createdAt : now,
      updatedAt: typeof raw.updatedAt === 'number' ? raw.updatedAt : now,
      credentials: rawCreds.map((c: Record<string, unknown>) => ({
        id: makeId(),
        label: String(c.label ?? ''),
        username: String(c.username ?? ''),
        password: String(c.password ?? ''),
      })),
    };
  });
}

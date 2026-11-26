import React, { useEffect, useMemo, useState } from 'react';
import {
  Code2,
  ExternalLink,
  FolderKanban,
  Globe,
  HardDrive,
  Lock,
  Menu,
  Moon,
  Plus,
  RadioTower,
  Router,
  Search,
  Server,
  Settings,
  Shield,
  Star,
  Sun,
  Upload,
  Wifi,
  X,
} from 'lucide-react';
import {
  CATEGORY_LABELS,
  CredentialItem,
  DeviceCategory,
  DeviceItem,
  ensureUrlScheme,
  FILTER_TABS,
  formatAccountCountArabic,
  ImportedDeviceGroup,
  normalizeUrlKey,
  VaultFilter,
} from './types/vault';
import { DeviceModal } from './components/DeviceModal';
import { DeviceDetailDrawer } from './components/DeviceDetailDrawer';
import { CsvImportView } from './components/CsvImportView';
import { AndroidProjectView } from './components/AndroidProjectView';
import { SettingsView } from './components/SettingsView';
import { PinLockScreen } from './components/PinLockScreen';
import { buildAccountDedupKey } from './utils/csvAndBackup';

type ActiveSection = 'vault' | 'csv' | 'android' | 'settings';

const STORAGE_KEY_DEVICES = 'alkamel_network_vault_devices_v1';
const STORAGE_KEY_THEME = 'alkamel_network_vault_dark_v1';
const STORAGE_KEY_PIN = 'alkamel_network_vault_pin_v1';
const STORAGE_KEY_LOCK = 'alkamel_network_vault_lock_v1';

function makeId(): string {
  return typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function'
    ? crypto.randomUUID()
    : `${Date.now()}-${Math.random().toString(36).slice(2, 9)}`;
}

function renderCategoryIcon(category: DeviceCategory) {
  switch (category) {
    case 'MikroTik':
      return <Router className="h-5 w-5 text-sky-400" />;
    case 'Ubiquiti':
      return <RadioTower className="h-5 w-5 text-cyan-400" />;
    case 'Router':
      return <Wifi className="h-5 w-5 text-emerald-400" />;
    case 'FTP':
      return <HardDrive className="h-5 w-5 text-amber-400" />;
    case 'Website':
      return <Globe className="h-5 w-5 text-indigo-400" />;
    default:
      return <Server className="h-5 w-5 text-teal-400" />;
  }
}

export default function App() {
  const [devices, setDevices] = useState<DeviceItem[]>(() => {
    try {
      const raw = localStorage.getItem(STORAGE_KEY_DEVICES);
      return raw ? (JSON.parse(raw) as DeviceItem[]) : [];
    } catch {
      return [];
    }
  });

  const [isDarkMode, setIsDarkMode] = useState<boolean>(() => {
    const saved = localStorage.getItem(STORAGE_KEY_THEME);
    return saved === null ? true : saved === 'true';
  });

  const [savedPin, setSavedPin] = useState<string>(
    () => localStorage.getItem(STORAGE_KEY_PIN) ?? ''
  );

  const [isLockEnabled, setIsLockEnabled] = useState<boolean>(() => {
    const enabled = localStorage.getItem(STORAGE_KEY_LOCK) === 'true';
    const hasPin = Boolean(localStorage.getItem(STORAGE_KEY_PIN));
    return enabled && hasPin;
  });

  const [isUnlocked, setIsUnlocked] = useState<boolean>(() => {
    const enabled = localStorage.getItem(STORAGE_KEY_LOCK) === 'true';
    const hasPin = Boolean(localStorage.getItem(STORAGE_KEY_PIN));
    return !(enabled && hasPin);
  });

  const [activeSection, setActiveSection] = useState<ActiveSection>('vault');
  const [mobileMenuOpen, setMobileMenuOpen] = useState(false);
  const [searchQuery, setSearchQuery] = useState('');
  const [selectedFilter, setSelectedFilter] = useState<VaultFilter>('ALL');
  const [selectedDeviceId, setSelectedDeviceId] = useState<string | null>(null);
  const [modalDevice, setModalDevice] = useState<DeviceItem | null>(null);
  const [showDeviceModal, setShowDeviceModal] = useState(false);
  const [toast, setToast] = useState<string | null>(null);

  useEffect(() => {
    localStorage.setItem(STORAGE_KEY_DEVICES, JSON.stringify(devices));
  }, [devices]);

  useEffect(() => {
    localStorage.setItem(STORAGE_KEY_THEME, String(isDarkMode));
    document.documentElement.classList.toggle('dark', isDarkMode);
  }, [isDarkMode]);

  const notify = (msg: string) => {
    setToast(msg);
    window.clearTimeout((window as unknown as { __alkamelToast?: number }).__alkamelToast);
    (window as unknown as { __alkamelToast?: number }).__alkamelToast = window.setTimeout(
      () => setToast(null),
      2600
    );
  };

  const handleCopy = async (value: string, label: string) => {
    try {
      await navigator.clipboard.writeText(value);
      notify(`تم نسخ ${label}`);
    } catch {
      notify('تعذر النسخ إلى الحافظة');
    }
  };

  const filteredDevices = useMemo(() => {
    const q = searchQuery.trim().toLowerCase();
    return [...devices]
      .sort((a, b) => {
        if (a.isFavorite !== b.isFavorite) return a.isFavorite ? -1 : 1;
        return b.updatedAt - a.updatedAt;
      })
      .filter((d) => {
        const matchesFilter =
          selectedFilter === 'ALL'
            ? true
            : selectedFilter === 'FAVORITES'
            ? d.isFavorite
            : selectedFilter === 'FTP_OTHER'
            ? d.category === 'FTP' || d.category === 'Other'
            : d.category === selectedFilter;
        if (!matchesFilter) return false;
        if (!q) return true;
        return (
          d.title.toLowerCase().includes(q) ||
          d.url.toLowerCase().includes(q) ||
          d.notes.toLowerCase().includes(q) ||
          d.credentials.some(
            (c) =>
              c.username.toLowerCase().includes(q) ||
              c.label.toLowerCase().includes(q)
          )
        );
      });
  }, [devices, searchQuery, selectedFilter]);

  const activeDetailDevice = useMemo(
    () => devices.find((d) => d.id === selectedDeviceId) ?? null,
    [devices, selectedDeviceId]
  );

  const handleSaveDevice = (saved: DeviceItem) => {
    setDevices((prev) => {
      const exists = prev.some((d) => d.id === saved.id);
      return exists
        ? prev.map((d) => (d.id === saved.id ? saved : d))
        : [saved, ...prev];
    });
    setShowDeviceModal(false);
    setModalDevice(null);
    notify('تم حفظ بيانات الجهاز والحسابات');
  };

  const handleToggleFavorite = (id: string) => {
    setDevices((prev) =>
      prev.map((d) =>
        d.id === id
          ? { ...d, isFavorite: !d.isFavorite, updatedAt: Date.now() }
          : d
      )
    );
  };

  const handleDeleteDevice = (id: string) => {
    setDevices((prev) => prev.filter((d) => d.id !== id));
    setSelectedDeviceId(null);
    notify('تم حذف الجهاز وجميع حساباته');
  };

  const handleAddCredential = (
    deviceId: string,
    cred: Omit<CredentialItem, 'id'>
  ) => {
    setDevices((prev) =>
      prev.map((d) =>
        d.id === deviceId
          ? {
              ...d,
              updatedAt: Date.now(),
              credentials: [...d.credentials, { ...cred, id: makeId() }],
            }
          : d
      )
    );
    notify('تمت إضافة الحساب بنجاح');
  };

  const handleUpdateCredential = (deviceId: string, updated: CredentialItem) => {
    setDevices((prev) =>
      prev.map((d) =>
        d.id === deviceId
          ? {
              ...d,
              updatedAt: Date.now(),
              credentials: d.credentials.map((c) =>
                c.id === updated.id ? updated : c
              ),
            }
          : d
      )
    );
    notify('تم تحديث بيانات الحساب');
  };

  const handleDeleteCredential = (deviceId: string, credId: string) => {
    setDevices((prev) =>
      prev.map((d) =>
        d.id === deviceId
          ? {
              ...d,
              updatedAt: Date.now(),
              credentials: d.credentials.filter((c) => c.id !== credId),
            }
          : d
      )
    );
    notify('تم حذف الحساب');
  };

  const handleCsvImportConfirm = (groups: ImportedDeviceGroup[]) => {
    const now = Date.now();
    let addedDevices = 0;
    let addedAccounts = 0;
    let skippedDuplicates = 0;

    const next = [...devices];
    const byUrlKey = new Map<string, number>();
    next.forEach((d, idx) => byUrlKey.set(normalizeUrlKey(d.url), idx));

    for (const group of groups) {
      skippedDuplicates += group.csvDuplicatesSkipped ?? 0;
      const cleanedUrl = group.url.trim().replace(/\/+$/, '');
      const key = normalizeUrlKey(cleanedUrl);
      const existingIdx = byUrlKey.get(key);

      if (existingIdx !== undefined) {
        const target = next[existingIdx];
        const existingUserKeys = new Set(
          target.credentials.map((c) => buildAccountDedupKey(c.username, c.password))
        );
        const toAdd: CredentialItem[] = [];
        for (const acc of group.accounts) {
          const uk = buildAccountDedupKey(acc.username, acc.password);
          if (existingUserKeys.has(uk)) {
            skippedDuplicates += 1;
          } else {
            existingUserKeys.add(uk);
            toAdd.push({
              id: makeId(),
              label: acc.label,
              username: acc.username,
              password: acc.password,
            });
          }
        }
        if (toAdd.length > 0) {
          next[existingIdx] = {
            ...target,
            title: group.title.trim() || target.title,
            category: group.category,
            updatedAt: now,
            credentials: [...target.credentials, ...toAdd],
          };
          addedAccounts += toAdd.length;
        }
      } else {
        const seenUserKeys = new Set<string>();
        const uniqueCreds: CredentialItem[] = [];
        for (const acc of group.accounts) {
          const uk = buildAccountDedupKey(acc.username, acc.password);
          if (seenUserKeys.has(uk)) {
            skippedDuplicates += 1;
          } else {
            seenUserKeys.add(uk);
            uniqueCreds.push({
              id: makeId(),
              label: acc.label,
              username: acc.username,
              password: acc.password,
            });
          }
        }
        if (uniqueCreds.length > 0) {
          const newDevice: DeviceItem = {
            id: makeId(),
            title: group.title.trim() || cleanedUrl,
            url: cleanedUrl,
            category: group.category,
            notes: group.notes,
            isFavorite: false,
            createdAt: now,
            updatedAt: now,
            credentials: uniqueCreds,
          };
          byUrlKey.set(key, next.length);
          next.push(newDevice);
          addedDevices += 1;
          addedAccounts += uniqueCreds.length;
        }
      }
    }

    setDevices(next);
    setActiveSection('vault');
    const summaryText =
      skippedDuplicates > 0
        ? `تمت إضافة ${addedDevices} جهاز جديد و ${addedAccounts} حساب بنجاح (تم تجاوز ${skippedDuplicates} حساب مكرر)`
        : `تمت إضافة ${addedDevices} جهاز جديد و ${addedAccounts} حساب بنجاح`;
    notify(summaryText);
  };

  const handleSavePin = (pin: string) => {
    localStorage.setItem(STORAGE_KEY_PIN, pin);
    localStorage.setItem(STORAGE_KEY_LOCK, 'true');
    setSavedPin(pin);
    setIsLockEnabled(true);
    setIsUnlocked(true);
    notify('تم حفظ رمز PIN وتفعيل القفل');
  };

  const handleToggleLock = (enabled: boolean) => {
    localStorage.setItem(STORAGE_KEY_LOCK, String(enabled));
    setIsLockEnabled(enabled);
    if (!enabled) setIsUnlocked(true);
    notify(enabled ? 'تم تفعيل قفل الخزنة' : 'تم إيقاف قفل الخزنة');
  };

  if (isLockEnabled && !isUnlocked) {
    return (
      <PinLockScreen
        onVerifyPin={(pin) => {
          if (pin === savedPin) {
            setIsUnlocked(true);
            return true;
          }
          return false;
        }}
      />
    );
  }

  const navItems: Array<{
    id: ActiveSection;
    label: string;
    icon: React.ReactNode;
  }> = [
    {
      id: 'vault',
      label: 'خزنة الأجهزة',
      icon: <FolderKanban className="h-4 w-4" />,
    },
    {
      id: 'csv',
      label: 'استيراد Chrome CSV',
      icon: <Upload className="h-4 w-4" />,
    },
    {
      id: 'android',
      label: 'ملفات مشروع أندرويد',
      icon: <Code2 className="h-4 w-4" />,
    },
    {
      id: 'settings',
      label: 'الإعدادات والنسخ الاحتياطي',
      icon: <Settings className="h-4 w-4" />,
    },
  ];

  const sectionTitle: Record<ActiveSection, string> = {
    vault: 'خزنة الأجهزة والحسابات',
    csv: 'استيراد Chrome Passwords CSV',
    android: 'مشروع أندرويد (Kotlin + Compose + Room)',
    settings: 'الإعدادات والحماية والنسخ الاحتياطي',
  };

  const totalAccountsCount = devices.reduce(
    (sum, d) => sum + d.credentials.length,
    0
  );

  return (
    <div className="flex min-h-screen bg-slate-50 text-slate-900 dark:bg-[#0B111A] dark:text-slate-100">
      {/* Desktop Sidebar */}
      <aside className="hidden w-64 shrink-0 flex-col border-l border-slate-200 bg-white lg:flex dark:border-slate-800 dark:bg-[#121A26]">
        <div className="flex h-16 items-center gap-2.5 border-b border-slate-200 px-5 dark:border-slate-800">
          <Shield className="h-6 w-6 shrink-0 text-sky-500" />
          <span className="truncate text-base font-bold tracking-tight whitespace-nowrap">
            الكامل-خزنة الشبكة
          </span>
        </div>

        <nav className="flex-1 space-y-1 p-3">
          {navItems.map((item) => {
            const active = activeSection === item.id;
            return (
              <button
                key={item.id}
                type="button"
                onClick={() => setActiveSection(item.id)}
                className={`flex w-full items-center gap-3 rounded-xl px-3.5 py-2.5 text-sm font-medium whitespace-nowrap transition-colors ${
                  active
                    ? 'bg-sky-500/12 text-sky-600 dark:text-sky-400'
                    : 'text-slate-600 hover:bg-slate-100 dark:text-slate-400 dark:hover:bg-slate-800/60 dark:hover:text-slate-200'
                }`}
              >
                {item.icon}
                <span>{item.label}</span>
              </button>
            );
          })}
        </nav>

        <div className="border-t border-slate-200 p-4 text-xs text-slate-500 dark:border-slate-800 dark:text-slate-400">
          <div className="tabular-nums">
            {devices.length} جهاز · {formatAccountCountArabic(totalAccountsCount)}
          </div>
          <div className="ltr-text mt-1 text-left font-mono text-[11px] text-slate-400">
            com.alkamel.networkvault
          </div>
        </div>
      </aside>

      {/* Mobile Drawer */}
      {mobileMenuOpen && (
        <div className="fixed inset-0 z-50 flex lg:hidden">
          <div className="flex w-64 flex-col border-l border-slate-200 bg-white dark:border-slate-800 dark:bg-[#121A26]">
            <div className="flex h-16 items-center justify-between border-b border-slate-200 px-4 dark:border-slate-800">
              <div className="flex items-center gap-2">
                <Shield className="h-5 w-5 text-sky-500" />
                <span className="text-sm font-bold">الكامل-خزنة الشبكة</span>
              </div>
              <button
                type="button"
                onClick={() => setMobileMenuOpen(false)}
                className="p-1.5 text-slate-400"
              >
                <X className="h-5 w-5" />
              </button>
            </div>
            <nav className="flex-1 space-y-1 p-3">
              {navItems.map((item) => (
                <button
                  key={item.id}
                  type="button"
                  onClick={() => {
                    setActiveSection(item.id);
                    setMobileMenuOpen(false);
                  }}
                  className={`flex w-full items-center gap-3 rounded-xl px-3.5 py-2.5 text-sm font-medium ${
                    activeSection === item.id
                      ? 'bg-sky-500/12 text-sky-600 dark:text-sky-400'
                      : 'text-slate-600 dark:text-slate-400'
                  }`}
                >
                  {item.icon}
                  <span>{item.label}</span>
                </button>
              ))}
            </nav>
          </div>
          <div
            className="flex-1 bg-slate-950/60"
            onClick={() => setMobileMenuOpen(false)}
          />
        </div>
      )}

      {/* Main Content Area */}
      <div className="flex min-w-0 flex-1 flex-col">
        {/* Clean Top Bar */}
        <header className="sticky top-0 z-30 flex h-16 items-center justify-between gap-4 border-b border-slate-200 bg-white/90 px-4 backdrop-blur-sm sm:px-6 dark:border-slate-800 dark:bg-[#0B111A]/90">
          <div className="flex min-w-0 items-center gap-3">
            <button
              type="button"
              onClick={() => setMobileMenuOpen(true)}
              className="flex h-9 w-9 items-center justify-center rounded-lg border border-slate-200 text-slate-600 lg:hidden dark:border-slate-800 dark:text-slate-300"
              aria-label="القائمة"
            >
              <Menu className="h-5 w-5" />
            </button>
            <h1 className="truncate text-base font-bold text-slate-900 sm:text-lg dark:text-slate-100">
              {sectionTitle[activeSection]}
            </h1>
          </div>

          <div className="flex shrink-0 items-center gap-2.5">
            <button
              type="button"
              onClick={() => setIsDarkMode((d) => !d)}
              title={isDarkMode ? 'التبديل للوضع الفاتح' : 'التبديل للوضع الداكن'}
              className="flex h-9 w-9 items-center justify-center rounded-xl border border-slate-200 text-slate-600 hover:bg-slate-100 dark:border-slate-800 dark:text-slate-300 dark:hover:bg-slate-800"
            >
              {isDarkMode ? (
                <Sun className="h-4 w-4" />
              ) : (
                <Moon className="h-4 w-4" />
              )}
            </button>
            {isLockEnabled && (
              <button
                type="button"
                onClick={() => setIsUnlocked(false)}
                title="قفل الخزنة الآن"
                className="flex h-9 w-9 items-center justify-center rounded-xl border border-slate-200 text-slate-600 hover:bg-slate-100 dark:border-slate-800 dark:text-slate-300 dark:hover:bg-slate-800"
              >
                <Lock className="h-4 w-4" />
              </button>
            )}
            <button
              type="button"
              onClick={() => {
                setModalDevice(null);
                setShowDeviceModal(true);
              }}
              className="inline-flex items-center gap-1.5 rounded-xl bg-sky-500 px-4 py-2 text-xs font-semibold text-white whitespace-nowrap transition-colors hover:bg-sky-600 sm:text-sm"
            >
              <Plus className="h-4 w-4" />
              إضافة جهاز
            </button>
          </div>
        </header>

        <main className="mx-auto w-full max-w-6xl flex-1 p-4 sm:p-6">
          {activeSection === 'vault' && (
            <div className="space-y-5">
              {/* Search & Horizontal Filter Tabs */}
              <div className="space-y-3">
                <div className="relative">
                  <Search className="pointer-events-none absolute top-1/2 right-4 h-4 w-4 -translate-y-1/2 text-slate-400" />
                  <input
                    type="text"
                    value={searchQuery}
                    onChange={(e) => setSearchQuery(e.target.value)}
                    placeholder="ابحث باسم الجهاز، عنوان IP أو الرابط، اسم المستخدم، أو الملاحظات..."
                    className="w-full rounded-xl border border-slate-200 bg-white py-3 pr-11 pl-10 text-sm text-slate-900 outline-none focus:border-sky-500 dark:border-slate-800 dark:bg-[#121A26] dark:text-slate-100"
                  />
                  {searchQuery && (
                    <button
                      type="button"
                      onClick={() => setSearchQuery('')}
                      className="absolute top-1/2 left-3 -translate-y-1/2 text-slate-400 hover:text-slate-200"
                    >
                      <X className="h-4 w-4" />
                    </button>
                  )}
                </div>

                <div className="flex items-center gap-1.5 overflow-x-auto pb-1">
                  {FILTER_TABS.map((tab) => {
                    const active = selectedFilter === tab.id;
                    return (
                      <button
                        key={tab.id}
                        type="button"
                        onClick={() => setSelectedFilter(tab.id)}
                        className={`shrink-0 rounded-lg border px-3.5 py-1.5 text-xs font-semibold whitespace-nowrap transition-colors ${
                          active
                            ? 'border-sky-500 bg-sky-500 text-white'
                            : 'border-slate-200 bg-white text-slate-600 hover:border-slate-300 dark:border-slate-800 dark:bg-[#121A26] dark:text-slate-400 dark:hover:text-slate-200'
                        }`}
                      >
                        {tab.label}
                      </button>
                    );
                  })}
                </div>
              </div>

              {/* Devices Grid or Clean Empty State */}
              {filteredDevices.length === 0 ? (
                <div className="rounded-2xl border border-slate-200 bg-white px-6 py-14 text-center dark:border-slate-800 dark:bg-[#121A26]">
                  <div className="mx-auto flex h-12 w-12 items-center justify-center rounded-2xl bg-sky-500/12 text-sky-500">
                    <Shield className="h-6 w-6" />
                  </div>
                  <h2 className="mt-4 text-base font-bold text-slate-900 dark:text-slate-100">
                    {devices.length === 0
                      ? 'خزنتك المحلية جاهزة للبدء'
                      : 'لا توجد أجهزة مطابقة للبحث'}
                  </h2>
                  <p className="mx-auto mt-1.5 max-w-md text-sm text-slate-500 dark:text-slate-400">
                    {devices.length === 0
                      ? 'لا توجد بيانات وهمية. أضف أول جهاز شبكة (MikroTik، Ubiquiti، راوتر، FTP) أو استورد ملف Chrome Passwords CSV، كما يمكنك استعراض وتحميل مشروع أندرويد الكامل مباشرة.'
                      : 'جرّب تعديل كلمات البحث أو إعادة ضبط الفلتر المختار.'}
                  </p>
                  <div className="mt-6 flex flex-wrap items-center justify-center gap-3">
                    {devices.length === 0 ? (
                      <>
                        <button
                          type="button"
                          onClick={() => {
                            setModalDevice(null);
                            setShowDeviceModal(true);
                          }}
                          className="inline-flex items-center gap-1.5 rounded-xl bg-sky-500 px-4 py-2.5 text-sm font-semibold text-white hover:bg-sky-600"
                        >
                          <Plus className="h-4 w-4" />
                          إضافة أول جهاز
                        </button>
                        <button
                          type="button"
                          onClick={() => setActiveSection('csv')}
                          className="inline-flex items-center gap-1.5 rounded-xl border border-slate-200 px-4 py-2.5 text-sm font-medium text-slate-700 hover:bg-slate-100 dark:border-slate-700 dark:text-slate-200 dark:hover:bg-slate-800"
                        >
                          <Upload className="h-4 w-4" />
                          استيراد Chrome CSV
                        </button>
                        <button
                          type="button"
                          onClick={() => setActiveSection('android')}
                          className="inline-flex items-center gap-1.5 rounded-xl border border-slate-200 px-4 py-2.5 text-sm font-medium text-sky-600 hover:bg-sky-50 dark:border-slate-700 dark:text-sky-400 dark:hover:bg-slate-800"
                        >
                          <Code2 className="h-4 w-4" />
                          استعراض وتحميل مشروع أندرويد
                        </button>
                      </>
                    ) : (
                      <button
                        type="button"
                        onClick={() => {
                          setSearchQuery('');
                          setSelectedFilter('ALL');
                        }}
                        className="rounded-xl border border-slate-200 px-4 py-2 text-sm font-medium dark:border-slate-700"
                      >
                        إعادة ضبط الفلاتر
                      </button>
                    )}
                  </div>
                </div>
              ) : (
                <div className="grid grid-cols-1 gap-3.5 md:grid-cols-2">
                  {filteredDevices.map((device) => (
                    <div
                      key={device.id}
                      onClick={() => setSelectedDeviceId(device.id)}
                      className="group flex cursor-pointer items-center gap-4 rounded-2xl border border-slate-200 bg-white p-4 transition-colors hover:border-sky-500/50 dark:border-slate-800 dark:bg-[#121A26] dark:hover:border-sky-500/50"
                    >
                      <div className="flex h-11 w-11 shrink-0 items-center justify-center rounded-xl bg-slate-100 dark:bg-[#0B111A]">
                        {renderCategoryIcon(device.category)}
                      </div>

                      <div className="min-w-0 flex-1">
                        <div className="truncate text-sm font-bold text-slate-900 dark:text-slate-100">
                          {device.title}
                        </div>
                        <div className="ltr-text mt-0.5 truncate text-right font-mono text-xs text-slate-500 dark:text-slate-400">
                          {device.url}
                        </div>
                        <div className="mt-1.5 flex items-center gap-1.5 text-xs text-slate-500 dark:text-slate-400 tabular-nums">
                          <span>{CATEGORY_LABELS[device.category]}</span>
                          <span aria-hidden="true">·</span>
                          <span>{device.category}</span>
                          <span aria-hidden="true">·</span>
                          <span>
                            {formatAccountCountArabic(device.credentials.length)}
                          </span>
                        </div>
                      </div>

                      <div
                        className="flex shrink-0 items-center gap-1"
                        onClick={(e) => e.stopPropagation()}
                      >
                        <button
                          type="button"
                          onClick={() => handleToggleFavorite(device.id)}
                          title="المفضلة"
                          className="flex h-8 w-8 items-center justify-center rounded-lg text-slate-400 hover:bg-slate-100 dark:hover:bg-slate-800"
                        >
                          <Star
                            className={`h-4 w-4 ${
                              device.isFavorite
                                ? 'fill-amber-400 text-amber-400'
                                : ''
                            }`}
                          />
                        </button>
                        <a
                          href={ensureUrlScheme(device.url)}
                          target="_blank"
                          rel="noopener noreferrer"
                          title="فتح في المتصفح"
                          className="flex h-8 w-8 items-center justify-center rounded-lg text-sky-500 hover:bg-sky-500/10"
                        >
                          <ExternalLink className="h-4 w-4" />
                        </a>
                      </div>
                    </div>
                  ))}
                </div>
              )}
            </div>
          )}

          {activeSection === 'csv' && (
            <CsvImportView
              existingDevices={devices}
              onImportConfirm={handleCsvImportConfirm}
              onNotify={notify}
            />
          )}

          {activeSection === 'android' && (
            <AndroidProjectView onNotify={notify} />
          )}

          {activeSection === 'settings' && (
            <SettingsView
              devices={devices}
              isDarkMode={isDarkMode}
              isLockEnabled={isLockEnabled}
              hasPin={Boolean(savedPin)}
              onToggleDarkMode={setIsDarkMode}
              onToggleLock={handleToggleLock}
              onSavePin={handleSavePin}
              onRestoreDevices={(restored) => setDevices(restored)}
              onNotify={notify}
            />
          )}
        </main>
      </div>

      {/* Modals & Drawers */}
      {showDeviceModal && (
        <DeviceModal
          existing={modalDevice}
          onClose={() => {
            setShowDeviceModal(false);
            setModalDevice(null);
          }}
          onSave={handleSaveDevice}
        />
      )}

      {activeDetailDevice && (
        <DeviceDetailDrawer
          device={activeDetailDevice}
          onClose={() => setSelectedDeviceId(null)}
          onEdit={() => {
            setModalDevice(activeDetailDevice);
            setSelectedDeviceId(null);
            setShowDeviceModal(true);
          }}
          onDelete={() => handleDeleteDevice(activeDetailDevice.id)}
          onToggleFavorite={() => handleToggleFavorite(activeDetailDevice.id)}
          onCopy={handleCopy}
          onAddCredential={(cred) =>
            handleAddCredential(activeDetailDevice.id, cred)
          }
          onUpdateCredential={(cred) =>
            handleUpdateCredential(activeDetailDevice.id, cred)
          }
          onDeleteCredential={(credId) =>
            handleDeleteCredential(activeDetailDevice.id, credId)
          }
        />
      )}

      {/* Toast Notification */}
      {toast && (
        <div className="fixed bottom-5 left-1/2 z-50 -translate-x-1/2 rounded-xl border border-slate-700 bg-slate-900 px-4 py-2.5 text-xs font-semibold text-white shadow-lg">
          {toast}
        </div>
      )}
    </div>
  );
}

import React, { useRef, useState } from 'react';
import { Check, CheckSquare, Square, Upload } from 'lucide-react';
import {
  ALL_CATEGORIES,
  DeviceCategory,
  DeviceItem,
  formatAccountCountArabic,
  ImportedDeviceGroup,
} from '../types/vault';
import {
  annotateCsvGroupsAgainstVault,
  parseChromePasswordsCsv,
} from '../utils/csvAndBackup';

interface CsvImportViewProps {
  existingDevices: DeviceItem[];
  onImportConfirm: (groups: ImportedDeviceGroup[]) => void;
  onNotify: (msg: string) => void;
}

export const CsvImportView: React.FC<CsvImportViewProps> = ({
  existingDevices,
  onImportConfirm,
  onNotify,
}) => {
  const fileInputRef = useRef<HTMLInputElement>(null);
  const [groups, setGroups] = useState<ImportedDeviceGroup[]>([]);
  const [fileName, setFileName] = useState<string>('');

  const handleFileChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    setFileName(file.name);
    const reader = new FileReader();
    reader.onload = () => {
      const content = String(reader.result ?? '');
      const parsed = parseChromePasswordsCsv(content);
      if (parsed.length === 0) {
        onNotify('لم يتم العثور على أعمدة name/url/username/password صالحة في الملف');
      } else {
        const annotated = annotateCsvGroupsAgainstVault(parsed, existingDevices);
        setGroups(annotated);
        const newCount = annotated.filter((g) => !g.isExistingDevice).length;
        const accCount = annotated.reduce(
          (sum, g) => sum + g.accounts.filter((a) => !a.isDuplicateInVault).length,
          0
        );
        onNotify(`تم استخراج ${newCount} جهاز جديد و ${accCount} حساب للمراجعة قبل الحفظ`);
      }
    };
    reader.readAsText(file, 'utf-8');
    e.target.value = '';
  };

  const countNewAccounts = (g: ImportedDeviceGroup) =>
    g.accounts.filter((a) => !a.isDuplicateInVault).length;

  const countSkippedDuplicates = (g: ImportedDeviceGroup) =>
    (g.csvDuplicatesSkipped ?? 0) +
    g.accounts.filter((a) => a.isDuplicateInVault).length;

  const selectedGroups = groups.filter((g) => g.selected && countNewAccounts(g) > 0);
  const newDevicesCount = selectedGroups.filter((g) => !g.isExistingDevice).length;
  const mergedDevicesCount = selectedGroups.filter((g) => g.isExistingDevice).length;
  const totalSelectedAccounts = selectedGroups.reduce(
    (sum, g) => sum + countNewAccounts(g),
    0
  );
  const totalSkippedDuplicates = groups.reduce(
    (sum, g) => sum + countSkippedDuplicates(g),
    0
  );
  const selectableGroupsCount = groups.filter((g) => countNewAccounts(g) > 0).length;
  const allSelected =
    selectableGroupsCount > 0 && selectedGroups.length === selectableGroupsCount;

  const updateGroup = (
    groupId: string,
    patch: Partial<ImportedDeviceGroup>
  ) => {
    setGroups((prev) =>
      prev.map((g) => (g.groupId === groupId ? { ...g, ...patch } : g))
    );
  };

  return (
    <div className="space-y-6">
      <input
        ref={fileInputRef}
        type="file"
        accept=".csv,text/csv"
        onChange={handleFileChange}
        className="hidden"
      />

      <div className="rounded-2xl border border-slate-200 bg-white p-6 dark:border-slate-800 dark:bg-[#121A26]">
        <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-center">
          <div>
            <h2 className="text-lg font-bold text-slate-900 dark:text-slate-100">
              الاستيراد الذكي من متصفح Chrome (Google Passwords CSV)
            </h2>
            <p className="mt-1 text-sm text-slate-500 dark:text-slate-400">
              قراءة آمنة بترميز UTF-8 ومعالجة الفواصل داخل علامات الاقتباس، مع تجميع الحسابات حسب الـ URL أو الـ IP وتجاوز المكررات لنفس الجهاز واسم المستخدم تلقائياً.
            </p>
          </div>
          <button
            type="button"
            onClick={() => fileInputRef.current?.click()}
            className="inline-flex shrink-0 items-center justify-center gap-2 rounded-xl bg-sky-500 px-4 py-2.5 text-sm font-semibold text-white whitespace-nowrap transition-colors hover:bg-sky-600"
          >
            <Upload className="h-4 w-4" />
            اختيار ملف CSV
          </button>
        </div>

        {fileName && (
          <div className="mt-4 text-xs text-slate-500 dark:text-slate-400">
            الملف المحمّل:{' '}
            <span className="ltr-text font-mono text-slate-700 dark:text-slate-300">
              {fileName}
            </span>
          </div>
        )}
      </div>

      {groups.length > 0 && (
        <div className="rounded-2xl border border-slate-200 bg-white dark:border-slate-800 dark:bg-[#121A26]">
          <div className="grid grid-cols-3 divide-x divide-x-reverse divide-slate-200 border-b border-slate-200 dark:divide-slate-800 dark:border-slate-800">
            <div className="p-4 text-center">
              <div className="font-mono text-xl font-bold text-sky-500 tabular-nums">
                {newDevicesCount}
              </div>
              <div className="mt-0.5 text-xs text-slate-500 dark:text-slate-400">
                أجهزة جديدة
              </div>
            </div>
            <div className="p-4 text-center">
              <div className="font-mono text-xl font-bold text-emerald-500 tabular-nums">
                {totalSelectedAccounts}
              </div>
              <div className="mt-0.5 text-xs text-slate-500 dark:text-slate-400">
                حسابات جديدة مستخرجة
              </div>
            </div>
            <div className="p-4 text-center">
              <div className="font-mono text-xl font-bold text-amber-500 tabular-nums">
                {totalSkippedDuplicates}
              </div>
              <div className="mt-0.5 text-xs text-slate-500 dark:text-slate-400">
                مكررات متجاوزة تلقائياً
              </div>
            </div>
          </div>

          <div className="flex flex-wrap items-center justify-between gap-3 border-b border-slate-200 px-6 py-4 dark:border-slate-800">
            <div className="flex items-center gap-3">
              <button
                type="button"
                disabled={selectableGroupsCount === 0}
                onClick={() =>
                  setGroups((prev) =>
                    prev.map((g) => ({
                      ...g,
                      selected: !allSelected && countNewAccounts(g) > 0,
                    }))
                  )
                }
                className="inline-flex items-center gap-1.5 text-xs font-medium text-slate-600 hover:text-slate-900 disabled:opacity-40 dark:text-slate-300 dark:hover:text-white"
              >
                {allSelected ? (
                  <CheckSquare className="h-4 w-4 text-sky-500" />
                ) : (
                  <Square className="h-4 w-4" />
                )}
                {allSelected ? 'إلغاء تحديد الكل' : 'تحديد الكل'}
              </button>
              <span className="text-xs text-slate-500 dark:text-slate-400 tabular-nums">
                {newDevicesCount} جهاز جديد
                {mergedDevicesCount > 0 ? ` · دمج مع ${mergedDevicesCount} موجود` : ''} ·{' '}
                {formatAccountCountArabic(totalSelectedAccounts)}
              </span>
            </div>

            <button
              type="button"
              disabled={selectedGroups.length === 0}
              onClick={() => {
                onImportConfirm(selectedGroups);
                setGroups([]);
                setFileName('');
              }}
              className="inline-flex items-center gap-1.5 rounded-xl bg-emerald-600 px-4 py-2 text-xs font-semibold text-white whitespace-nowrap transition-colors hover:bg-emerald-700 disabled:opacity-40"
            >
              <Check className="h-4 w-4" />
              حفظ واستيراد المحدد الآن
            </button>
          </div>

          <div className="divide-y divide-slate-200 dark:divide-slate-800">
            {groups.map((group) => {
              const newAccounts = group.accounts.filter((a) => !a.isDuplicateInVault);
              const hasNew = newAccounts.length > 0;
              const skipped = countSkippedDuplicates(group);

              return (
                <div
                  key={group.groupId}
                  className={`flex flex-col gap-3 px-6 py-4 lg:flex-row lg:items-center ${
                    !hasNew ? 'opacity-60' : ''
                  }`}
                >
                  <button
                    type="button"
                    disabled={!hasNew}
                    onClick={() =>
                      updateGroup(group.groupId, { selected: !group.selected })
                    }
                    className="shrink-0 self-start text-slate-400 hover:text-sky-500 disabled:cursor-not-allowed lg:self-center"
                  >
                    {group.selected && hasNew ? (
                      <CheckSquare className="h-5 w-5 text-sky-500" />
                    ) : (
                      <Square className="h-5 w-5" />
                    )}
                  </button>

                  <div className="min-w-0 flex-1 space-y-1.5">
                    <div className="flex flex-wrap items-center gap-2">
                      <input
                        type="text"
                        disabled={!hasNew}
                        value={group.title}
                        onChange={(e) =>
                          updateGroup(group.groupId, { title: e.target.value })
                        }
                        className="w-full max-w-md rounded-lg border border-slate-200 bg-slate-50 px-3 py-1.5 text-sm font-semibold text-slate-900 outline-none focus:border-sky-500 disabled:opacity-60 dark:border-slate-700 dark:bg-[#0B111A] dark:text-slate-100"
                      />
                      <span
                        className={`text-xs font-medium ${
                          !hasNew
                            ? 'text-slate-400'
                            : group.isExistingDevice
                            ? 'text-amber-500'
                            : 'text-emerald-500'
                        }`}
                      >
                        {!hasNew
                          ? 'مكرر بالكامل · سيتم تجاوزه'
                          : group.isExistingDevice
                          ? 'موجود بالخزنة · دمج حسابات'
                          : 'جهاز جديد'}
                      </span>
                    </div>

                    <div className="ltr-text truncate font-mono text-xs text-slate-500 dark:text-slate-400">
                      {group.url}
                    </div>

                    <div className="flex flex-wrap items-center gap-2 text-xs text-slate-500 dark:text-slate-400">
                      {hasNew && (
                        <span>
                          حسابات جديدة ({newAccounts.length}):{' '}
                          <span className="ltr-text font-mono text-slate-700 dark:text-slate-300">
                            {newAccounts.map((a) => a.username || '(فارغ)').join(', ')}
                          </span>
                        </span>
                      )}
                      {skipped > 0 && (
                        <span className="text-amber-600 dark:text-amber-400">
                          · تم تجاوز {skipped} مكرر
                        </span>
                      )}
                    </div>
                  </div>

                  <select
                    value={group.category}
                    disabled={!hasNew}
                    onChange={(e) =>
                      updateGroup(group.groupId, {
                        category: e.target.value as DeviceCategory,
                      })
                    }
                    className="rounded-lg border border-slate-200 bg-slate-50 px-3 py-2 text-xs font-medium text-slate-800 outline-none focus:border-sky-500 disabled:opacity-60 dark:border-slate-700 dark:bg-[#0B111A] dark:text-slate-200"
                  >
                    {ALL_CATEGORIES.map((cat) => (
                      <option key={cat} value={cat}>
                        {cat}
                      </option>
                    ))}
                  </select>
                </div>
              );
            })}
          </div>
        </div>
      )}
    </div>
  );
};

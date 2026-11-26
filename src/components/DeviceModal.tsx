import React, { useState } from 'react';
import { Eye, EyeOff, Plus, Star, Trash2, X } from 'lucide-react';
import {
  ALL_CATEGORIES,
  CATEGORY_LABELS,
  CredentialItem,
  detectDeviceCategory,
  DeviceCategory,
  DeviceItem,
} from '../types/vault';

interface DeviceModalProps {
  existing: DeviceItem | null;
  onClose: () => void;
  onSave: (device: DeviceItem) => void;
}

function makeId(): string {
  return typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function'
    ? crypto.randomUUID()
    : `${Date.now()}-${Math.random().toString(36).slice(2, 9)}`;
}

export const DeviceModal: React.FC<DeviceModalProps> = ({
  existing,
  onClose,
  onSave,
}) => {
  const [title, setTitle] = useState(existing?.title ?? '');
  const [url, setUrl] = useState(existing?.url ?? '');
  const [category, setCategory] = useState<DeviceCategory>(
    existing?.category ?? 'MikroTik'
  );
  const [manualCategory, setManualCategory] = useState(Boolean(existing));
  const [notes, setNotes] = useState(existing?.notes ?? '');
  const [isFavorite, setIsFavorite] = useState(existing?.isFavorite ?? false);
  const [credentials, setCredentials] = useState<CredentialItem[]>(
    existing && existing.credentials.length > 0
      ? existing.credentials
      : [{ id: makeId(), label: 'حساب الإدارة الرئيسي', username: '', password: '' }]
  );
  const [visiblePasswords, setVisiblePasswords] = useState<Record<string, boolean>>({});

  const handleUrlChange = (nextUrl: string) => {
    setUrl(nextUrl);
    if (!manualCategory && nextUrl.trim()) {
      setCategory(
        detectDeviceCategory(
          nextUrl,
          title,
          credentials.map((c) => c.username)
        )
      );
    }
  };

  const updateCred = (id: string, patch: Partial<CredentialItem>) => {
    setCredentials((prev) =>
      prev.map((c) => (c.id === id ? { ...c, ...patch } : c))
    );
  };

  const addCredRow = () => {
    setCredentials((prev) => [
      ...prev,
      {
        id: makeId(),
        label: `حساب إضافي #${prev.length + 1}`,
        username: '',
        password: '',
      },
    ]);
  };

  const removeCredRow = (id: string) => {
    setCredentials((prev) => prev.filter((c) => c.id !== id));
  };

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!title.trim() || !url.trim()) return;
    const now = Date.now();
    const cleanedCreds = credentials
      .filter((c) => c.username.trim() !== '' || c.password !== '')
      .map((c) => ({
        ...c,
        label: c.label.trim() || 'حساب دخول',
        username: c.username.trim(),
      }));

    onSave({
      id: existing?.id ?? makeId(),
      title: title.trim(),
      url: url.trim(),
      category,
      notes: notes.trim(),
      isFavorite,
      createdAt: existing?.createdAt ?? now,
      updatedAt: now,
      credentials: cleanedCreds,
    });
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/70 p-4 backdrop-blur-xs">
      <div className="flex max-h-[90vh] w-full max-w-2xl flex-col overflow-hidden rounded-2xl border border-slate-200 bg-white dark:border-slate-800 dark:bg-[#121A26]">
        <div className="flex items-center justify-between border-b border-slate-200 px-6 py-4 dark:border-slate-800">
          <h2 className="text-lg font-bold text-slate-900 dark:text-slate-100">
            {existing ? 'تعديل بيانات الجهاز' : 'إضافة جهاز أو موقع جديد'}
          </h2>
          <div className="flex items-center gap-2">
            <button
              type="button"
              onClick={() => setIsFavorite((v) => !v)}
              title="تثبيت في المفضلة"
              className="flex h-9 w-9 items-center justify-center rounded-lg border border-slate-200 text-slate-500 transition-colors hover:bg-slate-100 dark:border-slate-700 dark:text-slate-400 dark:hover:bg-slate-800"
            >
              <Star
                className={`h-4 w-4 ${
                  isFavorite ? 'fill-amber-400 text-amber-400' : ''
                }`}
              />
            </button>
            <button
              type="button"
              onClick={onClose}
              className="flex h-9 w-9 items-center justify-center rounded-lg text-slate-500 transition-colors hover:bg-slate-100 dark:text-slate-400 dark:hover:bg-slate-800"
            >
              <X className="h-5 w-5" />
            </button>
          </div>
        </div>

        <form
          onSubmit={handleSubmit}
          className="flex-1 space-y-5 overflow-y-auto px-6 py-5"
        >
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
            <div>
              <label className="mb-1.5 block text-sm font-medium text-slate-700 dark:text-slate-300">
                الاسم المخصص للجهاز *
              </label>
              <input
                type="text"
                required
                value={title}
                onChange={(e) => setTitle(e.target.value)}
                placeholder="مثلاً: مايكروتك الرئيسي، نانو برج الشمال"
                className="w-full rounded-xl border border-slate-300 bg-slate-50 px-3.5 py-2.5 text-sm text-slate-900 outline-none focus:border-sky-500 dark:border-slate-700 dark:bg-[#0B111A] dark:text-slate-100"
              />
            </div>

            <div>
              <label className="mb-1.5 block text-sm font-medium text-slate-700 dark:text-slate-300">
                الرابط أو عنوان الـ IP مع المنفذ *
              </label>
              <input
                type="text"
                required
                dir="ltr"
                value={url}
                onChange={(e) => handleUrlChange(e.target.value)}
                placeholder="http://192.168.88.1:8080"
                className="w-full rounded-xl border border-slate-300 bg-slate-50 px-3.5 py-2.5 font-mono text-sm text-slate-900 outline-none focus:border-sky-500 dark:border-slate-700 dark:bg-[#0B111A] dark:text-slate-100"
              />
            </div>
          </div>

          <div>
            <label className="mb-2 block text-sm font-medium text-slate-700 dark:text-slate-300">
              التصنيف
            </label>
            <div className="flex flex-wrap gap-2">
              {ALL_CATEGORIES.map((cat) => {
                const active = category === cat;
                return (
                  <button
                    key={cat}
                    type="button"
                    onClick={() => {
                      setCategory(cat);
                      setManualCategory(true);
                    }}
                    className={`rounded-lg border px-3 py-1.5 text-xs font-medium whitespace-nowrap transition-colors ${
                      active
                        ? 'border-sky-500 bg-sky-500 text-white'
                        : 'border-slate-200 bg-slate-50 text-slate-700 hover:border-slate-300 dark:border-slate-700 dark:bg-[#0B111A] dark:text-slate-300'
                    }`}
                  >
                    {CATEGORY_LABELS[cat]} ({cat})
                  </button>
                );
              })}
            </div>
          </div>

          <div>
            <label className="mb-1.5 block text-sm font-medium text-slate-700 dark:text-slate-300">
              ملاحظات إضافية (اسم البرج، المنطقة، رقم المنفذ، التشفير)
            </label>
            <textarea
              rows={2}
              value={notes}
              onChange={(e) => setNotes(e.target.value)}
              placeholder="ملاحظات فنية اختيارية..."
              className="w-full rounded-xl border border-slate-300 bg-slate-50 px-3.5 py-2 text-sm text-slate-900 outline-none focus:border-sky-500 dark:border-slate-700 dark:bg-[#0B111A] dark:text-slate-100"
            />
          </div>

          <div className="border-t border-slate-200 pt-4 dark:border-slate-800">
            <div className="mb-3 flex items-center justify-between">
              <h3 className="text-sm font-bold text-slate-900 dark:text-slate-100">
                حسابات الدخول ({credentials.length})
              </h3>
              <button
                type="button"
                onClick={addCredRow}
                className="inline-flex items-center gap-1.5 rounded-lg border border-slate-200 px-3 py-1.5 text-xs font-medium text-sky-600 transition-colors hover:bg-sky-50 dark:border-slate-700 dark:text-sky-400 dark:hover:bg-slate-800"
              >
                <Plus className="h-3.5 w-3.5" />
                إضافة حساب آخر
              </button>
            </div>

            <div className="space-y-3">
              {credentials.map((cred, index) => {
                const isVisible = Boolean(visiblePasswords[cred.id]);
                return (
                  <div
                    key={cred.id}
                    className="rounded-xl border border-slate-200 bg-slate-50/70 p-3.5 dark:border-slate-800 dark:bg-[#0B111A]"
                  >
                    <div className="mb-2.5 flex items-center justify-between">
                      <span className="text-xs font-semibold text-slate-500 dark:text-slate-400">
                        حساب #{index + 1}
                      </span>
                      {credentials.length > 1 && (
                        <button
                          type="button"
                          onClick={() => removeCredRow(cred.id)}
                          className="inline-flex items-center gap-1 text-xs text-rose-500 hover:text-rose-400"
                        >
                          <Trash2 className="h-3.5 w-3.5" />
                          إزالة
                        </button>
                      )}
                    </div>
                    <div className="grid grid-cols-1 gap-3 sm:grid-cols-3">
                      <input
                        type="text"
                        value={cred.label}
                        onChange={(e) =>
                          updateCred(cred.id, { label: e.target.value })
                        }
                        placeholder="وصف الحساب (إدارة، فني...)"
                        className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-xs text-slate-900 outline-none focus:border-sky-500 dark:border-slate-700 dark:bg-[#121A26] dark:text-slate-100"
                      />
                      <input
                        type="text"
                        dir="ltr"
                        value={cred.username}
                        onChange={(e) =>
                          updateCred(cred.id, { username: e.target.value })
                        }
                        placeholder="Username"
                        className="rounded-lg border border-slate-300 bg-white px-3 py-2 font-mono text-xs text-slate-900 outline-none focus:border-sky-500 dark:border-slate-700 dark:bg-[#121A26] dark:text-slate-100"
                      />
                      <div className="relative">
                        <input
                          type={isVisible ? 'text' : 'password'}
                          dir="ltr"
                          value={cred.password}
                          onChange={(e) =>
                            updateCred(cred.id, { password: e.target.value })
                          }
                          placeholder="Password"
                          className="w-full rounded-lg border border-slate-300 bg-white py-2 pr-9 pl-3 font-mono text-xs text-slate-900 outline-none focus:border-sky-500 dark:border-slate-700 dark:bg-[#121A26] dark:text-slate-100"
                        />
                        <button
                          type="button"
                          onClick={() =>
                            setVisiblePasswords((p) => ({
                              ...p,
                              [cred.id]: !isVisible,
                            }))
                          }
                          className="absolute top-1/2 right-2.5 -translate-y-1/2 text-slate-400 hover:text-slate-200"
                        >
                          {isVisible ? (
                            <EyeOff className="h-3.5 w-3.5" />
                          ) : (
                            <Eye className="h-3.5 w-3.5" />
                          )}
                        </button>
                      </div>
                    </div>
                  </div>
                );
              })}
            </div>
          </div>

          <div className="flex items-center justify-end gap-3 border-t border-slate-200 pt-4 dark:border-slate-800">
            <button
              type="button"
              onClick={onClose}
              className="rounded-xl border border-slate-200 px-4 py-2 text-sm font-medium text-slate-700 hover:bg-slate-100 dark:border-slate-700 dark:text-slate-300 dark:hover:bg-slate-800"
            >
              إلغاء
            </button>
            <button
              type="submit"
              disabled={!title.trim() || !url.trim()}
              className="rounded-xl bg-sky-500 px-5 py-2 text-sm font-semibold text-white transition-colors hover:bg-sky-600 disabled:opacity-40"
            >
              {existing ? 'حفظ التعديلات' : 'حفظ الجهاز والحسابات'}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
};

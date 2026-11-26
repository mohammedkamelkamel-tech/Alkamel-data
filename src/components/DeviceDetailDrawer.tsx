import React, { useState } from 'react';
import {
  Copy,
  Edit3,
  ExternalLink,
  Eye,
  EyeOff,
  Plus,
  Star,
  Trash2,
  X,
} from 'lucide-react';
import {
  CATEGORY_LABELS,
  CredentialItem,
  DeviceItem,
  ensureUrlScheme,
  formatAccountCountArabic,
} from '../types/vault';

interface DeviceDetailDrawerProps {
  device: DeviceItem;
  onClose: () => void;
  onEdit: () => void;
  onDelete: () => void;
  onToggleFavorite: () => void;
  onCopy: (text: string, label: string) => void;
  onAddCredential: (cred: Omit<CredentialItem, 'id'>) => void;
  onUpdateCredential: (cred: CredentialItem) => void;
  onDeleteCredential: (credId: string) => void;
}

export const DeviceDetailDrawer: React.FC<DeviceDetailDrawerProps> = ({
  device,
  onClose,
  onEdit,
  onDelete,
  onToggleFavorite,
  onCopy,
  onAddCredential,
  onUpdateCredential,
  onDeleteCredential,
}) => {
  const [visibleIds, setVisibleIds] = useState<Record<string, boolean>>({});
  const [confirmDeleteDevice, setConfirmDeleteDevice] = useState(false);
  const [confirmDeleteCredId, setConfirmDeleteCredId] = useState<string | null>(
    null
  );
  const [editingCred, setEditingCred] = useState<CredentialItem | null>(null);
  const [showAddCred, setShowAddCred] = useState(false);
  const [newLabel, setNewLabel] = useState('');
  const [newUsername, setNewUsername] = useState('');
  const [newPassword, setNewPassword] = useState('');

  const handleAddCredSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!newUsername.trim() && !newPassword) return;
    onAddCredential({
      label: newLabel.trim() || 'حساب إضافي',
      username: newUsername.trim(),
      password: newPassword,
    });
    setNewLabel('');
    setNewUsername('');
    setNewPassword('');
    setShowAddCred(false);
  };

  const openHref = ensureUrlScheme(device.url);

  return (
    <div className="fixed inset-0 z-40 flex justify-end bg-slate-950/60 backdrop-blur-xs">
      <div className="flex h-full w-full max-w-lg flex-col border-r border-slate-200 bg-white dark:border-slate-800 dark:bg-[#121A26]">
        <div className="flex items-start justify-between border-b border-slate-200 px-6 py-5 dark:border-slate-800">
          <div className="min-w-0 flex-1 pl-3">
            <h2 className="truncate text-lg font-bold text-slate-900 dark:text-slate-100">
              {device.title}
            </h2>
            <p className="mt-1 text-xs text-slate-500 dark:text-slate-400">
              {CATEGORY_LABELS[device.category]} ({device.category}) ·{' '}
              {formatAccountCountArabic(device.credentials.length)}
            </p>
          </div>
          <div className="flex items-center gap-1.5">
            <button
              type="button"
              onClick={onToggleFavorite}
              title="المفضلة"
              className="flex h-9 w-9 items-center justify-center rounded-lg border border-slate-200 text-slate-500 hover:bg-slate-100 dark:border-slate-700 dark:text-slate-400 dark:hover:bg-slate-800"
            >
              <Star
                className={`h-4 w-4 ${
                  device.isFavorite ? 'fill-amber-400 text-amber-400' : ''
                }`}
              />
            </button>
            <button
              type="button"
              onClick={onClose}
              className="flex h-9 w-9 items-center justify-center rounded-lg text-slate-500 hover:bg-slate-100 dark:text-slate-400 dark:hover:bg-slate-800"
            >
              <X className="h-5 w-5" />
            </button>
          </div>
        </div>

        <div className="flex-1 space-y-5 overflow-y-auto px-6 py-5">
          {/* URL / IP Block */}
          <div className="rounded-xl border border-slate-200 bg-slate-50 p-3.5 dark:border-slate-800 dark:bg-[#0B111A]">
            <div className="mb-1 text-xs text-slate-500 dark:text-slate-400">
              الرابط أو عنوان الـ IP
            </div>
            <div className="flex items-center justify-between gap-2">
              <span className="ltr-text truncate font-mono text-sm font-medium text-slate-900 dark:text-slate-100">
                {device.url}
              </span>
              <button
                type="button"
                onClick={() => onCopy(device.url, 'الرابط')}
                className="flex h-8 w-8 shrink-0 items-center justify-center rounded-lg text-sky-600 hover:bg-sky-50 dark:text-sky-400 dark:hover:bg-slate-800"
                title="نسخ الرابط"
              >
                <Copy className="h-4 w-4" />
              </button>
            </div>
          </div>

          {/* Primary Actions */}
          <div className="flex flex-wrap items-center gap-2.5">
            <a
              href={openHref}
              target="_blank"
              rel="noopener noreferrer"
              className="inline-flex flex-1 items-center justify-center gap-2 rounded-xl bg-sky-500 px-4 py-2.5 text-sm font-semibold text-white whitespace-nowrap transition-colors hover:bg-sky-600"
            >
              <ExternalLink className="h-4 w-4" />
              فتح في المتصفح
            </a>
            <button
              type="button"
              onClick={onEdit}
              className="inline-flex items-center gap-1.5 rounded-xl border border-slate-200 px-3.5 py-2.5 text-sm font-medium text-slate-700 whitespace-nowrap hover:bg-slate-100 dark:border-slate-700 dark:text-slate-300 dark:hover:bg-slate-800"
            >
              <Edit3 className="h-4 w-4" />
              تعديل
            </button>
            <button
              type="button"
              onClick={() => setConfirmDeleteDevice(true)}
              className="inline-flex items-center justify-center rounded-xl border border-rose-500/30 px-3 py-2.5 text-rose-500 hover:bg-rose-500/10"
              title="حذف الجهاز"
            >
              <Trash2 className="h-4 w-4" />
            </button>
          </div>

          {confirmDeleteDevice && (
            <div className="rounded-xl border border-rose-500/40 bg-rose-500/10 p-4">
              <p className="text-sm font-medium text-rose-600 dark:text-rose-300">
                تأكيد حذف «{device.title}» وجميع حساباته نهائياً؟
              </p>
              <div className="mt-3 flex items-center gap-2">
                <button
                  type="button"
                  onClick={onDelete}
                  className="rounded-lg bg-rose-600 px-3.5 py-1.5 text-xs font-semibold text-white hover:bg-rose-700"
                >
                  نعم، احذف نهائياً
                </button>
                <button
                  type="button"
                  onClick={() => setConfirmDeleteDevice(false)}
                  className="rounded-lg border border-slate-300 px-3.5 py-1.5 text-xs font-medium text-slate-700 dark:border-slate-700 dark:text-slate-300"
                >
                  إلغاء
                </button>
              </div>
            </div>
          )}

          {device.notes && (
            <div className="rounded-xl border border-slate-200 bg-slate-50/70 p-3.5 dark:border-slate-800 dark:bg-[#0B111A]">
              <div className="mb-1 text-xs font-medium text-slate-500 dark:text-slate-400">
                ملاحظات الجهاز
              </div>
              <p className="text-sm leading-relaxed text-slate-800 dark:text-slate-200">
                {device.notes}
              </p>
            </div>
          )}

          {/* Credentials List */}
          <div className="border-t border-slate-200 pt-4 dark:border-slate-800">
            <div className="mb-3 flex items-center justify-between">
              <h3 className="text-sm font-bold text-slate-900 dark:text-slate-100">
                الحسابات المرتبطة ({device.credentials.length})
              </h3>
              <button
                type="button"
                onClick={() => setShowAddCred((v) => !v)}
                className="inline-flex items-center gap-1 text-xs font-semibold text-sky-600 hover:text-sky-500 dark:text-sky-400"
              >
                <Plus className="h-3.5 w-3.5" />
                إضافة حساب
              </button>
            </div>

            {showAddCred && (
              <form
                onSubmit={handleAddCredSubmit}
                className="mb-4 space-y-2.5 rounded-xl border border-sky-500/40 bg-slate-50 p-3.5 dark:bg-[#0B111A]"
              >
                <input
                  type="text"
                  value={newLabel}
                  onChange={(e) => setNewLabel(e.target.value)}
                  placeholder="وصف الحساب (مثل: حساب فني، مراقبة)"
                  className="w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-xs text-slate-900 outline-none focus:border-sky-500 dark:border-slate-700 dark:bg-[#121A26] dark:text-slate-100"
                />
                <div className="grid grid-cols-2 gap-2">
                  <input
                    type="text"
                    dir="ltr"
                    value={newUsername}
                    onChange={(e) => setNewUsername(e.target.value)}
                    placeholder="Username"
                    className="rounded-lg border border-slate-300 bg-white px-3 py-2 font-mono text-xs text-slate-900 outline-none focus:border-sky-500 dark:border-slate-700 dark:bg-[#121A26] dark:text-slate-100"
                  />
                  <input
                    type="text"
                    dir="ltr"
                    value={newPassword}
                    onChange={(e) => setNewPassword(e.target.value)}
                    placeholder="Password"
                    className="rounded-lg border border-slate-300 bg-white px-3 py-2 font-mono text-xs text-slate-900 outline-none focus:border-sky-500 dark:border-slate-700 dark:bg-[#121A26] dark:text-slate-100"
                  />
                </div>
                <div className="flex justify-end gap-2">
                  <button
                    type="button"
                    onClick={() => setShowAddCred(false)}
                    className="rounded-lg px-3 py-1.5 text-xs text-slate-500"
                  >
                    إلغاء
                  </button>
                  <button
                    type="submit"
                    className="rounded-lg bg-sky-500 px-3.5 py-1.5 text-xs font-semibold text-white hover:bg-sky-600"
                  >
                    حفظ الحساب
                  </button>
                </div>
              </form>
            )}

            <div className="space-y-3">
              {device.credentials.map((cred) => {
                const isVisible = Boolean(visibleIds[cred.id]);
                const isConfirmingDelete = confirmDeleteCredId === cred.id;
                const isEditing = editingCred?.id === cred.id;

                if (isEditing && editingCred) {
                  return (
                    <form
                      key={cred.id}
                      onSubmit={(e) => {
                        e.preventDefault();
                        if (!editingCred.username.trim() && !editingCred.password) return;
                        onUpdateCredential({
                          ...editingCred,
                          label: editingCred.label.trim() || 'حساب دخول',
                          username: editingCred.username.trim(),
                        });
                        setEditingCred(null);
                      }}
                      className="space-y-2.5 rounded-xl border border-sky-500/40 bg-slate-50 p-4 dark:bg-[#0B111A]"
                    >
                      <div className="text-xs font-semibold text-sky-500">
                        تعديل الحساب
                      </div>
                      <input
                        type="text"
                        value={editingCred.label}
                        onChange={(e) =>
                          setEditingCred({ ...editingCred, label: e.target.value })
                        }
                        placeholder="وصف الحساب"
                        className="w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-xs text-slate-900 outline-none focus:border-sky-500 dark:border-slate-700 dark:bg-[#121A26] dark:text-slate-100"
                      />
                      <div className="grid grid-cols-2 gap-2">
                        <input
                          type="text"
                          dir="ltr"
                          value={editingCred.username}
                          onChange={(e) =>
                            setEditingCred({
                              ...editingCred,
                              username: e.target.value,
                            })
                          }
                          placeholder="Username"
                          className="rounded-lg border border-slate-300 bg-white px-3 py-2 font-mono text-xs text-slate-900 outline-none focus:border-sky-500 dark:border-slate-700 dark:bg-[#121A26] dark:text-slate-100"
                        />
                        <input
                          type="text"
                          dir="ltr"
                          value={editingCred.password}
                          onChange={(e) =>
                            setEditingCred({
                              ...editingCred,
                              password: e.target.value,
                            })
                          }
                          placeholder="Password"
                          className="rounded-lg border border-slate-300 bg-white px-3 py-2 font-mono text-xs text-slate-900 outline-none focus:border-sky-500 dark:border-slate-700 dark:bg-[#121A26] dark:text-slate-100"
                        />
                      </div>
                      <div className="flex justify-end gap-2">
                        <button
                          type="button"
                          onClick={() => setEditingCred(null)}
                          className="rounded-lg px-3 py-1.5 text-xs text-slate-500"
                        >
                          إلغاء
                        </button>
                        <button
                          type="submit"
                          className="rounded-lg bg-sky-500 px-3.5 py-1.5 text-xs font-semibold text-white hover:bg-sky-600"
                        >
                          حفظ التعديل
                        </button>
                      </div>
                    </form>
                  );
                }

                return (
                  <div
                    key={cred.id}
                    className="rounded-xl border border-slate-200 bg-slate-50 p-4 dark:border-slate-800 dark:bg-[#0B111A]"
                  >
                    <div className="mb-3 flex items-center justify-between">
                      <span className="text-xs font-semibold text-sky-600 dark:text-sky-400">
                        {cred.label || 'حساب دخول'}
                      </span>
                      {!isConfirmingDelete ? (
                        <div className="flex items-center gap-2">
                          <button
                            type="button"
                            onClick={() => setEditingCred(cred)}
                            className="text-slate-400 hover:text-sky-500"
                            title="تعديل الحساب"
                          >
                            <Edit3 className="h-3.5 w-3.5" />
                          </button>
                          <button
                            type="button"
                            onClick={() => setConfirmDeleteCredId(cred.id)}
                            className="text-slate-400 hover:text-rose-500"
                            title="حذف الحساب"
                          >
                            <Trash2 className="h-3.5 w-3.5" />
                          </button>
                        </div>
                      ) : (
                        <div className="flex items-center gap-2 text-xs">
                          <button
                            type="button"
                            onClick={() => {
                              onDeleteCredential(cred.id);
                              setConfirmDeleteCredId(null);
                            }}
                            className="font-semibold text-rose-500"
                          >
                            تأكيد الحذف
                          </button>
                          <button
                            type="button"
                            onClick={() => setConfirmDeleteCredId(null)}
                            className="text-slate-400"
                          >
                            إلغاء
                          </button>
                        </div>
                      )}
                    </div>

                    {/* Username */}
                    <div className="mb-2.5 flex items-center justify-between rounded-lg border border-slate-200 bg-white px-3 py-2 dark:border-slate-800 dark:bg-[#121A26]">
                      <div className="min-w-0">
                        <div className="text-[11px] text-slate-500 dark:text-slate-400">
                          اسم المستخدم
                        </div>
                        <div className="ltr-text truncate font-mono text-sm font-medium text-slate-900 dark:text-slate-100">
                          {cred.username || '—'}
                        </div>
                      </div>
                      <button
                        type="button"
                        onClick={() => onCopy(cred.username, 'اسم المستخدم')}
                        className="flex h-8 w-8 shrink-0 items-center justify-center rounded-lg text-sky-600 hover:bg-sky-50 dark:text-sky-400 dark:hover:bg-slate-800"
                        title="نسخ اسم المستخدم"
                      >
                        <Copy className="h-4 w-4" />
                      </button>
                    </div>

                    {/* Password */}
                    <div className="flex items-center justify-between rounded-lg border border-slate-200 bg-white px-3 py-2 dark:border-slate-800 dark:bg-[#121A26]">
                      <div className="min-w-0 flex-1">
                        <div className="text-[11px] text-slate-500 dark:text-slate-400">
                          كلمة المرور
                        </div>
                        <div className="ltr-text truncate font-mono text-sm font-medium text-slate-900 dark:text-slate-100">
                          {isVisible ? cred.password : '••••••••'}
                        </div>
                      </div>
                      <div className="flex items-center gap-1">
                        <button
                          type="button"
                          onClick={() =>
                            setVisibleIds((p) => ({
                              ...p,
                              [cred.id]: !isVisible,
                            }))
                          }
                          className="flex h-8 w-8 items-center justify-center rounded-lg text-slate-500 hover:bg-slate-100 dark:text-slate-400 dark:hover:bg-slate-800"
                          title={isVisible ? 'إخفاء كلمة المرور' : 'إظهار كلمة المرور'}
                        >
                          {isVisible ? (
                            <EyeOff className="h-4 w-4" />
                          ) : (
                            <Eye className="h-4 w-4" />
                          )}
                        </button>
                        <button
                          type="button"
                          onClick={() => onCopy(cred.password, 'كلمة المرور')}
                          className="flex h-8 w-8 items-center justify-center rounded-lg text-sky-600 hover:bg-sky-50 dark:text-sky-400 dark:hover:bg-slate-800"
                          title="نسخ كلمة المرور"
                        >
                          <Copy className="h-4 w-4" />
                        </button>
                      </div>
                    </div>
                  </div>
                );
              })}

              {device.credentials.length === 0 && (
                <p className="py-4 text-center text-sm text-slate-500 dark:text-slate-400">
                  لا توجد حسابات مسجلة لهذا الجهاز بعد.
                </p>
              )}
            </div>
          </div>
        </div>
      </div>
    </div>
  );
};

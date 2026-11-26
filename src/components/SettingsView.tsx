import React, { useRef, useState } from 'react';
import {
  Download,
  KeyRound,
  Lock,
  Moon,
  ShieldCheck,
  Sun,
  Upload,
} from 'lucide-react';
import { DeviceItem } from '../types/vault';
import {
  parseVaultJsonBackup,
  serializeVaultToJson,
} from '../utils/csvAndBackup';

interface SettingsViewProps {
  devices: DeviceItem[];
  isDarkMode: boolean;
  isLockEnabled: boolean;
  hasPin: boolean;
  onToggleDarkMode: (dark: boolean) => void;
  onToggleLock: (enabled: boolean) => void;
  onSavePin: (pin: string) => void;
  onRestoreDevices: (devices: DeviceItem[]) => void;
  onNotify: (msg: string) => void;
}

export const SettingsView: React.FC<SettingsViewProps> = ({
  devices,
  isDarkMode,
  isLockEnabled,
  hasPin,
  onToggleDarkMode,
  onToggleLock,
  onSavePin,
  onRestoreDevices,
  onNotify,
}) => {
  const jsonInputRef = useRef<HTMLInputElement>(null);
  const [pinInput, setPinInput] = useState('');
  const [confirmPinInput, setConfirmPinInput] = useState('');
  const [showPinForm, setShowPinForm] = useState(false);

  const handleExportJson = () => {
    const json = serializeVaultToJson(devices);
    const blob = new Blob([json], { type: 'application/json;charset=utf-8' });
    const url = URL.createObjectURL(blob);
    const link = document.createElement('a');
    const stamp = new Date().toISOString().slice(0, 10).replace(/-/g, '');
    link.href = url;
    link.download = `alkamel_vault_${stamp}.json`;
    document.body.appendChild(link);
    link.click();
    document.body.removeChild(link);
    URL.revokeObjectURL(url);
    onNotify(`تم تصدير النسخة الاحتياطية JSON (${devices.length} جهاز)`);
  };

  const handleImportJson = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    const reader = new FileReader();
    reader.onload = () => {
      try {
        const imported = parseVaultJsonBackup(String(reader.result ?? ''));
        const accountsCount = imported.reduce(
          (sum, d) => sum + d.credentials.length,
          0
        );
        onRestoreDevices(imported);
        onNotify(
          `تمت استعادة ${imported.length} جهاز و ${accountsCount} حساب من نسخة JSON بنجاح`
        );
      } catch {
        onNotify('ملف JSON غير صالح أو تالف');
      }
    };
    reader.readAsText(file, 'utf-8');
    e.target.value = '';
  };

  const handlePinSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!/^\d{4}$/.test(pinInput)) {
      onNotify('يجب إدخال رمز PIN مكون من 4 أرقام بالضبط');
      return;
    }
    if (pinInput !== confirmPinInput) {
      onNotify('رمزا الـ PIN غير متطابقين');
      return;
    }
    onSavePin(pinInput);
    setPinInput('');
    setConfirmPinInput('');
    setShowPinForm(false);
  };

  return (
    <div className="max-w-3xl space-y-5">
      <input
        ref={jsonInputRef}
        type="file"
        accept=".json,application/json"
        onChange={handleImportJson}
        className="hidden"
      />

      {/* Appearance */}
      <div className="rounded-2xl border border-slate-200 bg-white p-6 dark:border-slate-800 dark:bg-[#121A26]">
        <h3 className="text-sm font-bold text-sky-600 dark:text-sky-400">
          المظهر والواجهة
        </h3>
        <div className="mt-4 flex items-center justify-between gap-4">
          <div className="flex items-center gap-3">
            {isDarkMode ? (
              <Moon className="h-5 w-5 text-sky-400" />
            ) : (
              <Sun className="h-5 w-5 text-amber-500" />
            )}
            <div>
              <div className="text-sm font-semibold text-slate-900 dark:text-slate-100">
                الوضع الداكن (Dark Mode)
              </div>
              <div className="text-xs text-slate-500 dark:text-slate-400">
                الوضع الافتراضي المريح لإدارة الشبكات مع إمكانية التبديل للفاتح
              </div>
            </div>
          </div>
          <button
            type="button"
            onClick={() => onToggleDarkMode(!isDarkMode)}
            className="rounded-xl border border-slate-200 px-3.5 py-2 text-xs font-semibold text-slate-700 hover:bg-slate-100 dark:border-slate-700 dark:text-slate-200 dark:hover:bg-slate-800"
          >
            {isDarkMode ? 'تبديل للفاتح' : 'تبديل للداكن'}
          </button>
        </div>
      </div>

      {/* Security & PIN */}
      <div className="rounded-2xl border border-slate-200 bg-white p-6 dark:border-slate-800 dark:bg-[#121A26]">
        <h3 className="text-sm font-bold text-sky-600 dark:text-sky-400">
          الحماية وقفل الخزنة
        </h3>

        <div className="mt-4 flex items-center justify-between gap-4">
          <div className="flex items-center gap-3">
            <Lock className="h-5 w-5 text-sky-500" />
            <div>
              <div className="text-sm font-semibold text-slate-900 dark:text-slate-100">
                قفل الخزنة برمز PIN (4 أرقام)
              </div>
              <div className="text-xs text-slate-500 dark:text-slate-400">
                {isLockEnabled
                  ? 'مفعّل — يُطلب الرمز عند فتح الخزنة (وفي تطبيق أندرويد يدعم البصمة BiometricPrompt أيضاً)'
                  : 'غير مفعّل حالياً'}
              </div>
            </div>
          </div>
          <div className="flex items-center gap-2">
            {hasPin && (
              <button
                type="button"
                onClick={() => onToggleLock(!isLockEnabled)}
                className={`rounded-xl px-3.5 py-2 text-xs font-semibold whitespace-nowrap ${
                  isLockEnabled
                    ? 'bg-emerald-600 text-white hover:bg-emerald-700'
                    : 'border border-slate-200 text-slate-700 dark:border-slate-700 dark:text-slate-300'
                }`}
              >
                {isLockEnabled ? 'مفعّل' : 'تفعيل'}
              </button>
            )}
            <button
              type="button"
              onClick={() => setShowPinForm((v) => !v)}
              className="inline-flex items-center gap-1.5 rounded-xl border border-slate-200 px-3.5 py-2 text-xs font-semibold text-slate-700 whitespace-nowrap hover:bg-slate-100 dark:border-slate-700 dark:text-slate-200 dark:hover:bg-slate-800"
            >
              <KeyRound className="h-3.5 w-3.5" />
              {hasPin ? 'تغيير PIN' : 'تعيين PIN'}
            </button>
          </div>
        </div>

        {showPinForm && (
          <form
            onSubmit={handlePinSubmit}
            className="mt-4 grid grid-cols-1 gap-3 border-t border-slate-200 pt-4 sm:grid-cols-3 dark:border-slate-800"
          >
            <input
              type="password"
              inputMode="numeric"
              maxLength={4}
              dir="ltr"
              value={pinInput}
              onChange={(e) => setPinInput(e.target.value.replace(/\D/g, ''))}
              placeholder="رمز PIN (4 أرقام)"
              className="rounded-xl border border-slate-300 bg-slate-50 px-3 py-2 font-mono text-sm outline-none focus:border-sky-500 dark:border-slate-700 dark:bg-[#0B111A]"
            />
            <input
              type="password"
              inputMode="numeric"
              maxLength={4}
              dir="ltr"
              value={confirmPinInput}
              onChange={(e) =>
                setConfirmPinInput(e.target.value.replace(/\D/g, ''))
              }
              placeholder="تأكيد الرمز"
              className="rounded-xl border border-slate-300 bg-slate-50 px-3 py-2 font-mono text-sm outline-none focus:border-sky-500 dark:border-slate-700 dark:bg-[#0B111A]"
            />
            <button
              type="submit"
              className="rounded-xl bg-sky-500 px-4 py-2 text-xs font-semibold text-white hover:bg-sky-600"
            >
              حفظ وتفعيل القفل
            </button>
          </form>
        )}
      </div>

      {/* Backup & Restore */}
      <div className="rounded-2xl border border-slate-200 bg-white p-6 dark:border-slate-800 dark:bg-[#121A26]">
        <h3 className="text-sm font-bold text-sky-600 dark:text-sky-400">
          النسخ الاحتياطي والاستعادة (متوافق 100% مع تطبيق أندرويد)
        </h3>
        <p className="mt-1.5 text-xs leading-relaxed text-slate-500 dark:text-slate-400">
          ملفات النسخ الاحتياطي JSON المُصدّرة هنا مطابقة تماماً لمخطط{' '}
          <span className="ltr-text font-mono">BackupManager.kt</span> في تطبيق أندرويد ويمكن استعادتها مباشرة على الهاتف عبر Storage Access Framework، بالإضافة إلى دعم ملفات قاعدة البيانات{' '}
          <span className="ltr-text font-mono">alkamel_vault.db</span> داخل تطبيق أندرويد.
        </p>

        <div className="mt-4 flex flex-wrap gap-3">
          <button
            type="button"
            onClick={handleExportJson}
            className="inline-flex items-center gap-2 rounded-xl bg-sky-500 px-4 py-2.5 text-xs font-semibold text-white whitespace-nowrap hover:bg-sky-600"
          >
            <Download className="h-4 w-4" />
            تصدير نسخة JSON
          </button>
          <button
            type="button"
            onClick={() => jsonInputRef.current?.click()}
            className="inline-flex items-center gap-2 rounded-xl border border-slate-200 px-4 py-2.5 text-xs font-semibold text-slate-700 whitespace-nowrap hover:bg-slate-100 dark:border-slate-700 dark:text-slate-200 dark:hover:bg-slate-800"
          >
            <Upload className="h-4 w-4" />
            استيراد واستعادة JSON
          </button>
        </div>
      </div>

      {/* Android Autofill & Build Summary */}
      <div className="rounded-2xl border border-slate-200 bg-white p-6 dark:border-slate-800 dark:bg-[#121A26]">
        <div className="flex items-start gap-3">
          <ShieldCheck className="mt-0.5 h-5 w-5 shrink-0 text-emerald-500" />
          <div>
            <h3 className="text-sm font-bold text-slate-900 dark:text-slate-100">
              جاهزية مشروع أندرويد للبناء على GitHub Actions
            </h3>
            <p className="mt-1 text-xs leading-relaxed text-slate-500 dark:text-slate-400">
              تم تضمين خدمة{' '}
              <span className="ltr-text font-mono">VaultAutofillService</span>{' '}
              في <span className="ltr-text font-mono">AndroidManifest.xml</span>{' '}
              وملف <span className="ltr-text font-mono">.github/workflows/build-android.yml</span>{' '}
              المضبوط لإنتاج <span className="ltr-text font-mono">AlkamelNetworkVault-debug.apk</span>{' '}
              و <span className="ltr-text font-mono">AlkamelNetworkVault-release.apk</span>{' '}
              الموقّع تلقائياً مع <span className="ltr-text font-mono">retention-days: 3</span>.
            </p>
          </div>
        </div>
      </div>
    </div>
  );
};

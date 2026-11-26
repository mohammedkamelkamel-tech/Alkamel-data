import React, { useState } from 'react';
import { Delete, Shield } from 'lucide-react';

interface PinLockScreenProps {
  onVerifyPin: (pin: string) => boolean;
}

export const PinLockScreen: React.FC<PinLockScreenProps> = ({ onVerifyPin }) => {
  const [entered, setEntered] = useState('');
  const [error, setError] = useState('');

  const handleDigit = (d: string) => {
    if (entered.length >= 4) return;
    setError('');
    const next = entered + d;
    setEntered(next);
    if (next.length === 4) {
      const ok = onVerifyPin(next);
      if (!ok) {
        setError('رمز PIN غير صحيح، حاول مرة أخرى');
        setEntered('');
      }
    }
  };

  return (
    <div className="flex min-h-screen flex-col items-center justify-center bg-slate-50 p-6 dark:bg-[#0B111A]">
      <div className="w-full max-w-sm rounded-2xl border border-slate-200 bg-white p-8 text-center dark:border-slate-800 dark:bg-[#121A26]">
        <div className="mx-auto flex h-14 w-14 items-center justify-center rounded-2xl bg-sky-500/15 text-sky-500">
          <Shield className="h-7 w-7" />
        </div>
        <h1 className="mt-4 text-xl font-bold text-slate-900 dark:text-slate-100">
          الكامل-خزنة الشبكة
        </h1>
        <p className="mt-1 text-xs text-slate-500 dark:text-slate-400">
          أدخل رمز PIN المكون من 4 أرقام لفتح الخزنة
        </p>

        <div
          dir="ltr"
          className="mt-6 flex items-center justify-center gap-4"
        >
          {[0, 1, 2, 3].map((i) => (
            <div
              key={i}
              className={`h-3.5 w-3.5 rounded-full transition-colors ${
                i < entered.length
                  ? 'bg-sky-500'
                  : 'bg-slate-200 dark:bg-slate-700'
              }`}
            />
          ))}
        </div>

        <div className="mt-3 min-h-5 text-xs font-medium text-rose-500">
          {error}
        </div>

        <div
          dir="ltr"
          className="mt-4 grid grid-cols-3 gap-3"
        >
          {['1', '2', '3', '4', '5', '6', '7', '8', '9'].map((digit) => (
            <button
              key={digit}
              type="button"
              onClick={() => handleDigit(digit)}
              className="flex h-14 items-center justify-center rounded-xl border border-slate-200 bg-slate-50 font-mono text-lg font-semibold text-slate-900 transition-colors hover:bg-slate-100 dark:border-slate-800 dark:bg-[#0B111A] dark:text-slate-100 dark:hover:bg-slate-800"
            >
              {digit}
            </button>
          ))}
          <div />
          <button
            type="button"
            onClick={() => handleDigit('0')}
            className="flex h-14 items-center justify-center rounded-xl border border-slate-200 bg-slate-50 font-mono text-lg font-semibold text-slate-900 transition-colors hover:bg-slate-100 dark:border-slate-800 dark:bg-[#0B111A] dark:text-slate-100 dark:hover:bg-slate-800"
          >
            0
          </button>
          <button
            type="button"
            onClick={() => setEntered((p) => p.slice(0, -1))}
            className="flex h-14 items-center justify-center rounded-xl border border-slate-200 bg-slate-100 text-slate-700 transition-colors hover:bg-slate-200 dark:border-slate-800 dark:bg-slate-800/70 dark:text-slate-300 dark:hover:bg-slate-800"
            title="حذف"
          >
            <Delete className="h-5 w-5" />
          </button>
        </div>
      </div>
    </div>
  );
};

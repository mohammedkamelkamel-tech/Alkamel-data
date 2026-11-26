import React, { useMemo, useState } from 'react';
import {
  Check,
  Copy,
  Download,
  FileCode2,
  FolderOpen,
  Search,
} from 'lucide-react';
import {
  ANDROID_PROJECT_FILES,
  downloadAndroidProjectZip,
} from '../utils/androidProjectFiles';

interface AndroidProjectViewProps {
  onNotify: (msg: string) => void;
}

export const AndroidProjectView: React.FC<AndroidProjectViewProps> = ({
  onNotify,
}) => {
  const [selectedPath, setSelectedPath] = useState<string>(
    ANDROID_PROJECT_FILES.find((f) =>
      f.path.endsWith('build-android.yml')
    )?.path ??
      ANDROID_PROJECT_FILES[0]?.path ??
      ''
  );
  const [fileQuery, setFileQuery] = useState('');
  const [downloading, setDownloading] = useState(false);
  const [copiedPath, setCopiedPath] = useState<string | null>(null);

  const filteredFiles = useMemo(() => {
    const q = fileQuery.trim().toLowerCase();
    if (!q) return ANDROID_PROJECT_FILES;
    return ANDROID_PROJECT_FILES.filter((f) =>
      f.path.toLowerCase().includes(q)
    );
  }, [fileQuery]);

  const activeFile = useMemo(
    () =>
      ANDROID_PROJECT_FILES.find((f) => f.path === selectedPath) ??
      filteredFiles[0] ??
      null,
    [selectedPath, filteredFiles]
  );

  const handleDownloadZip = async () => {
    try {
      setDownloading(true);
      await downloadAndroidProjectZip();
      onNotify('تم تنزيل مشروع أندرويد الكامل Alkamel-Network-Vault-Android.zip');
    } catch {
      onNotify('تعذر إنشاء أرشيف المشروع');
    } finally {
      setDownloading(false);
    }
  };

  const handleCopyCode = async () => {
    if (!activeFile) return;
    try {
      await navigator.clipboard.writeText(activeFile.content);
      setCopiedPath(activeFile.path);
      onNotify(`تم نسخ محتوى ${activeFile.name}`);
      setTimeout(() => setCopiedPath(null), 1500);
    } catch {
      onNotify('تعذر النسخ إلى الحافظة');
    }
  };

  const kotlinCount = ANDROID_PROJECT_FILES.filter((f) =>
    f.path.endsWith('.kt')
  ).length;

  return (
    <div className="space-y-5">
      {/* Header summary bar */}
      <div className="flex flex-col justify-between gap-4 rounded-2xl border border-slate-200 bg-white p-5 sm:flex-row sm:items-center dark:border-slate-800 dark:bg-[#121A26]">
        <div>
          <h2 className="text-lg font-bold text-slate-900 dark:text-slate-100">
            مشروع أندرويد الكامل — com.alkamel.networkvault
          </h2>
          <p className="mt-1 text-xs text-slate-500 dark:text-slate-400 tabular-nums">
            {ANDROID_PROJECT_FILES.length} ملف إنتاجي جاهز · {kotlinCount} ملف Kotlin · Room KSP · Compose Material 3 · AutofillService · GitHub Actions APK
          </p>
        </div>

        <button
          type="button"
          disabled={downloading}
          onClick={handleDownloadZip}
          className="inline-flex shrink-0 items-center justify-center gap-2 rounded-xl bg-sky-500 px-4 py-2.5 text-sm font-semibold text-white whitespace-nowrap transition-colors hover:bg-sky-600 disabled:opacity-50"
        >
          <Download className="h-4 w-4" />
          {downloading ? 'جارٍ تجهيز الأرشيف...' : 'تحميل مشروع أندرويد (ZIP)'}
        </button>
      </div>

      {/* Split IDE Explorer */}
      <div className="grid grid-cols-1 overflow-hidden rounded-2xl border border-slate-200 bg-white lg:grid-cols-12 dark:border-slate-800 dark:bg-[#121A26]">
        {/* File Tree */}
        <div className="flex max-h-[640px] flex-col border-b border-slate-200 lg:col-span-4 lg:border-b-0 lg:border-l dark:border-slate-800">
          <div className="border-b border-slate-200 p-3 dark:border-slate-800">
            <div className="relative">
              <Search className="pointer-events-none absolute top-1/2 right-3 h-4 w-4 -translate-y-1/2 text-slate-400" />
              <input
                type="text"
                value={fileQuery}
                onChange={(e) => setFileQuery(e.target.value)}
                placeholder="تصفية الملفات..."
                className="w-full rounded-lg border border-slate-200 bg-slate-50 py-2 pr-9 pl-3 text-xs text-slate-900 outline-none focus:border-sky-500 dark:border-slate-700 dark:bg-[#0B111A] dark:text-slate-100"
              />
            </div>
          </div>

          <div className="flex-1 divide-y divide-slate-100 overflow-y-auto dark:divide-slate-800/60">
            {filteredFiles.map((file) => {
              const isSelected = activeFile?.path === file.path;
              return (
                <button
                  key={file.path}
                  type="button"
                  onClick={() => setSelectedPath(file.path)}
                  className={`flex w-full items-start gap-2.5 px-3.5 py-2.5 text-right transition-colors ${
                    isSelected
                      ? 'bg-sky-500/10 text-sky-600 dark:text-sky-400'
                      : 'text-slate-700 hover:bg-slate-50 dark:text-slate-300 dark:hover:bg-slate-800/40'
                  }`}
                >
                  <FileCode2 className="mt-0.5 h-4 w-4 shrink-0 opacity-75" />
                  <div className="min-w-0 flex-1">
                    <div className="ltr-text truncate text-left font-mono text-xs font-semibold">
                      {file.name}
                    </div>
                    <div className="ltr-text truncate text-left font-mono text-[11px] text-slate-400">
                      {file.folder}
                    </div>
                  </div>
                </button>
              );
            })}
          </div>
        </div>

        {/* Code Viewer */}
        <div className="flex max-h-[640px] flex-col lg:col-span-8">
          {activeFile ? (
            <>
              <div className="flex items-center justify-between gap-3 border-b border-slate-200 px-4 py-3 dark:border-slate-800">
                <div className="flex min-w-0 items-center gap-2">
                  <FolderOpen className="h-4 w-4 shrink-0 text-sky-500" />
                  <span className="ltr-text truncate font-mono text-xs font-medium text-slate-800 dark:text-slate-200">
                    {activeFile.path}
                  </span>
                </div>
                <div className="flex shrink-0 items-center gap-3">
                  <span className="text-xs text-slate-400">
                    {activeFile.language} ·{' '}
                    <span className="tabular-nums">
                      {activeFile.content.split('\n').length} سطر
                    </span>
                  </span>
                  <button
                    type="button"
                    onClick={handleCopyCode}
                    className="inline-flex items-center gap-1.5 rounded-lg border border-slate-200 px-2.5 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-100 dark:border-slate-700 dark:text-slate-300 dark:hover:bg-slate-800"
                  >
                    {copiedPath === activeFile.path ? (
                      <Check className="h-3.5 w-3.5 text-emerald-500" />
                    ) : (
                      <Copy className="h-3.5 w-3.5" />
                    )}
                    نسخ
                  </button>
                </div>
              </div>

              <div
                dir="ltr"
                className="flex-1 overflow-auto bg-[#0D131D] p-4 font-mono text-xs leading-6 text-slate-200"
              >
                <pre className="whitespace-pre">{activeFile.content}</pre>
              </div>
            </>
          ) : (
            <div className="flex flex-1 items-center justify-center p-8 text-sm text-slate-500">
              اختر ملفاً لعرض الكود المصدري
            </div>
          )}
        </div>
      </div>
    </div>
  );
};

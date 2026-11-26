import JSZip from 'jszip';

export interface ProjectSourceFile {
  path: string;
  name: string;
  folder: string;
  language: string;
  content: string;
}

const rawModules = import.meta.glob(
  [
    '/settings.gradle.kts',
    '/build.gradle.kts',
    '/gradle.properties',
    '/gradle/libs.versions.toml',
    '/gradle/wrapper/gradle-wrapper.properties',
    '/app/build.gradle.kts',
    '/app/proguard-rules.pro',
    '/app/src/main/AndroidManifest.xml',
    '/app/src/main/java/**/*.kt',
    '/app/src/main/res/**/*.xml',
    '/.github/workflows/build-android.yml',
    '/README.md',
  ],
  {
    query: '?raw',
    import: 'default',
    eager: true,
  }
) as Record<string, string>;

function detectLanguage(path: string): string {
  if (path.endsWith('.kt')) return 'Kotlin';
  if (path.endsWith('.kts')) return 'Kotlin DSL';
  if (path.endsWith('.xml')) return 'XML';
  if (path.endsWith('.yml') || path.endsWith('.yaml')) return 'GitHub YAML';
  if (path.endsWith('.toml')) return 'TOML';
  if (path.endsWith('.pro')) return 'ProGuard';
  if (path.endsWith('.properties')) return 'Properties';
  if (path.endsWith('.md')) return 'Markdown';
  return 'Text';
}

export const ANDROID_PROJECT_FILES: ProjectSourceFile[] = Object.entries(rawModules)
  .map(([fullPath, content]) => {
    const cleanPath = fullPath.replace(/^\//, '');
    const parts = cleanPath.split('/');
    const name = parts[parts.length - 1];
    const folder = parts.length > 1 ? parts.slice(0, -1).join('/') : 'root';
    return {
      path: cleanPath,
      name,
      folder,
      language: detectLanguage(cleanPath),
      content: typeof content === 'string' ? content : '',
    };
  })
  .sort((a, b) => a.path.localeCompare(b.path));

const ANDROID_GITIGNORE = `*.iml
.gradle
/local.properties
/.idea
.DS_Store
/build
/app/build
/captures
.externalNativeBuild
.cxx
*.keystore
*.jks
release-apks/
`;

export async function downloadAndroidProjectZip(): Promise<void> {
  const zip = new JSZip();
  for (const file of ANDROID_PROJECT_FILES) {
    zip.file(file.path, file.content);
  }
  zip.file('.gitignore', ANDROID_GITIGNORE);

  const blob = await zip.generateAsync({ type: 'blob' });
  const url = URL.createObjectURL(blob);
  const link = document.createElement('a');
  link.href = url;
  link.download = 'Alkamel-Network-Vault-Android.zip';
  document.body.appendChild(link);
  link.click();
  document.body.removeChild(link);
  URL.revokeObjectURL(url);
}

import { useState } from 'react';
import { Download, Smartphone, X } from 'lucide-react';
import { usePWAInstall } from '../hooks/usePWAInstall';

interface PWAInstallButtonProps {
  variant?: 'primary' | 'secondary';
  className?: string;
}

export function PWAInstallButton({
  variant = 'secondary',
  className = '',
}: PWAInstallButtonProps) {
  const { isInstallable, isInstalled, isIOS, install } = usePWAInstall();
  const [showGuide, setShowGuide] = useState(false);

  if (isInstalled) {
    return null;
  }

  const handleClick = async () => {
    if (isInstallable) {
      await install();
      return;
    }
    setShowGuide(true);
  };

  const baseStyles =
    variant === 'primary'
      ? 'bg-[#E5A93C] text-[#070709] hover:bg-[#F0B952]'
      : 'border border-white/[0.14] bg-white/[0.05] text-[#F4F4F6] hover:bg-white/[0.11]';

  return (
    <>
      <button
        type="button"
        onClick={handleClick}
        className={`inline-flex h-11 items-center justify-center gap-2 rounded-lg px-5 text-sm font-semibold transition-colors whitespace-nowrap shrink-0 cursor-pointer ${baseStyles} ${className}`}
      >
        {isInstallable ? <Download className="h-4 w-4" /> : <Smartphone className="h-4 w-4" />}
        {isInstallable ? 'Install on Android' : isIOS ? 'Install on iPhone' : 'Install Android App'}
      </button>

      {showGuide && (
        <div
          className="fixed inset-0 z-[60] flex items-center justify-center bg-black/80 backdrop-blur-md p-4"
          role="dialog"
          aria-modal="true"
          aria-labelledby="pwa-install-guide-title"
          onClick={() => setShowGuide(false)}
        >
          <div
            className="w-full max-w-md rounded-2xl border border-white/[0.1] bg-[#0E0F14] p-6 shadow-2xl"
            onClick={(e) => e.stopPropagation()}
          >
            <div className="flex items-start justify-between gap-4">
              <h3
                id="pwa-install-guide-title"
                className="font-display text-lg font-semibold text-[#F4F4F6]"
              >
                {isIOS ? 'Install ReelFin on iOS' : 'Install ReelFin on Android'}
              </h3>
              <button
                type="button"
                aria-label="Close installation guide"
                onClick={() => setShowGuide(false)}
                className="flex h-8 w-8 items-center justify-center rounded-lg text-[#9498A8] hover:bg-white/10 hover:text-[#F4F4F6] cursor-pointer"
              >
                <X className="h-4 w-4" />
              </button>
            </div>

            {isIOS ? (
              <ol className="mt-4 space-y-2.5 text-sm text-[#C7C9D3] list-decimal pl-5">
                <li>Open ReelFin directly in Safari on your iPhone or iPad.</li>
                <li>Tap the Share button in the Safari toolbar.</li>
                <li>Select Add to Home Screen to launch fullscreen without browser bars.</li>
              </ol>
            ) : (
              <div className="mt-4 space-y-4 text-sm text-[#C7C9D3]">
                <div>
                  <p className="font-medium text-[#F4F4F6]">Option 1: Instant Android Install (Chrome)</p>
                  <ol className="mt-1.5 space-y-1.5 text-xs text-[#9498A8] list-decimal pl-4 leading-relaxed">
                    <li>Open the shared app URL in Chrome on your Android phone.</li>
                    <li>Tap the Chrome menu (⋮) and choose Install app (or Add to Home screen).</li>
                    <li>ReelFin launches as a standalone full-screen Android app with its home icon.</li>
                  </ol>
                </div>
                <div className="border-t border-white/[0.08] pt-3.5">
                  <p className="font-medium text-[#F4F4F6]">Option 2: Native APK (Kotlin + ExoPlayer)</p>
                  <p className="mt-1 text-xs text-[#9498A8] leading-relaxed">
                    Export this project and open the <span className="font-mono text-[#E5A93C]">android-app/</span> folder in Android Studio to compile a native Kotlin + Jetpack Compose + Media3 ExoPlayer APK with LAN Jellyfin support.
                  </p>
                </div>
              </div>
            )}

            <button
              type="button"
              onClick={() => setShowGuide(false)}
              className="mt-5 h-11 w-full rounded-lg bg-[#E5A93C] text-sm font-semibold text-[#070709] hover:bg-[#F0B952] cursor-pointer"
            >
              Got It
            </button>
          </div>
        </div>
      )}
    </>
  );
}

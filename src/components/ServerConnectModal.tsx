import { useEffect, useRef, useState } from 'react';
import { Check, KeyRound, LogOut, QrCode, Server, Smartphone, X } from 'lucide-react';
import {
  authenticateByName,
  initiateQuickConnect,
  pingServer,
  pollQuickConnect,
} from '../services/jellyfinApi';
import type { QuickConnectSession, ServerConnection, ServerPublicInfo } from '../types/jellyfin';
import { PWAInstallButton } from './PWAInstallButton';

interface ServerConnectModalProps {
  isOpen: boolean;
  connection: ServerConnection;
  onClose: () => void;
  onConnected: (conn: ServerConnection) => void;
  onUseDemo: () => void;
}

const LAST_SERVER_KEY = 'reelfin_last_server_url';
const LAST_USER_KEY = 'reelfin_last_username';

export function ServerConnectModal({
  isOpen,
  connection,
  onClose,
  onConnected,
  onUseDemo,
}: ServerConnectModalProps) {
  const [authTab, setAuthTab] = useState<'password' | 'quickconnect' | 'android'>('password');
  const [serverUrl, setServerUrl] = useState(() => {
    try {
      return localStorage.getItem(LAST_SERVER_KEY) || '';
    } catch {
      return '';
    }
  });
  const [username, setUsername] = useState(() => {
    try {
      return localStorage.getItem(LAST_USER_KEY) || '';
    } catch {
      return '';
    }
  });
  const [password, setPassword] = useState('');
  const [serverInfo, setServerInfo] = useState<ServerPublicInfo | null>(null);
  const [qcSession, setQcSession] = useState<QuickConnectSession | null>(null);
  const [qcNormalizedUrl, setQcNormalizedUrl] = useState('');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const pollTimerRef = useRef<number | null>(null);

  useEffect(() => {
    if (!isOpen) {
      if (pollTimerRef.current) {
        window.clearInterval(pollTimerRef.current);
        pollTimerRef.current = null;
      }
      setQcSession(null);
      setError(null);
      return;
    }

    const onKeyDown = (e: KeyboardEvent) => {
      if (e.key === 'Escape') onClose();
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [isOpen, onClose]);

  // Poll Quick Connect approval every 3 seconds when active
  useEffect(() => {
    if (!qcSession || !serverInfo || !qcNormalizedUrl) return;

    pollTimerRef.current = window.setInterval(async () => {
      try {
        const conn = await pollQuickConnect(qcNormalizedUrl, qcSession.secret, serverInfo);
        if (conn) {
          if (pollTimerRef.current) window.clearInterval(pollTimerRef.current);
          try {
            localStorage.setItem(LAST_SERVER_KEY, conn.serverUrl);
            localStorage.setItem(LAST_USER_KEY, conn.username);
          } catch {
            // Ignore storage errors
          }
          onConnected(conn);
          onClose();
        }
      } catch {
        // Continue polling until approved or canceled
      }
    }, 3000);

    return () => {
      if (pollTimerRef.current) {
        window.clearInterval(pollTimerRef.current);
        pollTimerRef.current = null;
      }
    };
  }, [qcSession, serverInfo, qcNormalizedUrl, onConnected, onClose]);

  if (!isOpen) return null;

  const handleTestServer = async () => {
    setError(null);
    setBusy(true);
    try {
      const { normalizedUrl, info } = await pingServer(serverUrl);
      setServerUrl(normalizedUrl);
      setServerInfo(info);
    } catch (err) {
      setServerInfo(null);
      setError(err instanceof Error ? err.message : 'Unable to reach Jellyfin server.');
    } finally {
      setBusy(false);
    }
  };

  const handlePasswordSignIn = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    if (!username.trim()) {
      setError('Please enter your Jellyfin username.');
      return;
    }
    setBusy(true);
    try {
      const conn = await authenticateByName(serverUrl, username, password);
      try {
        localStorage.setItem(LAST_SERVER_KEY, conn.serverUrl);
        localStorage.setItem(LAST_USER_KEY, conn.username);
      } catch {
        // Ignore storage errors
      }
      setPassword('');
      onConnected(conn);
      onClose();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Sign-in failed.');
    } finally {
      setBusy(false);
    }
  };

  const handleStartQuickConnect = async () => {
    setError(null);
    setBusy(true);
    try {
      const { normalizedUrl, info, session } = await initiateQuickConnect(serverUrl);
      setServerUrl(normalizedUrl);
      setQcNormalizedUrl(normalizedUrl);
      setServerInfo(info);
      setQcSession(session);
    } catch (err) {
      setError(
        err instanceof Error
          ? err.message
          : 'Quick Connect could not be started. Make sure Quick Connect is enabled in your Jellyfin server settings.'
      );
    } finally {
      setBusy(false);
    }
  };

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/80 backdrop-blur-md p-4"
      role="dialog"
      aria-modal="true"
      aria-labelledby="server-connect-title"
      onClick={onClose}
    >
      <div
        className="w-full max-w-lg rounded-2xl border border-white/[0.1] bg-[#0E0F14] p-6 sm:p-7 shadow-2xl"
        onClick={(e) => e.stopPropagation()}
      >
        <div className="flex items-start justify-between gap-4">
          <div>
            <h2
              id="server-connect-title"
              className="font-display text-2xl font-bold tracking-tight text-[#F4F4F6]"
            >
              Connect Jellyfin Server
            </h2>
            <p className="mt-1 text-sm text-[#9498A8]">
              Stream directly from your self-hosted Jellyfin instance with Direct Play and HLS.
            </p>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close server connection dialog"
            className="flex h-9 w-9 items-center justify-center rounded-lg text-[#9498A8] hover:bg-white/[0.08] hover:text-[#F4F4F6] transition-colors cursor-pointer"
          >
            <X className="h-5 w-5" />
          </button>
        </div>

        {/* Active connection summary */}
        <div className="mt-5 flex items-center justify-between gap-4 rounded-xl border border-white/[0.08] bg-[#14161D] px-4 py-3">
          <div className="min-w-0">
            <p className="text-xs text-[#9498A8]">
              {connection.mode === 'jellyfin' ? 'Connected Server' : 'Current Mode'}
            </p>
            <p className="mt-0.5 text-sm font-semibold text-[#F4F4F6] truncate">
              {connection.serverName}
              {connection.mode === 'jellyfin' ? ` · ${connection.username}` : ' · Built-In Showcase'}
            </p>
          </div>

          {connection.mode === 'jellyfin' && (
            <button
              type="button"
              onClick={() => {
                onUseDemo();
                onClose();
              }}
              className="inline-flex h-9 items-center gap-1.5 rounded-lg border border-white/[0.12] px-3 text-xs font-medium text-[#D7D9E2] hover:bg-white/[0.08] whitespace-nowrap shrink-0 cursor-pointer"
            >
              <LogOut className="h-3.5 w-3.5" />
              Disconnect
            </button>
          )}
        </div>

        {/* Auth & Android segmented tabs */}
        <div className="mt-5 grid grid-cols-3 gap-1 rounded-lg bg-[#14161D] p-1 border border-white/[0.07]">
          <button
            type="button"
            onClick={() => {
              setAuthTab('password');
              setError(null);
            }}
            className={`inline-flex h-9 items-center justify-center gap-1.5 rounded-md text-xs font-semibold transition-colors cursor-pointer whitespace-nowrap ${
              authTab === 'password'
                ? 'bg-[#E5A93C] text-[#070709]'
                : 'text-[#A0A3B1] hover:text-[#F4F4F6]'
            }`}
          >
            <KeyRound className="h-3.5 w-3.5" />
            Password
          </button>
          <button
            type="button"
            onClick={() => {
              setAuthTab('quickconnect');
              setError(null);
            }}
            className={`inline-flex h-9 items-center justify-center gap-1.5 rounded-md text-xs font-semibold transition-colors cursor-pointer whitespace-nowrap ${
              authTab === 'quickconnect'
                ? 'bg-[#E5A93C] text-[#070709]'
                : 'text-[#A0A3B1] hover:text-[#F4F4F6]'
            }`}
          >
            <QrCode className="h-3.5 w-3.5" />
            Quick Connect
          </button>
          <button
            type="button"
            onClick={() => {
              setAuthTab('android');
              setError(null);
            }}
            className={`inline-flex h-9 items-center justify-center gap-1.5 rounded-md text-xs font-semibold transition-colors cursor-pointer whitespace-nowrap ${
              authTab === 'android'
                ? 'bg-[#E5A93C] text-[#070709]'
                : 'text-[#A0A3B1] hover:text-[#F4F4F6]'
            }`}
          >
            <Smartphone className="h-3.5 w-3.5" />
            Android App
          </button>
        </div>

        {/* Shared Server URL Field (shown for server login tabs) */}
        {authTab !== 'android' && (
          <div className="mt-5">
            <label htmlFor="jf-server-url" className="block text-xs font-medium text-[#C7C9D3] mb-1.5">
              Jellyfin Server URL
            </label>
            <div className="flex gap-2">
              <input
                id="jf-server-url"
                type="url"
                value={serverUrl}
                onChange={(e) => {
                  setServerUrl(e.target.value);
                  setServerInfo(null);
                }}
                placeholder="https://jellyfin.yourdomain.com"
                className="h-11 flex-1 rounded-lg border border-white/[0.12] bg-[#090A0E] px-3.5 text-sm text-[#F4F4F6] placeholder-[#5A5E70] focus:border-[#E5A93C] focus:outline-none"
              />
              <button
                type="button"
                disabled={busy || !serverUrl.trim()}
                onClick={handleTestServer}
                className="inline-flex h-11 items-center gap-1.5 rounded-lg border border-white/[0.12] bg-[#161820] px-3.5 text-xs font-medium text-[#E4E6EE] hover:bg-[#1E212C] disabled:opacity-50 whitespace-nowrap shrink-0 cursor-pointer"
              >
                <Server className="h-3.5 w-3.5" />
                Test
              </button>
            </div>

            {serverInfo && (
              <p className="mt-2 inline-flex items-center gap-1.5 text-xs text-[#E5A93C]">
                <Check className="h-3.5 w-3.5" />
                Found {serverInfo.serverName} (Jellyfin {serverInfo.version})
              </p>
            )}
          </div>
        )}

        {authTab === 'android' ? (
          <div className="mt-5 space-y-4">
            <div className="rounded-xl border border-white/[0.08] bg-[#14161D] p-4 space-y-3">
              <div>
                <h3 className="font-display text-sm font-semibold text-[#F4F4F6]">
                  1. Install Directly on Android
                </h3>
                <p className="mt-1 text-xs leading-relaxed text-[#9498A8]">
                  Install ReelFin as a standalone Android app from Chrome with full-screen playback, offline caching, and a dedicated home screen icon.
                </p>
              </div>
              <PWAInstallButton variant="primary" className="w-full" />
            </div>

            <div className="rounded-xl border border-white/[0.08] bg-[#14161D] p-4 space-y-2">
              <h3 className="font-display text-sm font-semibold text-[#F4F4F6]">
                2. Native Kotlin + ExoPlayer APK Project
              </h3>
              <p className="text-xs leading-relaxed text-[#9498A8]">
                A complete native Android Studio project is included in <span className="font-mono text-[#E5A93C]">android-app/</span> featuring Jetpack Compose Material 3, AndroidX Media3 ExoPlayer (Direct Stream & HLS), Picture-in-Picture, Quick Connect, and local LAN server support.
              </p>
              <p className="font-mono text-[11px] text-[#7E8294] pt-1">
                Android Studio → Open android-app/ → Build APK(s)
              </p>
            </div>
          </div>
        ) : authTab === 'password' ? (
          <form onSubmit={handlePasswordSignIn} className="mt-4 space-y-4">
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
              <div>
                <label htmlFor="jf-username" className="block text-xs font-medium text-[#C7C9D3] mb-1.5">
                  Username
                </label>
                <input
                  id="jf-username"
                  type="text"
                  autoComplete="username"
                  value={username}
                  onChange={(e) => setUsername(e.target.value)}
                  placeholder="media-admin"
                  className="h-11 w-full rounded-lg border border-white/[0.12] bg-[#090A0E] px-3.5 text-sm text-[#F4F4F6] placeholder-[#5A5E70] focus:border-[#E5A93C] focus:outline-none"
                />
              </div>
              <div>
                <label htmlFor="jf-password" className="block text-xs font-medium text-[#C7C9D3] mb-1.5">
                  Password
                </label>
                <input
                  id="jf-password"
                  type="password"
                  autoComplete="current-password"
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                  placeholder="••••••••"
                  className="h-11 w-full rounded-lg border border-white/[0.12] bg-[#090A0E] px-3.5 text-sm text-[#F4F4F6] placeholder-[#5A5E70] focus:border-[#E5A93C] focus:outline-none"
                />
              </div>
            </div>

            {error && (
              <p role="alert" className="rounded-lg border border-red-500/30 bg-red-500/10 px-3.5 py-2.5 text-xs text-red-200">
                {error}
              </p>
            )}

            <div className="flex items-center justify-end gap-3 pt-1">
              <button
                type="button"
                onClick={onClose}
                className="h-11 rounded-lg px-4 text-sm font-medium text-[#A0A3B1] hover:text-[#F4F4F6] cursor-pointer"
              >
                Cancel
              </button>
              <button
                type="submit"
                disabled={busy || !serverUrl.trim()}
                className="h-11 rounded-lg bg-[#E5A93C] px-6 text-sm font-semibold text-[#070709] hover:bg-[#F0B952] disabled:opacity-50 transition-colors cursor-pointer"
              >
                {busy ? 'Connecting...' : 'Sign In & Connect'}
              </button>
            </div>
          </form>
        ) : (
          <div className="mt-4 space-y-4">
            {qcSession ? (
              <div className="rounded-xl border border-[#E5A93C]/30 bg-[#14161D] p-5 text-center">
                <p className="text-xs text-[#A0A3B1]">
                  Enter this code in Jellyfin under Profile → Quick Connect
                </p>
                <p className="mt-2 font-mono text-4xl font-semibold tracking-[0.25em] text-[#E5A93C] tabular-nums">
                  {qcSession.code}
                </p>
                <p className="mt-3 text-xs text-[#8A8E9E]">
                  Waiting for approval on {serverInfo?.serverName}...
                </p>
              </div>
            ) : (
              <p className="text-xs leading-relaxed text-[#9498A8]">
                Generate a one-time 6-digit Quick Connect code and authorize it from an already signed-in Jellyfin client without entering your password.
              </p>
            )}

            {error && (
              <p role="alert" className="rounded-lg border border-red-500/30 bg-red-500/10 px-3.5 py-2.5 text-xs text-red-200">
                {error}
              </p>
            )}

            <div className="flex items-center justify-end gap-3 pt-1">
              <button
                type="button"
                onClick={onClose}
                className="h-11 rounded-lg px-4 text-sm font-medium text-[#A0A3B1] hover:text-[#F4F4F6] cursor-pointer"
              >
                Cancel
              </button>
              <button
                type="button"
                disabled={busy || !serverUrl.trim()}
                onClick={handleStartQuickConnect}
                className="h-11 rounded-lg bg-[#E5A93C] px-6 text-sm font-semibold text-[#070709] hover:bg-[#F0B952] disabled:opacity-50 transition-colors cursor-pointer"
              >
                {busy ? 'Requesting Code...' : qcSession ? 'Refresh Code' : 'Get Quick Connect Code'}
              </button>
            </div>
          </div>
        )}

        <p className="mt-5 border-t border-white/[0.07] pt-4 text-[12px] leading-relaxed text-[#7E8294]">
          Connections are made directly from your browser to your Jellyfin server. Session tokens remain in memory for this tab and are never sent to third-party servers.
        </p>
      </div>
    </div>
  );
}

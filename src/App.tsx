import { useCallback, useEffect, useMemo, useState } from 'react';
import {
  DEMO_CONNECTION,
  DEMO_LIBRARIES,
  getDemoCatalog,
  loadDemoUserData,
  saveDemoUserDataPatch,
} from './data/demoCatalog';
import {
  getLatestItems,
  getLibraryItems,
  getNextUpItems,
  getResumeItems,
  getSeasonEpisodes,
  getUserViews,
  toggleJellyfinFavorite,
  toggleJellyfinPlayed,
} from './services/jellyfinApi';
import type {
  ActiveNavTab,
  MediaItem,
  MediaLibrary,
  ServerConnection,
} from './types/jellyfin';
import { Navbar } from './components/Navbar';
import { HeroBanner } from './components/HeroBanner';
import { MediaShelf } from './components/MediaShelf';
import { MediaDetailModal } from './components/MediaDetailModal';
import { VideoPlayerModal } from './components/VideoPlayerModal';
import { ServerConnectModal } from './components/ServerConnectModal';
import { BrowseView } from './components/BrowseView';
import { AndroidBottomNav } from './components/AndroidBottomNav';
import { OfflineIndicator } from './components/OfflineIndicator';
import { PWAInstallButton } from './components/PWAInstallButton';

interface PlaybackRequest {
  item: MediaItem;
  startAtSeconds?: number;
  nextEpisode?: MediaItem | null;
}

export function App() {
  const [connection, setConnection] = useState<ServerConnection>(DEMO_CONNECTION);
  const [activeTab, setActiveTab] = useState<ActiveNavTab>('home');
  const [scrolled, setScrolled] = useState(false);
  const [heroIndex, setHeroIndex] = useState(0);
  const [searchQuery, setSearchQuery] = useState('');

  // Demo persistence overrides
  const [demoOverrides, setDemoOverrides] = useState(() => loadDemoUserData());

  // Live Jellyfin server state
  const [jfLibraries, setJfLibraries] = useState<MediaLibrary[]>([]);
  const [jfAllItems, setJfAllItems] = useState<MediaItem[]>([]);
  const [jfResume, setJfResume] = useState<MediaItem[]>([]);
  const [jfNextUp, setJfNextUp] = useState<MediaItem[]>([]);
  const [jfLatest, setJfLatest] = useState<MediaItem[]>([]);
  const [loadingServer, setLoadingServer] = useState(false);
  const [serverError, setServerError] = useState<string | null>(null);

  // Active modals & player
  const [selectedItem, setSelectedItem] = useState<MediaItem | null>(null);
  const [playback, setPlayback] = useState<PlaybackRequest | null>(null);
  const [serverModalOpen, setServerModalOpen] = useState(false);

  const demoCatalog = useMemo(() => getDemoCatalog(demoOverrides), [demoOverrides]);

  // Track navbar scroll state
  useEffect(() => {
    const onScroll = () => setScrolled(window.scrollY > 24);
    window.addEventListener('scroll', onScroll, { passive: true });
    return () => window.removeEventListener('scroll', onScroll);
  }, []);

  // Global "/" shortcut to jump to Search
  useEffect(() => {
    const onKeyDown = (e: KeyboardEvent) => {
      if (
        e.key === '/' &&
        !playback &&
        !selectedItem &&
        !serverModalOpen &&
        !(e.target instanceof HTMLInputElement || e.target instanceof HTMLTextAreaElement)
      ) {
        e.preventDefault();
        setActiveTab('search');
      }
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [playback, selectedItem, serverModalOpen]);

  // Fetch data whenever connected to a real Jellyfin server
  const refreshJellyfinLibrary = useCallback(async (conn: ServerConnection) => {
    if (conn.mode !== 'jellyfin') return;
    setLoadingServer(true);
    setServerError(null);
    try {
      const [views, resume, nextUp, latest, all] = await Promise.all([
        getUserViews(conn),
        getResumeItems(conn),
        getNextUpItems(conn),
        getLatestItems(conn),
        getLibraryItems(conn, { limit: 120 }),
      ]);
      setJfLibraries(views);
      setJfResume(resume);
      setJfNextUp(nextUp);
      setJfLatest(latest);
      setJfAllItems(all);
      setHeroIndex(0);
    } catch (err) {
      setServerError(err instanceof Error ? err.message : 'Failed to load library from Jellyfin.');
    } finally {
      setLoadingServer(false);
    }
  }, []);

  useEffect(() => {
    if (connection.mode === 'jellyfin') {
      refreshJellyfinLibrary(connection);
    }
  }, [connection, refreshJellyfinLibrary]);

  // Unified data selectors (Demo vs Live Jellyfin)
  const libraries = connection.mode === 'jellyfin' ? jfLibraries : DEMO_LIBRARIES;
  const allItems = connection.mode === 'jellyfin' ? jfAllItems : demoCatalog.allTopLevel;
  const movies = useMemo(() => allItems.filter((i) => i.type === 'Movie'), [allItems]);
  const series = useMemo(() => allItems.filter((i) => i.type === 'Series'), [allItems]);
  const continueWatching =
    connection.mode === 'jellyfin' ? jfResume : demoCatalog.continueWatching;
  const nextUp = connection.mode === 'jellyfin' ? jfNextUp : demoCatalog.nextUp;
  const latest = connection.mode === 'jellyfin' ? jfLatest : demoCatalog.allTopLevel;

  const featuredItems = useMemo(() => {
    const pool = latest.length > 0 ? latest : allItems;
    return pool.slice(0, 4);
  }, [latest, allItems]);

  // Keep selectedItem synced with latest favorites/progress
  useEffect(() => {
    if (!selectedItem) return;
    const pool = [...allItems, ...continueWatching, ...nextUp, ...demoCatalog.episodes];
    const updated = pool.find((i) => i.id === selectedItem.id);
    if (updated) {
      setSelectedItem(updated);
    }
  }, [allItems, continueWatching, nextUp, demoCatalog.episodes]);

  // Helper to resolve next episode for auto-play Up Next
  const findNextEpisode = useCallback(
    async (episode: MediaItem): Promise<MediaItem | null> => {
      if (episode.type !== 'Episode' || !episode.seriesId) return null;
      if (connection.mode === 'demo') {
        const seriesEps = demoCatalog.episodes
          .filter((e) => e.seriesId === episode.seriesId)
          .sort((a, b) => (a.episodeNumber || 0) - (b.episodeNumber || 0));
        const idx = seriesEps.findIndex((e) => e.id === episode.id);
        return idx >= 0 && idx + 1 < seriesEps.length ? seriesEps[idx + 1] : null;
      }
      try {
        const eps = await getSeasonEpisodes(connection, episode.seriesId, episode.seasonId);
        const idx = eps.findIndex((e) => e.id === episode.id);
        return idx >= 0 && idx + 1 < eps.length ? eps[idx + 1] : null;
      } catch {
        return null;
      }
    },
    [connection, demoCatalog.episodes]
  );

  // Start playback (for a Series, resolves the first unwatched or first episode automatically)
  const handlePlay = useCallback(
    async (item: MediaItem, startAtSeconds?: number) => {
      let target = item;
      if (item.type === 'Series') {
        if (connection.mode === 'demo') {
          const seriesEps = demoCatalog.episodes
            .filter((e) => e.seriesId === item.id)
            .sort((a, b) => (a.episodeNumber || 0) - (b.episodeNumber || 0));
          target = seriesEps.find((e) => !e.userData.played) ?? seriesEps[0] ?? item;
        } else {
          try {
            const eps = await getSeasonEpisodes(connection, item.id);
            if (eps.length > 0) {
              target = eps.find((e) => !e.userData.played) ?? eps[0];
            }
          } catch {
            // Fall back to opening details if episodes couldn't be fetched
            setSelectedItem(item);
            return;
          }
        }
      }

      const nextEp = await findNextEpisode(target);
      setSelectedItem(null);
      setPlayback({
        item: target,
        startAtSeconds,
        nextEpisode: nextEp,
      });
    },
    [connection, demoCatalog.episodes, findNextEpisode]
  );

  const handleProgressUpdate = useCallback(
    (itemId: string, positionSeconds: number, durationSeconds: number) => {
      const pct = durationSeconds > 0 ? Math.min(100, (positionSeconds / durationSeconds) * 100) : 0;
      const markedPlayed = pct >= 93;

      if (connection.mode === 'demo') {
        const updated = saveDemoUserDataPatch(itemId, {
          playbackPositionSeconds: markedPlayed ? 0 : Math.floor(positionSeconds),
          playedPercentage: markedPlayed ? 100 : Math.round(pct),
          played: markedPlayed,
          lastPlayedDate: new Date().toISOString(),
        });
        setDemoOverrides(updated);
      } else {
        const patchItem = (list: MediaItem[]) =>
          list.map((it) =>
            it.id === itemId
              ? {
                  ...it,
                  userData: {
                    ...it.userData,
                    playbackPositionSeconds: markedPlayed ? 0 : Math.floor(positionSeconds),
                    playedPercentage: markedPlayed ? 100 : Math.round(pct),
                    played: markedPlayed,
                  },
                }
              : it
          );
        setJfAllItems(patchItem);
        setJfResume(patchItem);
        setJfNextUp(patchItem);
      }
    },
    [connection.mode]
  );

  const handleToggleFavorite = useCallback(
    async (item: MediaItem) => {
      const nextFav = !item.userData.isFavorite;

      if (connection.mode === 'demo') {
        const updated = saveDemoUserDataPatch(item.id, { isFavorite: nextFav });
        setDemoOverrides(updated);
        return;
      }

      const applyPatch = (list: MediaItem[]) =>
        list.map((it) =>
          it.id === item.id ? { ...it, userData: { ...it.userData, isFavorite: nextFav } } : it
        );
      setJfAllItems(applyPatch);
      setJfLatest(applyPatch);
      setJfResume(applyPatch);
      try {
        await toggleJellyfinFavorite(connection, item.id, nextFav);
      } catch {
        // Revert on server failure
        refreshJellyfinLibrary(connection);
      }
    },
    [connection, refreshJellyfinLibrary]
  );

  const handleTogglePlayed = useCallback(
    async (item: MediaItem) => {
      const nextPlayed = !item.userData.played;

      if (connection.mode === 'demo') {
        const updated = saveDemoUserDataPatch(item.id, {
          played: nextPlayed,
          playbackPositionSeconds: 0,
          playedPercentage: nextPlayed ? 100 : 0,
        });
        setDemoOverrides(updated);
        return;
      }

      const applyPatch = (list: MediaItem[]) =>
        list.map((it) =>
          it.id === item.id
            ? {
                ...it,
                userData: {
                  ...it.userData,
                  played: nextPlayed,
                  playbackPositionSeconds: 0,
                  playedPercentage: nextPlayed ? 100 : 0,
                },
              }
            : it
        );
      setJfAllItems(applyPatch);
      setJfLatest(applyPatch);
      setJfResume(applyPatch);
      try {
        await toggleJellyfinPlayed(connection, item.id, nextPlayed);
      } catch {
        refreshJellyfinLibrary(connection);
      }
    },
    [connection, refreshJellyfinLibrary]
  );

  return (
    <div className="min-h-screen bg-[#070709] text-[#F4F4F6]">
      <Navbar
        activeTab={activeTab}
        onSelectTab={(tab) => {
          setActiveTab(tab);
          window.scrollTo({ top: 0, behavior: 'smooth' });
        }}
        connection={connection}
        onOpenServerModal={() => setServerModalOpen(true)}
        scrolled={scrolled || activeTab !== 'home'}
      />

      {activeTab === 'home' ? (
        <main className="pb-20">
          {featuredItems.length > 0 && (
            <HeroBanner
              items={featuredItems}
              activeIndex={heroIndex}
              onSelectIndex={setHeroIndex}
              onPlay={(item) => handlePlay(item)}
              onOpenDetails={(item) => setSelectedItem(item)}
              onToggleFavorite={handleToggleFavorite}
            />
          )}

          <div className="mx-auto max-w-[1440px] px-6 lg:px-10 -mt-2 relative z-10">
            {serverError && (
              <div className="mb-6 flex flex-wrap items-center justify-between gap-4 rounded-xl border border-red-500/25 bg-red-500/10 px-5 py-3.5 text-sm text-red-200">
                <span>{serverError}</span>
                <button
                  type="button"
                  onClick={() => refreshJellyfinLibrary(connection)}
                  className="text-xs font-semibold text-[#F4F4F6] underline cursor-pointer"
                >
                  Retry
                </button>
              </div>
            )}

            <MediaShelf
              title="Continue Watching"
              subtitle="Pick up right where you left off across devices."
              items={continueWatching}
              variant="landscape"
              onSelect={(item) => setSelectedItem(item)}
              onQuickPlay={(item) => handlePlay(item)}
            />

            <MediaShelf
              title="Next Up"
              subtitle="Upcoming episodes from your active series."
              items={nextUp}
              variant="landscape"
              onSelect={(item) => setSelectedItem(item)}
              onQuickPlay={(item) => handlePlay(item)}
            />

            <MediaShelf
              title="Recently Added Films"
              items={movies}
              variant="portrait"
              actionLabel="View all movies"
              onAction={() => setActiveTab('movies')}
              onSelect={(item) => setSelectedItem(item)}
              onQuickPlay={(item) => handlePlay(item)}
            />

            <MediaShelf
              title="Series & Anthologies"
              items={series}
              variant="portrait"
              actionLabel="View all series"
              onAction={() => setActiveTab('series')}
              onSelect={(item) => setSelectedItem(item)}
              onQuickPlay={(item) => handlePlay(item)}
            />

            {/* Quiet server connection & Android install banner */}
            {connection.mode === 'demo' && (
              <section className="mt-10 rounded-2xl border border-white/[0.08] bg-[#0E0F14] px-6 py-8 sm:px-8 flex flex-col lg:flex-row lg:items-center justify-between gap-6">
                <div className="max-w-xl">
                  <h2 className="font-display text-xl sm:text-2xl font-semibold text-[#F4F4F6]">
                    Stream on Android & Your Jellyfin Server
                  </h2>
                  <p className="mt-1.5 text-sm leading-relaxed text-[#9498A8]">
                    Install ReelFin directly on Android for a standalone full-screen experience, connect your private Jellyfin server via password or Quick Connect, or build the native Kotlin & Media3 ExoPlayer APK included in <span className="font-mono text-[#D7D9E2]">android-app/</span>.
                  </p>
                </div>
                <div className="flex flex-wrap items-center gap-3 shrink-0">
                  <button
                    type="button"
                    onClick={() => setServerModalOpen(true)}
                    className="h-11 rounded-lg bg-[#E5A93C] px-6 text-sm font-semibold text-[#070709] hover:bg-[#F0B952] transition-colors whitespace-nowrap shrink-0 cursor-pointer"
                  >
                    Connect Jellyfin Server
                  </button>
                  <PWAInstallButton variant="secondary" />
                </div>
              </section>
            )}
          </div>
        </main>
      ) : (
        <BrowseView
          tab={activeTab}
          items={allItems}
          libraries={libraries}
          searchQuery={searchQuery}
          onSearchQueryChange={setSearchQuery}
          onSelect={(item) => setSelectedItem(item)}
          onQuickPlay={(item) => handlePlay(item)}
          isLoading={loadingServer}
        />
      )}

      {/* Clean minimal footer (extra bottom padding on mobile for AndroidBottomNav) */}
      <footer className="border-t border-white/[0.06] pt-8 pb-24 md:pb-8">
        <div className="mx-auto flex max-w-[1440px] flex-col sm:flex-row items-center justify-between gap-4 px-6 lg:px-10 text-xs text-[#7E8294]">
          <p>
            ReelFin · {connection.mode === 'jellyfin' ? `Connected to ${connection.serverName}` : 'Open Cinema Archive Preview'}
          </p>
          <div className="flex items-center gap-6">
            <button
              type="button"
              onClick={() => setServerModalOpen(true)}
              className="hover:text-[#F4F4F6] transition-colors cursor-pointer"
            >
              Server & Android App
            </button>
            <button
              type="button"
              onClick={() => setActiveTab('search')}
              className="hover:text-[#F4F4F6] transition-colors cursor-pointer"
            >
              Search Library
            </button>
          </div>
        </div>
      </footer>

      {/* Mobile Android thumb-zone bottom tab bar */}
      <AndroidBottomNav
        activeTab={activeTab}
        onSelectTab={(tab) => {
          setActiveTab(tab);
          window.scrollTo({ top: 0, behavior: 'smooth' });
        }}
      />

      {/* Offline status indicator */}
      <OfflineIndicator />

      {/* Title detail modal */}
      <MediaDetailModal
        item={selectedItem}
        connection={connection}
        allItems={allItems}
        demoEpisodes={demoCatalog.episodes}
        onClose={() => setSelectedItem(null)}
        onPlay={(item, startAt) => handlePlay(item, startAt)}
        onSelectItem={(next) => setSelectedItem(next)}
        onToggleFavorite={handleToggleFavorite}
        onTogglePlayed={handleTogglePlayed}
      />

      {/* Fullscreen cinema video player */}
      {playback && (
        <VideoPlayerModal
          item={playback.item}
          startAtSeconds={playback.startAtSeconds}
          nextEpisode={playback.nextEpisode}
          connection={connection}
          onClose={() => {
            setPlayback(null);
            if (connection.mode === 'jellyfin') {
              refreshJellyfinLibrary(connection);
            }
          }}
          onPlayNext={(nextEp) => handlePlay(nextEp, 0)}
          onProgressUpdate={handleProgressUpdate}
        />
      )}

      {/* Jellyfin Server Connect modal */}
      <ServerConnectModal
        isOpen={serverModalOpen}
        connection={connection}
        onClose={() => setServerModalOpen(false)}
        onConnected={(conn) => {
          setConnection(conn);
          setActiveTab('home');
        }}
        onUseDemo={() => {
          setConnection(DEMO_CONNECTION);
          setServerError(null);
          setActiveTab('home');
        }}
      />
    </div>
  );
}

export default App;

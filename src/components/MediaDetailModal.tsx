import { useEffect, useMemo, useState } from 'react';
import { Check, Eye, EyeOff, Play, Plus, X } from 'lucide-react';
import { formatRuntime, formatTimecode } from '../data/demoCatalog';
import type { MediaItem, ServerConnection } from '../types/jellyfin';
import {
  getItemDetail,
  getSeasonEpisodes,
  getSeriesSeasons,
  getSimilarItems,
} from '../services/jellyfinApi';
import { MediaImage } from './MediaImage';
import { MediaCard } from './MediaCard';

interface MediaDetailModalProps {
  item: MediaItem | null;
  connection: ServerConnection;
  allItems: MediaItem[];
  demoEpisodes: MediaItem[];
  onClose: () => void;
  onPlay: (item: MediaItem, startAtSeconds?: number) => void;
  onSelectItem: (item: MediaItem) => void;
  onToggleFavorite: (item: MediaItem) => void;
  onTogglePlayed: (item: MediaItem) => void;
}

export function MediaDetailModal({
  item,
  connection,
  allItems,
  demoEpisodes,
  onClose,
  onPlay,
  onSelectItem,
  onToggleFavorite,
  onTogglePlayed,
}: MediaDetailModalProps) {
  const [detailedItem, setDetailedItem] = useState<MediaItem | null>(item);
  const [seasons, setSeasons] = useState<MediaItem[]>([]);
  const [selectedSeasonId, setSelectedSeasonId] = useState<string>('');
  const [episodes, setEpisodes] = useState<MediaItem[]>([]);
  const [similar, setSimilar] = useState<MediaItem[]>([]);
  const [loadingEpisodes, setLoadingEpisodes] = useState(false);

  // Sync prop updates (like favorite / watched toggle)
  useEffect(() => {
    setDetailedItem(item);
  }, [item]);

  // Escape key closes modal
  useEffect(() => {
    if (!item) return;
    const handleKey = (e: KeyboardEvent) => {
      if (e.key === 'Escape') onClose();
    };
    window.addEventListener('keydown', handleKey);
    document.body.style.overflow = 'hidden';
    return () => {
      window.removeEventListener('keydown', handleKey);
      document.body.style.overflow = '';
    };
  }, [item, onClose]);

  // Hydrate full details, seasons/episodes, and related titles
  useEffect(() => {
    if (!item) return;
    let cancelled = false;

    if (connection.mode === 'demo') {
      if (item.type === 'Series') {
        const seriesEps = demoEpisodes
          .filter((ep) => ep.seriesId === item.id)
          .sort((a, b) => (a.episodeNumber || 0) - (b.episodeNumber || 0));
        setSeasons([
          {
            ...item,
            id: `season-${item.id}-1`,
            name: 'Season 1',
            type: 'Season',
            seasonNumber: 1,
          },
        ]);
        setSelectedSeasonId(`season-${item.id}-1`);
        setEpisodes(seriesEps);
      } else {
        setSeasons([]);
        setEpisodes([]);
      }

      const related = allItems
        .filter((other) => other.id !== item.id && other.type !== 'Episode')
        .filter((other) => other.genres.some((g) => item.genres.includes(g)))
        .slice(0, 4);
      setSimilar(related);
      return;
    }

    // Real Jellyfin server hydration
    async function loadJellyfinDetails() {
      if (!item) return;
      try {
        const full = await getItemDetail(connection, item.id);
        if (!cancelled) setDetailedItem(full);
      } catch {
        // Keep summary item if full detail fails
      }

      if (item.type === 'Series') {
        setLoadingEpisodes(true);
        try {
          const fetchedSeasons = await getSeriesSeasons(connection, item.id);
          if (cancelled) return;
          setSeasons(fetchedSeasons);
          const firstSeasonId = fetchedSeasons[0]?.id || '';
          setSelectedSeasonId(firstSeasonId);
          const eps = await getSeasonEpisodes(connection, item.id, firstSeasonId || undefined);
          if (!cancelled) setEpisodes(eps);
        } catch {
          if (!cancelled) setEpisodes([]);
        } finally {
          if (!cancelled) setLoadingEpisodes(false);
        }
      } else {
        setSeasons([]);
        setEpisodes([]);
      }

      try {
        const sim = await getSimilarItems(connection, item.id);
        if (!cancelled) setSimilar(sim.slice(0, 4));
      } catch {
        if (!cancelled) setSimilar([]);
      }
    }

    loadJellyfinDetails();
    return () => {
      cancelled = true;
    };
  }, [item?.id, connection, allItems, demoEpisodes]);

  const handleSelectSeason = async (seasonId: string) => {
    setSelectedSeasonId(seasonId);
    if (!detailedItem || connection.mode === 'demo') return;
    setLoadingEpisodes(true);
    try {
      const eps = await getSeasonEpisodes(connection, detailedItem.id, seasonId);
      setEpisodes(eps);
    } catch {
      setEpisodes([]);
    } finally {
      setLoadingEpisodes(false);
    }
  };

  const active = detailedItem ?? item;

  const techSpecs = useMemo(() => {
    if (!active) return [];
    const specs: string[] = [];
    if (active.resolution) {
      specs.push(active.videoRange ? `${active.resolution} ${active.videoRange}` : active.resolution);
    }
    if (active.videoCodec) specs.push(active.videoCodec);
    if (active.audioCodec && active.audioChannels) {
      specs.push(`${active.audioCodec} ${active.audioChannels}`);
    } else if (active.audioChannels) {
      specs.push(active.audioChannels);
    }
    if (active.bitrateMbps) specs.push(`${active.bitrateMbps} Mbps`);
    return specs;
  }, [active]);

  if (!active) return null;

  const hasResume =
    !active.userData.played &&
    active.userData.playbackPositionSeconds > 15 &&
    active.userData.playedPercentage < 95;

  const primaryPlayTarget =
    active.type === 'Series'
      ? episodes.find((ep) => !ep.userData.played) ?? episodes[0] ?? active
      : active;

  const metaLine: string[] = [];
  if (active.productionYear) metaLine.push(String(active.productionYear));
  if (active.officialRating) metaLine.push(active.officialRating);
  if (active.type === 'Series') {
    if (seasons.length > 0) metaLine.push(`${seasons.length} Season${seasons.length > 1 ? 's' : ''}`);
    if (episodes.length > 0) metaLine.push(`${episodes.length} Episodes`);
  } else if (active.runtimeSeconds > 0) {
    metaLine.push(formatRuntime(active.runtimeSeconds));
  }
  if (active.genres.length > 0) metaLine.push(active.genres.join(', '));

  return (
    <div
      className="fixed inset-0 z-50 flex items-start justify-center overflow-y-auto bg-black/80 backdrop-blur-md p-4 sm:p-8"
      role="dialog"
      aria-modal="true"
      aria-labelledby="detail-modal-title"
      onClick={onClose}
    >
      <div
        className="relative my-4 w-full max-w-4xl overflow-hidden rounded-2xl border border-white/[0.09] bg-[#0D0E12] shadow-2xl"
        onClick={(e) => e.stopPropagation()}
      >
        {/* Top close button */}
        <button
          type="button"
          onClick={onClose}
          aria-label="Close details"
          className="absolute top-4 right-4 z-20 flex h-10 w-10 items-center justify-center rounded-full bg-[#070709]/80 border border-white/15 text-[#F4F4F6] hover:bg-[#181922] transition-colors cursor-pointer"
        >
          <X className="h-5 w-5" />
        </button>

        {/* Backdrop banner */}
        <div className="relative aspect-[16/9] max-h-[380px] w-full overflow-hidden bg-[#111216]">
          <MediaImage
            src={active.backdropUrl || active.posterUrl}
            alt={active.name}
            title={active.name}
            priority
            className="h-full w-full object-cover"
          />
          <div
            aria-hidden="true"
            className="absolute inset-0 bg-gradient-to-t from-[#0D0E12] via-[#0D0E12]/45 to-transparent"
          />

          <div className="absolute inset-x-0 bottom-0 p-6 sm:p-8">
            {active.seriesName && active.type === 'Episode' && (
              <p className="text-xs font-medium text-[#E5A93C] mb-1">
                {active.seriesName} · Season {active.seasonNumber ?? 1}, Episode {active.episodeNumber ?? 1}
              </p>
            )}
            <h2
              id="detail-modal-title"
              className="font-display text-2xl sm:text-4xl font-bold tracking-tight text-[#F4F4F6]"
            >
              {active.name}
            </h2>
            {active.tagline && (
              <p className="mt-1.5 text-sm text-[#C7C9D3]">{active.tagline}</p>
            )}
          </div>
        </div>

        {/* Body */}
        <div className="p-6 sm:p-8 pt-4 space-y-8">
          {/* Action controls + metadata */}
          <div className="flex flex-col gap-5">
            <div className="flex flex-wrap items-center gap-3">
              <button
                type="button"
                onClick={() => onPlay(primaryPlayTarget)}
                className="inline-flex h-11 items-center gap-2 rounded-lg bg-[#E5A93C] px-6 text-sm font-semibold text-[#070709] hover:bg-[#F0B952] transition-colors whitespace-nowrap shrink-0 cursor-pointer"
              >
                <Play className="h-4 w-4 fill-current" />
                {hasResume
                  ? `Resume · ${formatTimecode(active.userData.playbackPositionSeconds)}`
                  : active.type === 'Series'
                    ? `Play S${primaryPlayTarget.seasonNumber ?? 1} E${primaryPlayTarget.episodeNumber ?? 1}`
                    : 'Play Now'}
              </button>

              {hasResume && (
                <button
                  type="button"
                  onClick={() => onPlay(active, 0)}
                  className="inline-flex h-11 items-center gap-2 rounded-lg border border-white/[0.12] bg-white/[0.04] px-4 text-sm font-medium text-[#F4F4F6] hover:bg-white/[0.1] transition-colors whitespace-nowrap shrink-0 cursor-pointer"
                >
                  Start Over
                </button>
              )}

              <button
                type="button"
                onClick={() => onToggleFavorite(active)}
                className={`inline-flex h-11 items-center gap-2 rounded-lg border px-4 text-sm font-medium transition-colors whitespace-nowrap shrink-0 cursor-pointer ${
                  active.userData.isFavorite
                    ? 'border-[#E5A93C]/45 bg-[#E5A93C]/12 text-[#E5A93C]'
                    : 'border-white/[0.12] bg-white/[0.04] text-[#D7D9E2] hover:bg-white/[0.1]'
                }`}
              >
                {active.userData.isFavorite ? <Check className="h-4 w-4" /> : <Plus className="h-4 w-4" />}
                {active.userData.isFavorite ? 'In My List' : 'My List'}
              </button>

              <button
                type="button"
                onClick={() => onTogglePlayed(active)}
                className="inline-flex h-11 items-center gap-2 rounded-lg border border-white/[0.12] bg-white/[0.04] px-4 text-sm font-medium text-[#D7D9E2] hover:bg-white/[0.1] transition-colors whitespace-nowrap shrink-0 cursor-pointer"
              >
                {active.userData.played ? <EyeOff className="h-4 w-4" /> : <Eye className="h-4 w-4" />}
                {active.userData.played ? 'Mark Unwatched' : 'Mark Watched'}
              </button>
            </div>

            {/* Unboxed release & technical metadata */}
            <div className="space-y-1.5 border-y border-white/[0.07] py-4">
              <div className="flex flex-wrap items-center gap-x-2.5 gap-y-1 text-sm text-[#D7D9E2] tabular-nums">
                {metaLine.map((entry, idx) => (
                  <span key={`${entry}-${idx}`} className="inline-flex items-center gap-2.5">
                    {idx > 0 && <span className="text-[#5A5E70]">·</span>}
                    <span>{entry}</span>
                  </span>
                ))}
                {active.communityRating && (
                  <span className="inline-flex items-center gap-2.5">
                    <span className="text-[#5A5E70]">·</span>
                    <span className="font-mono text-xs text-[#E5A93C]">
                      {active.communityRating.toFixed(1)} / 10
                    </span>
                  </span>
                )}
              </div>

              {techSpecs.length > 0 && (
                <p className="font-mono text-xs text-[#8A8E9E] tabular-nums">
                  {techSpecs.join(' · ')}
                  {active.studios.length > 0 ? ` · ${active.studios[0]}` : ''}
                </p>
              )}
            </div>
          </div>

          {/* Synopsis + Cast */}
          <div className="grid grid-cols-1 lg:grid-cols-3 gap-8">
            <div className="lg:col-span-2 space-y-6">
              <div>
                <h3 className="font-display text-base font-semibold text-[#F4F4F6] mb-2">
                  Synopsis
                </h3>
                <p className="text-[15px] leading-relaxed text-[#C7C9D3]">
                  {active.overview}
                </p>
              </div>

              {/* Chapters quick jump */}
              {active.chapters.length > 0 && (
                <div>
                  <h3 className="font-display text-base font-semibold text-[#F4F4F6] mb-3">
                    Chapters
                  </h3>
                  <div className="grid grid-cols-1 sm:grid-cols-2 gap-2">
                    {active.chapters.map((chapter, idx) => (
                      <button
                        key={`${chapter.name}-${idx}`}
                        type="button"
                        onClick={() => onPlay(active, chapter.startSeconds)}
                        className="flex items-center justify-between gap-3 rounded-lg border border-white/[0.07] bg-[#13141A] px-3.5 py-2.5 text-left hover:border-[#E5A93C]/50 hover:bg-[#191B23] transition-colors cursor-pointer"
                      >
                        <span className="truncate text-sm text-[#E4E6EE]">{chapter.name}</span>
                        <span className="font-mono text-xs text-[#9498A8] tabular-nums shrink-0">
                          {formatTimecode(chapter.startSeconds)}
                        </span>
                      </button>
                    ))}
                  </div>
                </div>
              )}
            </div>

            {/* Cast & Crew sidebar */}
            {active.people.length > 0 && (
              <div>
                <h3 className="font-display text-base font-semibold text-[#F4F4F6] mb-3">
                  Cast & Crew
                </h3>
                <ul className="divide-y divide-white/[0.06]">
                  {active.people.slice(0, 6).map((person) => (
                    <li key={person.id} className="py-2.5 first:pt-0">
                      <p className="text-sm font-medium text-[#E4E6EE]">{person.name}</p>
                      <p className="text-xs text-[#8A8E9E]">{person.role}</p>
                    </li>
                  ))}
                </ul>
              </div>
            )}
          </div>

          {/* Series Episodes */}
          {active.type === 'Series' && (
            <div className="pt-2 border-t border-white/[0.07]">
              <div className="flex flex-wrap items-center justify-between gap-4 mb-4">
                <h3 className="font-display text-lg font-semibold text-[#F4F4F6]">Episodes</h3>

                {seasons.length > 1 && (
                  <div className="flex items-center gap-1 rounded-lg bg-[#14151C] p-1 border border-white/[0.07]">
                    {seasons.map((season) => {
                      const isActive = season.id === selectedSeasonId;
                      return (
                        <button
                          key={season.id}
                          type="button"
                          onClick={() => handleSelectSeason(season.id)}
                          className={`px-3 py-1.5 text-xs font-medium rounded-md whitespace-nowrap shrink-0 cursor-pointer transition-colors ${
                            isActive
                              ? 'bg-[#E5A93C] text-[#070709]'
                              : 'text-[#A0A3B1] hover:text-[#F4F4F6]'
                          }`}
                        >
                          {season.name}
                        </button>
                      );
                    })}
                  </div>
                )}
              </div>

              {loadingEpisodes ? (
                <p className="py-8 text-center text-sm text-[#8A8E9E]">Loading episodes...</p>
              ) : episodes.length === 0 ? (
                <p className="py-8 text-center text-sm text-[#8A8E9E]">
                  No episodes found for this season.
                </p>
              ) : (
                <div className="divide-y divide-white/[0.06]">
                  {episodes.map((ep) => {
                    const epPct = Math.min(100, Math.max(0, ep.userData.playedPercentage || 0));
                    return (
                      <div
                        key={ep.id}
                        className="group flex flex-col sm:flex-row gap-4 py-4 hover:bg-white/[0.02] rounded-xl px-2 -mx-2 transition-colors"
                      >
                        <button
                          type="button"
                          onClick={() => onPlay(ep)}
                          className="relative aspect-video w-full sm:w-44 shrink-0 overflow-hidden rounded-lg border border-white/[0.08] bg-[#111216] cursor-pointer"
                        >
                          <MediaImage
                            src={ep.backdropUrl || ep.posterUrl}
                            alt={ep.name}
                            title={ep.name}
                            className="h-full w-full object-cover transition-transform duration-200 group-hover:scale-[1.04]"
                          />
                          <div className="absolute inset-0 flex items-center justify-center bg-black/35 opacity-0 group-hover:opacity-100 transition-opacity">
                            <span className="flex h-9 w-9 items-center justify-center rounded-full bg-[#E5A93C] text-[#070709]">
                              <Play className="h-4 w-4 fill-current ml-0.5" />
                            </span>
                          </div>
                          {!ep.userData.played && epPct > 2 && epPct < 96 && (
                            <div className="absolute inset-x-0 bottom-0 h-1 bg-white/15">
                              <div className="h-full bg-[#E5A93C]" style={{ width: `${epPct}%` }} />
                            </div>
                          )}
                        </button>

                        <div className="flex-1 min-w-0 flex flex-col justify-center">
                          <div className="flex items-center justify-between gap-3">
                            <button
                              type="button"
                              onClick={() => onPlay(ep)}
                              className="font-display text-base font-semibold text-[#F4F4F6] hover:text-[#E5A93C] transition-colors text-left truncate cursor-pointer"
                            >
                              {ep.episodeNumber ? `${ep.episodeNumber}. ` : ''}
                              {ep.name}
                            </button>
                            <span className="font-mono text-xs text-[#8A8E9E] tabular-nums shrink-0">
                              {formatRuntime(ep.runtimeSeconds)}
                            </span>
                          </div>
                          <p className="mt-1.5 text-sm text-[#A0A3B1] line-clamp-2 leading-relaxed">
                            {ep.overview}
                          </p>
                          <div className="mt-2 flex items-center gap-3 text-xs text-[#8A8E9E]">
                            {ep.userData.played && (
                              <span className="inline-flex items-center gap-1 text-[#E5A93C]">
                                <Check className="h-3.5 w-3.5" />
                                Watched
                              </span>
                            )}
                            {ep.resolution && <span>{ep.resolution}</span>}
                            {ep.audioChannels && (
                              <>
                                <span>·</span>
                                <span>{ep.audioChannels}</span>
                              </>
                            )}
                          </div>
                        </div>
                      </div>
                    );
                  })}
                </div>
              )}
            </div>
          )}

          {/* Related titles */}
          {similar.length > 0 && (
            <div className="pt-4 border-t border-white/[0.07]">
              <h3 className="font-display text-lg font-semibold text-[#F4F4F6] mb-4">
                More Like This
              </h3>
              <div className="grid grid-cols-2 sm:grid-cols-4 gap-4">
                {similar.map((sim) => (
                  <MediaCard
                    key={sim.id}
                    item={sim}
                    variant="portrait"
                    onSelect={(next) => onSelectItem(next)}
                  />
                ))}
              </div>
            </div>
          )}
        </div>
      </div>
    </div>
  );
}

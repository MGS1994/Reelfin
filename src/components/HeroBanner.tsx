import { Check, Info, Play, Plus } from 'lucide-react';
import { formatRuntime, formatTimecode } from '../data/demoCatalog';
import type { MediaItem } from '../types/jellyfin';
import { MediaImage } from './MediaImage';

interface HeroBannerProps {
  items: MediaItem[];
  activeIndex: number;
  onSelectIndex: (index: number) => void;
  onPlay: (item: MediaItem) => void;
  onOpenDetails: (item: MediaItem) => void;
  onToggleFavorite: (item: MediaItem) => void;
}

export function HeroBanner({
  items,
  activeIndex,
  onSelectIndex,
  onPlay,
  onOpenDetails,
  onToggleFavorite,
}: HeroBannerProps) {
  const featured = items[activeIndex] ?? items[0];
  if (!featured) return null;

  const hasResume =
    !featured.userData.played &&
    featured.userData.playbackPositionSeconds > 15 &&
    featured.userData.playedPercentage < 95;

  const metaParts: string[] = [];
  if (featured.productionYear) metaParts.push(String(featured.productionYear));
  if (featured.runtimeSeconds > 0 && featured.type !== 'Series') {
    metaParts.push(formatRuntime(featured.runtimeSeconds));
  } else if (featured.seasonCount) {
    metaParts.push(`${featured.seasonCount} Season${featured.seasonCount > 1 ? 's' : ''}`);
  }
  if (featured.officialRating) metaParts.push(featured.officialRating);
  if (featured.genres.length > 0) metaParts.push(featured.genres.slice(0, 2).join(', '));
  if (featured.resolution) {
    metaParts.push(
      featured.videoRange ? `${featured.resolution} ${featured.videoRange}` : featured.resolution
    );
  }
  if (featured.audioChannels) metaParts.push(featured.audioChannels);

  return (
    <section
      aria-label="Featured title"
      className="relative min-h-[72vh] lg:min-h-[78vh] w-full overflow-hidden flex items-end"
    >
      {/* Full-bleed cinema backdrop */}
      <div className="absolute inset-0">
        <MediaImage
          key={featured.id}
          src={featured.backdropUrl || featured.posterUrl}
          alt={`${featured.name} backdrop`}
          title={featured.name}
          priority
          className="h-full w-full object-cover object-center transition-opacity duration-500"
        />
        {/* Measured multi-stop obsidian contrast scrims */}
        <div
          aria-hidden="true"
          className="absolute inset-0 bg-gradient-to-t from-[#070709] via-[#070709]/55 to-[#070709]/30"
        />
        <div
          aria-hidden="true"
          className="absolute inset-0 bg-gradient-to-r from-[#070709]/92 via-[#070709]/55 to-transparent"
        />
      </div>

      {/* Foreground editorial content */}
      <div className="relative z-10 mx-auto w-full max-w-[1440px] px-6 pb-14 pt-36 lg:px-10 lg:pb-16">
        <div className="flex flex-col lg:flex-row lg:items-end justify-between gap-8">
          <div className="max-w-2xl">
            {featured.tagline && (
              <p className="mb-3 text-sm font-medium tracking-wide text-[#E5A93C]">
                {featured.tagline}
              </p>
            )}

            <h1
              className="font-display font-bold tracking-tight text-[#F4F4F6] leading-[1.06]"
              style={{ fontSize: 'clamp(2.35rem, 4.5vw, 4rem)' }}
            >
              {featured.name}
            </h1>

            {/* Zero-pill unboxed metadata strip */}
            <div className="mt-4 flex flex-wrap items-center gap-x-2.5 gap-y-1 text-sm text-[#C7C9D3] tabular-nums">
              {metaParts.map((part, idx) => (
                <span key={`${part}-${idx}`} className="inline-flex items-center gap-2.5">
                  {idx > 0 && (
                    <span aria-hidden="true" className="text-[#5A5E70]">
                      ·
                    </span>
                  )}
                  <span>{part}</span>
                </span>
              ))}
              {featured.communityRating && (
                <span className="inline-flex items-center gap-2.5">
                  <span aria-hidden="true" className="text-[#5A5E70]">
                    ·
                  </span>
                  <span className="font-mono text-xs text-[#E5A93C]">
                    {featured.communityRating.toFixed(1)} / 10
                  </span>
                </span>
              )}
            </div>

            <p className="mt-4 text-[15px] leading-relaxed text-[#C7C9D3] max-w-[62ch] line-clamp-3">
              {featured.overview}
            </p>

            {/* Primary & secondary action controls */}
            <div className="mt-7 flex flex-wrap items-center gap-3">
              <button
                type="button"
                onClick={() => onPlay(featured)}
                className="inline-flex h-12 items-center gap-2.5 rounded-lg bg-[#E5A93C] px-6 text-sm font-semibold text-[#070709] hover:bg-[#F0B952] transition-colors duration-150 whitespace-nowrap shrink-0 cursor-pointer"
              >
                <Play className="h-4 w-4 fill-current" />
                {hasResume
                  ? `Resume · ${formatTimecode(featured.userData.playbackPositionSeconds)}`
                  : featured.type === 'Series'
                    ? 'Play Episode 1'
                    : 'Play Film'}
              </button>

              <button
                type="button"
                onClick={() => onOpenDetails(featured)}
                className="inline-flex h-12 items-center gap-2 rounded-lg bg-white/[0.08] border border-white/[0.12] px-5 text-sm font-medium text-[#F4F4F6] hover:bg-white/[0.14] transition-colors duration-150 whitespace-nowrap shrink-0 cursor-pointer backdrop-blur-sm"
              >
                <Info className="h-4 w-4" />
                More Details
              </button>

              <button
                type="button"
                onClick={() => onToggleFavorite(featured)}
                aria-label={featured.userData.isFavorite ? 'Remove from My List' : 'Add to My List'}
                className={`inline-flex h-12 items-center gap-2 rounded-lg border px-4 text-sm font-medium transition-colors duration-150 whitespace-nowrap shrink-0 cursor-pointer ${
                  featured.userData.isFavorite
                    ? 'bg-[#E5A93C]/15 border-[#E5A93C]/45 text-[#E5A93C]'
                    : 'bg-white/[0.05] border-white/[0.1] text-[#D7D9E2] hover:bg-white/[0.12]'
                }`}
              >
                {featured.userData.isFavorite ? (
                  <>
                    <Check className="h-4 w-4" />
                    In My List
                  </>
                ) : (
                  <>
                    <Plus className="h-4 w-4" />
                    My List
                  </>
                )}
              </button>
            </div>
          </div>

          {/* Minimal featured switcher bars */}
          {items.length > 1 && (
            <div className="flex items-center gap-2 self-start lg:self-end" role="tablist" aria-label="Featured titles">
              {items.map((item, idx) => {
                const isSelected = idx === activeIndex;
                return (
                  <button
                    key={item.id}
                    type="button"
                    role="tab"
                    aria-selected={isSelected}
                    aria-label={`Show ${item.name}`}
                    onClick={() => onSelectIndex(idx)}
                    className="group py-2 cursor-pointer"
                  >
                    <span
                      className={`block h-1 rounded-full transition-all duration-200 ${
                        isSelected
                          ? 'w-10 bg-[#E5A93C]'
                          : 'w-5 bg-white/25 group-hover:bg-white/50'
                      }`}
                    />
                  </button>
                );
              })}
            </div>
          )}
        </div>
      </div>
    </section>
  );
}

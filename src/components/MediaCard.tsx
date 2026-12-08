import { Check, Play } from 'lucide-react';
import { formatRuntime, formatTimecode } from '../data/demoCatalog';
import type { MediaItem } from '../types/jellyfin';
import { MediaImage } from './MediaImage';

interface MediaCardProps {
  item: MediaItem;
  variant?: 'portrait' | 'landscape';
  onSelect: (item: MediaItem) => void;
  onQuickPlay?: (item: MediaItem) => void;
}

export function MediaCard({
  item,
  variant = 'portrait',
  onSelect,
  onQuickPlay,
}: MediaCardProps) {
  const isLandscape = variant === 'landscape';
  const progress = Math.min(100, Math.max(0, item.userData.playedPercentage || 0));
  const showProgress = !item.userData.played && progress > 1 && progress < 97;

  const remainingSeconds = Math.max(0, item.runtimeSeconds - item.userData.playbackPositionSeconds);

  if (isLandscape) {
    const subtitleParts: string[] = [];
    if (item.type === 'Episode' && item.seriesName) {
      subtitleParts.push(item.seriesName);
      if (item.seasonNumber && item.episodeNumber) {
        subtitleParts.push(`S${item.seasonNumber} E${item.episodeNumber}`);
      }
    } else if (item.productionYear) {
      subtitleParts.push(String(item.productionYear));
    }
    if (showProgress && remainingSeconds > 0) {
      subtitleParts.push(`${formatRuntime(remainingSeconds)} left`);
    } else if (item.runtimeSeconds > 0) {
      subtitleParts.push(formatRuntime(item.runtimeSeconds));
    }

    return (
      <article className="group relative w-[290px] sm:w-[320px] shrink-0">
        <div
          role="button"
          tabIndex={0}
          onClick={() => (onQuickPlay ? onQuickPlay(item) : onSelect(item))}
          onKeyDown={(e) => {
            if (e.key === 'Enter' || e.key === ' ') {
              e.preventDefault();
              if (onQuickPlay) onQuickPlay(item);
              else onSelect(item);
            }
          }}
          className="relative aspect-video w-full overflow-hidden rounded-xl border border-white/[0.08] bg-[#111216] cursor-pointer focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[#E5A93C]"
        >
          <MediaImage
            src={item.backdropUrl || item.posterUrl}
            alt={item.name}
            title={item.name}
            className="h-full w-full object-cover transition-transform duration-300 ease-out group-hover:scale-[1.04]"
          />

          <div
            aria-hidden="true"
            className="absolute inset-0 bg-gradient-to-t from-[#070709]/85 via-[#070709]/20 to-transparent opacity-80 group-hover:opacity-95 transition-opacity duration-200"
          />

          {/* Centered hover play affordance */}
          <div className="absolute inset-0 flex items-center justify-center opacity-0 group-hover:opacity-100 transition-opacity duration-150">
            <span className="flex h-12 w-12 items-center justify-center rounded-full bg-[#E5A93C] text-[#070709] shadow-lg">
              <Play className="h-5 w-5 fill-current ml-0.5" />
            </span>
          </div>

          {/* Resume timestamp bottom right */}
          {showProgress && (
            <span className="absolute bottom-3 right-3 font-mono text-[11px] font-medium text-[#F4F4F6] bg-[#070709]/75 px-1.5 py-0.5 rounded tabular-nums">
              {formatTimecode(item.userData.playbackPositionSeconds)}
            </span>
          )}

          {/* Crisp progress bar hugging bottom edge */}
          {showProgress && (
            <div className="absolute inset-x-0 bottom-0 h-1 bg-white/15">
              <div
                className="h-full bg-[#E5A93C]"
                style={{ width: `${progress}%` }}
              />
            </div>
          )}
        </div>

        <div className="mt-2.5 flex items-start justify-between gap-3">
          <div className="min-w-0">
            <button
              type="button"
              onClick={() => onSelect(item)}
              className="block w-full truncate text-left font-display text-[15px] font-semibold text-[#F4F4F6] hover:text-[#E5A93C] transition-colors cursor-pointer"
            >
              {item.name}
            </button>
            <p className="mt-0.5 truncate text-xs text-[#9498A8] tabular-nums">
              {subtitleParts.join(' · ')}
            </p>
          </div>
        </div>
      </article>
    );
  }

  // Portrait poster card (Movies & Series)
  const metaItems: string[] = [];
  if (item.productionYear) metaItems.push(String(item.productionYear));
  if (item.communityRating) metaItems.push(item.communityRating.toFixed(1));
  if (item.resolution) metaItems.push(item.resolution);

  return (
    <article className="group relative flex flex-col">
      <div
        role="button"
        tabIndex={0}
        onClick={() => onSelect(item)}
        onKeyDown={(e) => {
          if (e.key === 'Enter' || e.key === ' ') {
            e.preventDefault();
            onSelect(item);
          }
        }}
        className="relative aspect-[3/4] w-full overflow-hidden rounded-xl border border-white/[0.08] bg-[#111216] cursor-pointer focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[#E5A93C]"
      >
        <MediaImage
          src={item.posterUrl || item.backdropUrl}
          alt={item.name}
          title={item.name}
          className="h-full w-full object-cover transition-transform duration-300 ease-out group-hover:scale-[1.04]"
        />

        <div
          aria-hidden="true"
          className="absolute inset-0 bg-gradient-to-t from-[#070709]/80 via-transparent to-transparent opacity-0 group-hover:opacity-100 transition-opacity duration-200"
        />

        {/* Subtle watched indicator top-right (icon + accessible label) */}
        {item.userData.played && (
          <span
            title="Watched"
            aria-label="Watched"
            className="absolute top-2.5 right-2.5 flex h-6 w-6 items-center justify-center rounded-full bg-[#070709]/80 border border-white/15 text-[#E5A93C]"
          >
            <Check className="h-3.5 w-3.5" strokeWidth={2.5} />
          </span>
        )}

        {/* Quick play button on hover */}
        {onQuickPlay && (
          <button
            type="button"
            aria-label={`Play ${item.name}`}
            onClick={(e) => {
              e.stopPropagation();
              onQuickPlay(item);
            }}
            className="absolute bottom-3 right-3 flex h-10 w-10 items-center justify-center rounded-full bg-[#E5A93C] text-[#070709] opacity-0 translate-y-1 group-hover:opacity-100 group-hover:translate-y-0 transition-all duration-150 hover:bg-[#F0B952] cursor-pointer shadow-lg"
          >
            <Play className="h-4 w-4 fill-current ml-0.5" />
          </button>
        )}

        {showProgress && (
          <div className="absolute inset-x-0 bottom-0 h-1 bg-white/15">
            <div className="h-full bg-[#E5A93C]" style={{ width: `${progress}%` }} />
          </div>
        )}
      </div>

      <div className="mt-2.5 min-w-0">
        <button
          type="button"
          onClick={() => onSelect(item)}
          className="block w-full truncate text-left font-display text-[15px] font-semibold text-[#F4F4F6] group-hover:text-[#E5A93C] transition-colors cursor-pointer"
        >
          {item.name}
        </button>
        <p className="mt-0.5 truncate text-xs text-[#9498A8] tabular-nums">
          {metaItems.join(' · ')}
        </p>
      </div>
    </article>
  );
}

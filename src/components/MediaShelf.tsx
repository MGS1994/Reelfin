import { useRef } from 'react';
import { ChevronLeft, ChevronRight } from 'lucide-react';
import type { MediaItem } from '../types/jellyfin';
import { MediaCard } from './MediaCard';

interface MediaShelfProps {
  title: string;
  subtitle?: string;
  items: MediaItem[];
  variant?: 'portrait' | 'landscape';
  onSelect: (item: MediaItem) => void;
  onQuickPlay?: (item: MediaItem) => void;
  actionLabel?: string;
  onAction?: () => void;
}

export function MediaShelf({
  title,
  subtitle,
  items,
  variant = 'portrait',
  onSelect,
  onQuickPlay,
  actionLabel,
  onAction,
}: MediaShelfProps) {
  const scrollRef = useRef<HTMLDivElement>(null);

  if (!items.length) return null;

  const scrollByAmount = (direction: 'left' | 'right') => {
    const el = scrollRef.current;
    if (!el) return;
    const distance = Math.max(320, el.clientWidth * 0.72);
    el.scrollBy({
      left: direction === 'left' ? -distance : distance,
      behavior: 'smooth',
    });
  };

  return (
    <section className="py-6">
      <div className="mb-4 flex items-end justify-between gap-4">
        <div className="min-w-0">
          <h2 className="font-display text-xl sm:text-2xl font-semibold tracking-tight text-[#F4F4F6]">
            {title}
          </h2>
          {subtitle && <p className="mt-1 text-xs text-[#9498A8]">{subtitle}</p>}
        </div>

        <div className="flex items-center gap-3 shrink-0">
          {actionLabel && onAction && (
            <button
              type="button"
              onClick={onAction}
              className="text-xs font-medium text-[#A0A3B1] hover:text-[#E5A93C] transition-colors whitespace-nowrap shrink-0 cursor-pointer"
            >
              {actionLabel}
            </button>
          )}

          {items.length > 3 && (
            <div className="hidden sm:flex items-center gap-1.5">
              <button
                type="button"
                aria-label={`Scroll ${title} left`}
                onClick={() => scrollByAmount('left')}
                className="flex h-8 w-8 items-center justify-center rounded-lg border border-white/[0.08] bg-[#111216] text-[#A0A3B1] hover:text-[#F4F4F6] hover:border-white/20 transition-colors cursor-pointer"
              >
                <ChevronLeft className="h-4 w-4" />
              </button>
              <button
                type="button"
                aria-label={`Scroll ${title} right`}
                onClick={() => scrollByAmount('right')}
                className="flex h-8 w-8 items-center justify-center rounded-lg border border-white/[0.08] bg-[#111216] text-[#A0A3B1] hover:text-[#F4F4F6] hover:border-white/20 transition-colors cursor-pointer"
              >
                <ChevronRight className="h-4 w-4" />
              </button>
            </div>
          )}
        </div>
      </div>

      {variant === 'landscape' ? (
        <div
          ref={scrollRef}
          className="flex gap-5 overflow-x-auto shelf-scroll pb-2"
        >
          {items.map((item) => (
            <MediaCard
              key={item.id}
              item={item}
              variant="landscape"
              onSelect={onSelect}
              onQuickPlay={onQuickPlay}
            />
          ))}
        </div>
      ) : (
        <div
          ref={scrollRef}
          className="grid grid-flow-col auto-cols-[165px] sm:auto-cols-[195px] lg:auto-cols-[212px] gap-5 overflow-x-auto shelf-scroll pb-2"
        >
          {items.map((item) => (
            <MediaCard
              key={item.id}
              item={item}
              variant="portrait"
              onSelect={onSelect}
              onQuickPlay={onQuickPlay}
            />
          ))}
        </div>
      )}
    </section>
  );
}

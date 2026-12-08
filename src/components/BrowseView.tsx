import { useEffect, useMemo, useRef, useState } from 'react';
import { Search, X } from 'lucide-react';
import type { ActiveNavTab, MediaItem, MediaLibrary, SortOption } from '../types/jellyfin';
import { MediaCard } from './MediaCard';

interface BrowseViewProps {
  tab: Exclude<ActiveNavTab, 'home'>;
  items: MediaItem[];
  libraries: MediaLibrary[];
  searchQuery: string;
  onSearchQueryChange: (q: string) => void;
  onSelect: (item: MediaItem) => void;
  onQuickPlay: (item: MediaItem) => void;
  isLoading: boolean;
}

const SORT_LABELS: Array<{ id: SortOption; label: string }> = [
  { id: 'featured', label: 'Featured' },
  { id: 'newest', label: 'Newest' },
  { id: 'rating', label: 'Top Rated' },
  { id: 'title', label: 'A–Z' },
  { id: 'runtime', label: 'Runtime' },
];

export function BrowseView({
  tab,
  items,
  searchQuery,
  onSearchQueryChange,
  onSelect,
  onQuickPlay,
  isLoading,
}: BrowseViewProps) {
  const [selectedGenre, setSelectedGenre] = useState<string>('All');
  const [sortBy, setSortBy] = useState<SortOption>('featured');
  const searchInputRef = useRef<HTMLInputElement>(null);

  useEffect(() => {
    setSelectedGenre('All');
    if (tab === 'search') {
      searchInputRef.current?.focus();
    }
  }, [tab]);

  const scopedItems = useMemo(() => {
    if (tab === 'movies') return items.filter((i) => i.type === 'Movie');
    if (tab === 'series') return items.filter((i) => i.type === 'Series');
    if (tab === 'mylist') return items.filter((i) => i.userData.isFavorite);
    return items;
  }, [items, tab]);

  const genres = useMemo(() => {
    const set = new Set<string>();
    scopedItems.forEach((item) => item.genres.forEach((g) => set.add(g)));
    return ['All', ...Array.from(set).sort()];
  }, [scopedItems]);

  const filteredItems = useMemo(() => {
    const q = searchQuery.trim().toLowerCase();
    const list = scopedItems.filter((item) => {
      if (selectedGenre !== 'All' && !item.genres.includes(selectedGenre)) {
        return false;
      }
      if (q) {
        const haystack = [
          item.name,
          item.overview,
          item.genres.join(' '),
          item.people.map((p) => p.name).join(' '),
          item.studios.join(' '),
          item.productionYear ? String(item.productionYear) : '',
        ]
          .join(' ')
          .toLowerCase();
        return haystack.includes(q);
      }
      return true;
    });

    const sorted = [...list];
    switch (sortBy) {
      case 'newest':
        sorted.sort((a, b) => (b.productionYear || 0) - (a.productionYear || 0));
        break;
      case 'rating':
        sorted.sort((a, b) => (b.communityRating || 0) - (a.communityRating || 0));
        break;
      case 'title':
        sorted.sort((a, b) => a.name.localeCompare(b.name));
        break;
      case 'runtime':
        sorted.sort((a, b) => b.runtimeSeconds - a.runtimeSeconds);
        break;
      default:
        break;
    }
    return sorted;
  }, [scopedItems, selectedGenre, searchQuery, sortBy]);

  const headings: Record<Exclude<ActiveNavTab, 'home'>, { title: string; subtitle: string }> = {
    movies: {
      title: 'Movies',
      subtitle: 'Direct Play and adaptive HLS films from your library.',
    },
    series: {
      title: 'Series',
      subtitle: 'Multi-season television and anthology collections.',
    },
    mylist: {
      title: 'My List',
      subtitle: 'Titles you have saved as favorites for quick access.',
    },
    search: {
      title: 'Search Library',
      subtitle: 'Find films, series, cast, directors, or genres across your server.',
    },
  };

  const currentHeading = headings[tab];

  return (
    <main className="mx-auto max-w-[1440px] px-6 pt-28 md:pt-24 pb-20 lg:px-10">
      <div className="flex flex-col md:flex-row md:items-end justify-between gap-6 border-b border-white/[0.07] pb-6">
        <div>
          <h1 className="font-display text-3xl sm:text-4xl font-bold tracking-tight text-[#F4F4F6]">
            {currentHeading.title}
          </h1>
          <p className="mt-1.5 text-sm text-[#9498A8]">{currentHeading.subtitle}</p>
        </div>

        {/* Search input */}
        <div className="relative w-full md:w-80">
          <Search className="pointer-events-none absolute left-3.5 top-1/2 h-4 w-4 -translate-y-1/2 text-[#7E8294]" />
          <input
            ref={searchInputRef}
            type="search"
            value={searchQuery}
            onChange={(e) => onSearchQueryChange(e.target.value)}
            placeholder="Search titles, cast, genres..."
            aria-label="Search library"
            className="h-11 w-full rounded-lg border border-white/[0.1] bg-[#111216] pl-10 pr-9 text-sm text-[#F4F4F6] placeholder-[#6E7285] focus:border-[#E5A93C] focus:outline-none"
          />
          {searchQuery && (
            <button
              type="button"
              aria-label="Clear search"
              onClick={() => onSearchQueryChange('')}
              className="absolute right-2.5 top-1/2 -translate-y-1/2 p-1 text-[#8A8E9E] hover:text-[#F4F4F6] cursor-pointer"
            >
              <X className="h-4 w-4" />
            </button>
          )}
        </div>
      </div>

      {/* Filter & Sort toolbar */}
      <div className="mt-5 flex flex-col lg:flex-row lg:items-center justify-between gap-4">
        {/* Genre filter buttons */}
        <div className="flex items-center gap-1.5 overflow-x-auto shelf-scroll pb-1">
          {genres.map((genre) => {
            const active = selectedGenre === genre;
            return (
              <button
                key={genre}
                type="button"
                onClick={() => setSelectedGenre(genre)}
                className={`h-9 rounded-lg px-3.5 text-xs font-medium whitespace-nowrap shrink-0 transition-colors cursor-pointer ${
                  active
                    ? 'bg-[#E5A93C] text-[#070709] font-semibold'
                    : 'bg-[#121319] text-[#A0A3B1] hover:text-[#F4F4F6] hover:bg-[#1A1C24]'
                }`}
              >
                {genre}
              </button>
            );
          })}
        </div>

        {/* Sort segmented control */}
        <div className="flex items-center gap-1 rounded-lg bg-[#111216] p-1 border border-white/[0.07] self-start lg:self-auto overflow-x-auto max-w-full">
          {SORT_LABELS.map((option) => {
            const active = sortBy === option.id;
            return (
              <button
                key={option.id}
                type="button"
                onClick={() => setSortBy(option.id)}
                className={`px-3 py-1.5 text-xs font-medium rounded-md whitespace-nowrap shrink-0 cursor-pointer transition-colors ${
                  active
                    ? 'bg-white/[0.12] text-[#F4F4F6]'
                    : 'text-[#8A8E9E] hover:text-[#D7D9E2]'
                }`}
              >
                {option.label}
              </button>
            );
          })}
        </div>
      </div>

      {/* Results count */}
      <p className="mt-5 text-xs text-[#7E8294] tabular-nums">
        {isLoading
          ? 'Loading library...'
          : `${filteredItems.length} ${filteredItems.length === 1 ? 'title' : 'titles'}`}
      </p>

      {/* Poster grid */}
      {isLoading ? (
        <div className="mt-6 grid grid-cols-2 sm:grid-cols-3 md:grid-cols-4 lg:grid-cols-5 xl:grid-cols-6 gap-5">
          {Array.from({ length: 6 }).map((_, idx) => (
            <div
              key={idx}
              className="aspect-[3/4] rounded-xl bg-[#121319] animate-pulse border border-white/[0.05]"
            />
          ))}
        </div>
      ) : filteredItems.length === 0 ? (
        <div className="mt-12 rounded-2xl border border-white/[0.07] bg-[#0E0F14] px-6 py-16 text-center">
          <h2 className="font-display text-xl font-semibold text-[#F4F4F6]">
            {tab === 'mylist' && !searchQuery ? 'Your list is empty' : 'No matching titles'}
          </h2>
          <p className="mt-2 text-sm text-[#8A8E9E] max-w-md mx-auto">
            {tab === 'mylist' && !searchQuery
              ? 'Open any movie or series and select My List to bookmark it for later.'
              : 'Try clearing your search filter or selecting a different genre.'}
          </p>
          {(searchQuery || selectedGenre !== 'All') && (
            <button
              type="button"
              onClick={() => {
                onSearchQueryChange('');
                setSelectedGenre('All');
              }}
              className="mt-5 h-10 rounded-lg bg-[#E5A93C] px-5 text-xs font-semibold text-[#070709] hover:bg-[#F0B952] cursor-pointer"
            >
              Reset Filters
            </button>
          )}
        </div>
      ) : (
        <div className="mt-6 grid grid-cols-2 sm:grid-cols-3 md:grid-cols-4 lg:grid-cols-5 xl:grid-cols-6 gap-x-5 gap-y-8">
          {filteredItems.map((item) => (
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
    </main>
  );
}

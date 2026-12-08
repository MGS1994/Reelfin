import { Bookmark, Clapperboard, Home, Search, Tv } from 'lucide-react';
import type { ActiveNavTab } from '../types/jellyfin';

interface AndroidBottomNavProps {
  activeTab: ActiveNavTab;
  onSelectTab: (tab: ActiveNavTab) => void;
}

const ITEMS: Array<{ id: ActiveNavTab; label: string; Icon: typeof Home }> = [
  { id: 'home', label: 'Home', Icon: Home },
  { id: 'movies', label: 'Movies', Icon: Clapperboard },
  { id: 'series', label: 'Series', Icon: Tv },
  { id: 'mylist', label: 'My List', Icon: Bookmark },
  { id: 'search', label: 'Search', Icon: Search },
];

export function AndroidBottomNav({ activeTab, onSelectTab }: AndroidBottomNavProps) {
  return (
    <nav
      aria-label="Mobile bottom navigation"
      className="fixed inset-x-0 bottom-0 z-40 md:hidden border-t border-white/[0.08] bg-[#0B0C10]/95 backdrop-blur-md"
      style={{ paddingBottom: 'env(safe-area-inset-bottom, 0px)' }}
    >
      <div className="grid h-[60px] grid-cols-5 items-center">
        {ITEMS.map(({ id, label, Icon }) => {
          const active = activeTab === id;
          return (
            <button
              key={id}
              type="button"
              onClick={() => onSelectTab(id)}
              aria-current={active ? 'page' : undefined}
              className={`flex min-h-[48px] flex-col items-center justify-center gap-1 transition-colors cursor-pointer ${
                active ? 'text-[#E5A93C]' : 'text-[#8A8E9E] hover:text-[#D7D9E2]'
              }`}
            >
              <Icon className="h-5 w-5" strokeWidth={active ? 2.2 : 1.75} />
              <span className="text-[10px] font-medium tracking-tight leading-none whitespace-nowrap">
                {label}
              </span>
            </button>
          );
        })}
      </div>
    </nav>
  );
}

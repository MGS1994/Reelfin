import type { ActiveNavTab, ServerConnection } from '../types/jellyfin';

interface NavbarProps {
  activeTab: ActiveNavTab;
  onSelectTab: (tab: ActiveNavTab) => void;
  connection: ServerConnection;
  onOpenServerModal: () => void;
  scrolled: boolean;
}

const NAV_ITEMS: Array<{ id: ActiveNavTab; label: string }> = [
  { id: 'home', label: 'Home' },
  { id: 'movies', label: 'Movies' },
  { id: 'series', label: 'Series' },
  { id: 'mylist', label: 'My List' },
  { id: 'search', label: 'Search' },
];

export function Navbar({
  activeTab,
  onSelectTab,
  connection,
  onOpenServerModal,
  scrolled,
}: NavbarProps) {
  return (
    <header
      className={`fixed inset-x-0 top-0 z-40 transition-colors duration-200 ${
        scrolled
          ? 'bg-[#070709]/92 backdrop-blur-md border-b border-white/[0.07]'
          : 'bg-gradient-to-b from-[#070709]/90 via-[#070709]/45 to-transparent'
      }`}
    >
      <div className="mx-auto flex h-14 md:h-16 max-w-[1440px] items-center justify-between gap-8 px-5 md:px-6 lg:px-10">
        {/* Zone 1: Single-element brand wordmark */}
        <button
          type="button"
          onClick={() => onSelectTab('home')}
          className="font-display text-xl font-bold tracking-tight text-[#F4F4F6] whitespace-nowrap shrink-0 cursor-pointer hover:text-[#E5A93C] transition-colors duration-150"
        >
          ReelFin
        </button>

        {/* Zone 2: Clean single-line text navigation links */}
        <nav
          aria-label="Primary navigation"
          className="hidden md:flex items-center gap-7 text-sm font-medium"
        >
          {NAV_ITEMS.map((item) => {
            const isActive = activeTab === item.id;
            return (
              <button
                key={item.id}
                type="button"
                onClick={() => onSelectTab(item.id)}
                className={`relative py-1 whitespace-nowrap shrink-0 cursor-pointer transition-colors duration-150 ${
                  isActive
                    ? 'text-[#F4F4F6]'
                    : 'text-[#A0A3B1] hover:text-[#F4F4F6]'
                }`}
              >
                {item.label}
                <span
                  aria-hidden="true"
                  className={`absolute inset-x-0 -bottom-0.5 h-[2px] rounded-full bg-[#E5A93C] transition-opacity duration-150 ${
                    isActive ? 'opacity-100' : 'opacity-0'
                  }`}
                />
              </button>
            );
          })}
        </nav>

        {/* Zone 3: Single primary action button */}
        <div className="shrink-0">
          <button
            type="button"
            onClick={onOpenServerModal}
            className="h-10 px-4 text-sm font-semibold rounded-lg whitespace-nowrap shrink-0 cursor-pointer transition-colors duration-150 bg-[#E5A93C] text-[#070709] hover:bg-[#F0B952] max-w-[190px] truncate"
          >
            {connection.mode === 'jellyfin' ? connection.serverName : 'Connect Server'}
          </button>
        </div>
      </div>
    </header>
  );
}

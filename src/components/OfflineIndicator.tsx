import { WifiOff } from 'lucide-react';
import { useOnlineStatus } from '../hooks/useOnlineStatus';

export function OfflineIndicator() {
  const isOnline = useOnlineStatus();

  if (isOnline) return null;

  return (
    <div
      role="status"
      className="fixed bottom-20 md:bottom-5 left-4 z-50 flex items-center gap-2 rounded-lg border border-[#E5A93C]/40 bg-[#14151C]/95 px-3.5 py-2 text-xs font-medium text-[#F4F4F6] shadow-xl backdrop-blur-md"
    >
      <WifiOff className="h-3.5 w-3.5 text-[#E5A93C] shrink-0" />
      <span>Offline mode — cached interface active</span>
    </div>
  );
}

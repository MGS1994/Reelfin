import { useState } from 'react';
import { Film } from 'lucide-react';

interface MediaImageProps {
  src?: string;
  alt: string;
  title?: string;
  className?: string;
  priority?: boolean;
}

export function MediaImage({ src, alt, title, className = '', priority = false }: MediaImageProps) {
  const [failed, setFailed] = useState(false);

  if (!src || failed) {
    return (
      <div
        className={`flex flex-col items-center justify-center bg-gradient-to-br from-[#181922] via-[#111217] to-[#0B0C10] p-4 text-center ${className}`}
        role="img"
        aria-label={alt}
      >
        <Film className="h-7 w-7 text-[#5A5E70] mb-2" strokeWidth={1.5} />
        {title && (
          <span className="font-display text-xs font-medium text-[#A0A3B1] line-clamp-2 max-w-[16ch]">
            {title}
          </span>
        )}
      </div>
    );
  }

  return (
    <img
      src={src}
      alt={alt}
      referrerPolicy="no-referrer"
      loading={priority ? 'eager' : 'lazy'}
      onError={() => setFailed(true)}
      className={className}
    />
  );
}

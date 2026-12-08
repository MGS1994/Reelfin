import { useCallback, useEffect, useRef, useState } from 'react';
import Hls from 'hls.js';
import {
  ArrowLeft,
  Captions,
  Check,
  ListVideo,
  Maximize,
  Minimize,
  Pause,
  PictureInPicture2,
  Play,
  RotateCcw,
  RotateCw,
  Settings,
  SkipForward,
  Volume2,
  VolumeX,
} from 'lucide-react';
import { formatTimecode } from '../data/demoCatalog';
import { buildJellyfinStreamUrl, reportPlaybackState } from '../services/jellyfinApi';
import type { MediaItem, ServerConnection } from '../types/jellyfin';

interface VideoPlayerModalProps {
  item: MediaItem;
  startAtSeconds?: number;
  nextEpisode?: MediaItem | null;
  connection: ServerConnection;
  onClose: () => void;
  onPlayNext?: (nextItem: MediaItem) => void;
  onProgressUpdate: (itemId: string, positionSeconds: number, durationSeconds: number) => void;
}

type StreamQualityId = 'direct' | 'hls-high' | 'hls-med' | 'hls-low';

const QUALITY_OPTIONS: Array<{ id: StreamQualityId; label: string; mode: 'direct' | 'hls'; bitrate?: number }> = [
  { id: 'direct', label: 'Direct Stream (Original)', mode: 'direct' },
  { id: 'hls-high', label: 'HLS Transcode · 1080p (12 Mbps)', mode: 'hls', bitrate: 12_000_000 },
  { id: 'hls-med', label: 'HLS Transcode · 720p (6 Mbps)', mode: 'hls', bitrate: 6_000_000 },
  { id: 'hls-low', label: 'HLS Transcode · 480p (2.5 Mbps)', mode: 'hls', bitrate: 2_500_000 },
];

const SPEED_OPTIONS = [0.75, 1, 1.25, 1.5, 2];

export function VideoPlayerModal({
  item,
  startAtSeconds,
  nextEpisode,
  connection,
  onClose,
  onPlayNext,
  onProgressUpdate,
}: VideoPlayerModalProps) {
  const containerRef = useRef<HTMLDivElement>(null);
  const videoRef = useRef<HTMLVideoElement>(null);
  const hlsRef = useRef<Hls | null>(null);
  const hideTimerRef = useRef<number | null>(null);
  const lastReportRef = useRef<number>(0);

  const [isPlaying, setIsPlaying] = useState(false);
  const [isBuffering, setIsBuffering] = useState(true);
  const [currentTime, setCurrentTime] = useState(0);
  const [duration, setDuration] = useState(item.runtimeSeconds || 0);
  const [bufferedEnd, setBufferedEnd] = useState(0);
  const [volume, setVolume] = useState(1);
  const [muted, setMuted] = useState(false);
  const [isFullscreen, setIsFullscreen] = useState(false);
  const [showHud, setShowHud] = useState(true);
  const [playbackRate, setPlaybackRate] = useState(1);
  const [activeSubtitleIndex, setActiveSubtitleIndex] = useState<number | null>(null);
  const [selectedAudioIndex, setSelectedAudioIndex] = useState<number | undefined>(
    item.audioStreams.find((s) => s.isDefault)?.index ?? item.audioStreams[0]?.index
  );
  const [qualityId, setQualityId] = useState<StreamQualityId>('direct');
  const [openMenu, setOpenMenu] = useState<'none' | 'settings' | 'subtitles' | 'chapters'>('none');
  const [hoverTime, setHoverTime] = useState<number | null>(null);
  const [hoverPercent, setHoverPercent] = useState(0);
  const [playerError, setPlayerError] = useState<string | null>(null);

  const initialSeekSeconds =
    startAtSeconds !== undefined
      ? startAtSeconds
      : !item.userData.played && item.userData.playbackPositionSeconds > 10 && item.userData.playedPercentage < 95
        ? item.userData.playbackPositionSeconds
        : 0;

  const scheduleHideHud = useCallback(() => {
    setShowHud(true);
    if (hideTimerRef.current) {
      window.clearTimeout(hideTimerRef.current);
    }
    hideTimerRef.current = window.setTimeout(() => {
      if (videoRef.current && !videoRef.current.paused && openMenu === 'none') {
        setShowHud(false);
      }
    }, 3200);
  }, [openMenu]);

  // Lock body scroll while player is open
  useEffect(() => {
    document.body.style.overflow = 'hidden';
    return () => {
      document.body.style.overflow = '';
    };
  }, []);

  // Load media source (Direct MP4 or HLS via hls.js)
  useEffect(() => {
    const video = videoRef.current;
    if (!video) return;

    setPlayerError(null);
    setIsBuffering(true);

    if (hlsRef.current) {
      hlsRef.current.destroy();
      hlsRef.current = null;
    }

    const selectedQuality = QUALITY_OPTIONS.find((q) => q.id === qualityId) ?? QUALITY_OPTIONS[0];
    let sourceUrl = item.streamUrl || '';
    let useHls = false;

    if (connection.mode === 'jellyfin') {
      sourceUrl = buildJellyfinStreamUrl(connection, item, {
        mode: selectedQuality.mode,
        audioStreamIndex: selectedAudioIndex,
        maxBitrate: selectedQuality.bitrate,
      });
      useHls = selectedQuality.mode === 'hls';
    } else if (item.hlsUrl && selectedQuality.mode === 'hls') {
      sourceUrl = item.hlsUrl;
      useHls = true;
    }

    if (!sourceUrl) {
      setPlayerError('No playable stream URL is available for this media item.');
      setIsBuffering(false);
      return;
    }

    const seekTarget = currentTime > 2 ? currentTime : initialSeekSeconds;

    const startPlayback = () => {
      if (seekTarget > 0 && Number.isFinite(video.duration) && seekTarget < video.duration - 2) {
        video.currentTime = seekTarget;
      }
      video.playbackRate = playbackRate;
      video
        .play()
        .then(() => {
          setIsPlaying(true);
          if (connection.mode === 'jellyfin') {
            reportPlaybackState(connection, 'start', {
              itemId: item.id,
              mediaSourceId: item.mediaSourceId,
              positionSeconds: video.currentTime,
              isPaused: false,
              playMethod: useHls ? 'Transcode' : 'DirectStream',
            });
          }
        })
        .catch(() => {
          setIsPlaying(false);
        });
    };

    if (useHls && Hls.isSupported()) {
      const hls = new Hls({
        enableWorker: true,
        lowLatencyMode: false,
      });
      hlsRef.current = hls;
      hls.loadSource(sourceUrl);
      hls.attachMedia(video);
      hls.on(Hls.Events.MANIFEST_PARSED, () => {
        startPlayback();
      });
      hls.on(Hls.Events.ERROR, (_, data) => {
        if (data.fatal) {
          setPlayerError('Stream playback interrupted. Try switching stream quality in Settings.');
          setIsBuffering(false);
        }
      });
    } else {
      video.src = sourceUrl;
      video.load();
      const onLoadedMetadata = () => {
        if (Number.isFinite(video.duration) && video.duration > 0) {
          setDuration(video.duration);
        }
        startPlayback();
      };
      video.addEventListener('loadedmetadata', onLoadedMetadata, { once: true });
      return () => {
        video.removeEventListener('loadedmetadata', onLoadedMetadata);
      };
    }

    return () => {
      if (hlsRef.current) {
        hlsRef.current.destroy();
        hlsRef.current = null;
      }
    };
  }, [item.id, qualityId, selectedAudioIndex, connection]);

  // Apply playback rate & subtitles
  useEffect(() => {
    const video = videoRef.current;
    if (!video) return;
    video.playbackRate = playbackRate;
  }, [playbackRate]);

  useEffect(() => {
    const video = videoRef.current;
    if (!video) return;
    const tracks = video.textTracks;
    for (let i = 0; i < tracks.length; i++) {
      const track = tracks[i];
      const stream = item.subtitleStreams[i];
      if (stream && activeSubtitleIndex === stream.index) {
        track.mode = 'showing';
      } else {
        track.mode = 'hidden';
      }
    }
  }, [activeSubtitleIndex, item.subtitleStreams]);

  // Save progress on unmount
  useEffect(() => {
    return () => {
      const video = videoRef.current;
      if (video && video.currentTime > 1) {
        const dur = Number.isFinite(video.duration) && video.duration > 0 ? video.duration : duration;
        onProgressUpdate(item.id, video.currentTime, dur);
        if (connection.mode === 'jellyfin') {
          reportPlaybackState(connection, 'stop', {
            itemId: item.id,
            mediaSourceId: item.mediaSourceId,
            positionSeconds: video.currentTime,
            isPaused: true,
            playMethod: qualityId === 'direct' ? 'DirectStream' : 'Transcode',
          });
        }
      }
    };
  }, [item.id, item.mediaSourceId, duration, connection, qualityId, onProgressUpdate]);

  const togglePlay = useCallback(() => {
    const video = videoRef.current;
    if (!video) return;
    if (video.paused) {
      video.play().catch(() => {});
    } else {
      video.pause();
    }
    scheduleHideHud();
  }, [scheduleHideHud]);

  const seekBy = useCallback(
    (delta: number) => {
      const video = videoRef.current;
      if (!video) return;
      const target = Math.max(0, Math.min(video.duration || duration, video.currentTime + delta));
      video.currentTime = target;
      setCurrentTime(target);
      scheduleHideHud();
    },
    [duration, scheduleHideHud]
  );

  const seekTo = useCallback(
    (seconds: number) => {
      const video = videoRef.current;
      if (!video) return;
      const clamped = Math.max(0, Math.min(video.duration || duration, seconds));
      video.currentTime = clamped;
      setCurrentTime(clamped);
      scheduleHideHud();
    },
    [duration, scheduleHideHud]
  );

  const toggleMute = useCallback(() => {
    const video = videoRef.current;
    if (!video) return;
    video.muted = !video.muted;
    setMuted(video.muted);
    scheduleHideHud();
  }, [scheduleHideHud]);

  const changeVolume = useCallback(
    (nextVol: number) => {
      const video = videoRef.current;
      if (!video) return;
      const clamped = Math.max(0, Math.min(1, nextVol));
      video.volume = clamped;
      video.muted = clamped === 0;
      setVolume(clamped);
      setMuted(clamped === 0);
      scheduleHideHud();
    },
    [scheduleHideHud]
  );

  const toggleFullscreen = useCallback(async () => {
    const el = containerRef.current;
    if (!el) return;
    try {
      if (!document.fullscreenElement) {
        await el.requestFullscreen();
      } else {
        await document.exitFullscreen();
      }
    } catch {
      // Ignore fullscreen denial in restricted iframes
    }
  }, []);

  const togglePiP = useCallback(async () => {
    const video = videoRef.current;
    if (!video || !document.pictureInPictureEnabled) return;
    try {
      if (document.pictureInPictureElement) {
        await document.exitPictureInPicture();
      } else {
        await video.requestPictureInPicture();
      }
    } catch {
      // Ignore PiP rejection
    }
  }, []);

  useEffect(() => {
    const onFsChange = () => setIsFullscreen(Boolean(document.fullscreenElement));
    document.addEventListener('fullscreenchange', onFsChange);
    return () => document.removeEventListener('fullscreenchange', onFsChange);
  }, []);

  // Cinema keyboard shortcuts
  useEffect(() => {
    const onKeyDown = (e: KeyboardEvent) => {
      if (e.target instanceof HTMLInputElement || e.target instanceof HTMLTextAreaElement) return;
      switch (e.key.toLowerCase()) {
        case ' ':
        case 'k':
          e.preventDefault();
          togglePlay();
          break;
        case 'arrowleft':
          e.preventDefault();
          seekBy(-5);
          break;
        case 'arrowright':
          e.preventDefault();
          seekBy(5);
          break;
        case 'j':
          e.preventDefault();
          seekBy(-10);
          break;
        case 'l':
          e.preventDefault();
          seekBy(10);
          break;
        case 'arrowup':
          e.preventDefault();
          changeVolume(volume + 0.1);
          break;
        case 'arrowdown':
          e.preventDefault();
          changeVolume(volume - 0.1);
          break;
        case 'm':
          e.preventDefault();
          toggleMute();
          break;
        case 'f':
          e.preventDefault();
          toggleFullscreen();
          break;
        case 'c':
          e.preventDefault();
          if (item.subtitleStreams.length > 0) {
            setActiveSubtitleIndex((prev) =>
              prev === null ? item.subtitleStreams[0].index : null
            );
          }
          break;
        case 'escape':
          if (openMenu !== 'none') {
            setOpenMenu('none');
          } else if (!document.fullscreenElement) {
            onClose();
          }
          break;
      }
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [
    togglePlay,
    seekBy,
    changeVolume,
    volume,
    toggleMute,
    toggleFullscreen,
    item.subtitleStreams,
    openMenu,
    onClose,
  ]);

  const handleTimeUpdate = () => {
    const video = videoRef.current;
    if (!video) return;
    const pos = video.currentTime;
    const dur = Number.isFinite(video.duration) && video.duration > 0 ? video.duration : duration;
    setCurrentTime(pos);
    if (dur > 0 && dur !== duration) setDuration(dur);

    if (video.buffered.length > 0) {
      setBufferedEnd(video.buffered.end(video.buffered.length - 1));
    }

    const now = Date.now();
    if (now - lastReportRef.current > 5000) {
      lastReportRef.current = now;
      onProgressUpdate(item.id, pos, dur);
      if (connection.mode === 'jellyfin') {
        reportPlaybackState(connection, 'progress', {
          itemId: item.id,
          mediaSourceId: item.mediaSourceId,
          positionSeconds: pos,
          isPaused: video.paused,
          playMethod: qualityId === 'direct' ? 'DirectStream' : 'Transcode',
        });
      }
    }
  };

  const handleVideoError = () => {
    // On Jellyfin, if Direct Stream fails due to browser container/codec support, automatically fall back to HLS transcoding!
    if (connection.mode === 'jellyfin' && qualityId === 'direct') {
      setQualityId('hls-high');
      return;
    }
    setPlayerError('Unable to decode this video stream in your browser. Try selecting HLS Transcode in settings.');
    setIsBuffering(false);
  };

  const progressPct = duration > 0 ? Math.min(100, (currentTime / duration) * 100) : 0;
  const bufferedPct = duration > 0 ? Math.min(100, (bufferedEnd / duration) * 100) : 0;
  const remainingSeconds = Math.max(0, duration - currentTime);
  const showUpNext = Boolean(nextEpisode && duration > 60 && remainingSeconds <= 20);

  return (
    <div
      ref={containerRef}
      onMouseMove={scheduleHideHud}
      onClick={() => {
        if (openMenu !== 'none') setOpenMenu('none');
      }}
      className={`fixed inset-0 z-50 bg-black flex flex-col justify-center select-none ${
        showHud ? 'cursor-default' : 'cursor-none'
      }`}
      role="dialog"
      aria-modal="true"
      aria-label={`Playing ${item.name}`}
    >
      {/* Video surface */}
      <video
        ref={videoRef}
        crossOrigin="anonymous"
        playsInline
        onClick={(e) => {
          e.stopPropagation();
          if (openMenu !== 'none') {
            setOpenMenu('none');
          } else {
            togglePlay();
          }
        }}
        onDoubleClick={toggleFullscreen}
        onPlay={() => {
          setIsPlaying(true);
          setIsBuffering(false);
          scheduleHideHud();
        }}
        onPause={() => {
          setIsPlaying(false);
          setShowHud(true);
          if (videoRef.current) {
            onProgressUpdate(item.id, videoRef.current.currentTime, duration);
          }
        }}
        onWaiting={() => setIsBuffering(true)}
        onCanPlay={() => setIsBuffering(false)}
        onTimeUpdate={handleTimeUpdate}
        onEnded={() => {
          onProgressUpdate(item.id, duration, duration);
          setIsPlaying(false);
          setShowHud(true);
        }}
        onError={handleVideoError}
        className="h-full w-full object-contain bg-black"
      >
        {item.subtitleStreams.map(
          (sub) =>
            sub.subtitleUrl && (
              <track
                key={sub.index}
                kind="subtitles"
                label={sub.displayTitle}
                srcLang={sub.language || 'en'}
                src={sub.subtitleUrl}
              />
            )
        )}
      </video>

      {/* Center buffering spinner */}
      {isBuffering && !playerError && (
        <div className="pointer-events-none absolute inset-0 flex items-center justify-center">
          <div className="h-12 w-12 rounded-full border-2 border-white/15 border-t-[#E5A93C] animate-spin" />
        </div>
      )}

      {/* Playback error overlay */}
      {playerError && (
        <div className="absolute inset-0 z-30 flex items-center justify-center bg-black/85 p-6">
          <div className="max-w-md rounded-2xl border border-white/10 bg-[#111216] p-6 text-center">
            <h3 className="font-display text-lg font-semibold text-[#F4F4F6]">
              Playback Interrupted
            </h3>
            <p className="mt-2 text-sm text-[#A0A3B1]">{playerError}</p>
            <div className="mt-5 flex items-center justify-center gap-3">
              {connection.mode === 'jellyfin' && qualityId === 'direct' && (
                <button
                  type="button"
                  onClick={() => setQualityId('hls-high')}
                  className="h-10 rounded-lg bg-[#E5A93C] px-4 text-sm font-semibold text-[#070709] hover:bg-[#F0B952] cursor-pointer"
                >
                  Switch to HLS Transcode
                </button>
              )}
              <button
                type="button"
                onClick={onClose}
                className="h-10 rounded-lg border border-white/15 px-4 text-sm font-medium text-[#F4F4F6] hover:bg-white/10 cursor-pointer"
              >
                Close Player
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Up Next card near episode end */}
      {showUpNext && nextEpisode && onPlayNext && (
        <div
          onClick={(e) => e.stopPropagation()}
          className="absolute bottom-28 right-6 z-30 w-80 rounded-xl border border-white/12 bg-[#111216]/95 p-4 backdrop-blur-md shadow-2xl"
        >
          <p className="text-xs font-medium text-[#E5A93C]">Up Next</p>
          <p className="mt-1 font-display text-base font-semibold text-[#F4F4F6] truncate">
            {nextEpisode.episodeNumber ? `${nextEpisode.episodeNumber}. ` : ''}
            {nextEpisode.name}
          </p>
          <p className="mt-1 text-xs text-[#9498A8] line-clamp-2">{nextEpisode.overview}</p>
          <button
            type="button"
            onClick={() => onPlayNext(nextEpisode)}
            className="mt-3 inline-flex h-9 w-full items-center justify-center gap-2 rounded-lg bg-[#E5A93C] text-xs font-semibold text-[#070709] hover:bg-[#F0B952] cursor-pointer"
          >
            <SkipForward className="h-3.5 w-3.5" />
            Play Next Episode
          </button>
        </div>
      )}

      {/* Top HUD bar */}
      <div
        onClick={(e) => e.stopPropagation()}
        className={`absolute inset-x-0 top-0 z-20 bg-gradient-to-b from-black/85 via-black/45 to-transparent px-6 pt-5 pb-12 transition-opacity duration-200 ${
          showHud ? 'opacity-100' : 'opacity-0 pointer-events-none'
        }`}
      >
        <div className="flex items-center justify-between gap-4">
          <div className="flex items-center gap-4 min-w-0">
            <button
              type="button"
              onClick={onClose}
              aria-label="Exit player"
              className="flex h-10 w-10 items-center justify-center rounded-full bg-white/[0.08] text-[#F4F4F6] hover:bg-white/[0.16] transition-colors shrink-0 cursor-pointer"
            >
              <ArrowLeft className="h-5 w-5" />
            </button>
            <div className="min-w-0">
              <h2 className="font-display text-base sm:text-lg font-semibold text-[#F4F4F6] truncate">
                {item.seriesName ? `${item.seriesName} · ` : ''}
                {item.name}
              </h2>
              <p className="text-xs text-[#A0A3B1] truncate tabular-nums">
                {[
                  item.seasonNumber && item.episodeNumber
                    ? `Season ${item.seasonNumber}, Episode ${item.episodeNumber}`
                    : item.productionYear
                      ? String(item.productionYear)
                      : null,
                  item.resolution,
                  item.audioChannels,
                  qualityId === 'direct' ? 'Direct Play' : 'HLS Transcode',
                ]
                  .filter(Boolean)
                  .join(' · ')}
              </p>
            </div>
          </div>
        </div>
      </div>

      {/* Bottom HUD controls */}
      <div
        onClick={(e) => e.stopPropagation()}
        className={`absolute inset-x-0 bottom-0 z-20 bg-gradient-to-t from-black/92 via-black/60 to-transparent px-6 pt-14 pb-5 transition-opacity duration-200 ${
          showHud ? 'opacity-100' : 'opacity-0 pointer-events-none'
        }`}
      >
        {/* Seekable Timeline */}
        <div className="relative mb-4 group/bar">
          {hoverTime !== null && (
            <div
              className="pointer-events-none absolute -top-8 -translate-x-1/2 rounded bg-[#14151C] border border-white/10 px-2 py-0.5 font-mono text-[11px] text-[#F4F4F6] tabular-nums"
              style={{ left: `${Math.min(95, Math.max(5, hoverPercent))}%` }}
            >
              {formatTimecode(hoverTime)}
            </div>
          )}

          <div
            role="slider"
            tabIndex={0}
            aria-label="Seek timeline"
            aria-valuemin={0}
            aria-valuemax={Math.round(duration)}
            aria-valuenow={Math.round(currentTime)}
            onMouseMove={(e) => {
              const rect = e.currentTarget.getBoundingClientRect();
              const ratio = Math.max(0, Math.min(1, (e.clientX - rect.left) / rect.width));
              setHoverPercent(ratio * 100);
              setHoverTime(ratio * duration);
            }}
            onMouseLeave={() => setHoverTime(null)}
            onClick={(e) => {
              const rect = e.currentTarget.getBoundingClientRect();
              const ratio = Math.max(0, Math.min(1, (e.clientX - rect.left) / rect.width));
              seekTo(ratio * duration);
            }}
            className="relative flex h-5 items-center cursor-pointer"
          >
            <div className="relative h-1.5 w-full rounded-full bg-white/20 overflow-hidden group-hover/bar:h-2 transition-all">
              {/* Buffered track */}
              <div
                className="absolute inset-y-0 left-0 bg-white/30"
                style={{ width: `${bufferedPct}%` }}
              />
              {/* Played progress */}
              <div
                className="absolute inset-y-0 left-0 bg-[#E5A93C]"
                style={{ width: `${progressPct}%` }}
              />
              {/* Chapter tick marks */}
              {duration > 0 &&
                item.chapters.slice(1).map((ch, idx) => (
                  <span
                    key={`${ch.name}-${idx}`}
                    aria-hidden="true"
                    className="absolute top-0 bottom-0 w-0.5 bg-black/75"
                    style={{ left: `${(ch.startSeconds / duration) * 100}%` }}
                  />
                ))}
            </div>
            {/* Playhead knob */}
            <div
              className="pointer-events-none absolute h-3.5 w-3.5 -translate-x-1/2 rounded-full bg-[#E5A93C] shadow opacity-0 group-hover/bar:opacity-100 transition-opacity"
              style={{ left: `${progressPct}%` }}
            />
          </div>
        </div>

        {/* Control row */}
        <div className="flex items-center justify-between gap-4">
          {/* Left transport & volume */}
          <div className="flex items-center gap-2 sm:gap-3">
            <button
              type="button"
              onClick={togglePlay}
              aria-label={isPlaying ? 'Pause' : 'Play'}
              className="flex h-10 w-10 items-center justify-center rounded-lg text-[#F4F4F6] hover:bg-white/10 transition-colors cursor-pointer"
            >
              {isPlaying ? <Pause className="h-5 w-5 fill-current" /> : <Play className="h-5 w-5 fill-current" />}
            </button>

            <button
              type="button"
              onClick={() => seekBy(-10)}
              aria-label="Rewind 10 seconds"
              className="flex h-10 w-10 items-center justify-center rounded-lg text-[#D7D9E2] hover:bg-white/10 transition-colors cursor-pointer"
            >
              <RotateCcw className="h-4 w-4" />
            </button>

            <button
              type="button"
              onClick={() => seekBy(10)}
              aria-label="Forward 10 seconds"
              className="flex h-10 w-10 items-center justify-center rounded-lg text-[#D7D9E2] hover:bg-white/10 transition-colors cursor-pointer"
            >
              <RotateCw className="h-4 w-4" />
            </button>

            {nextEpisode && onPlayNext && (
              <button
                type="button"
                onClick={() => onPlayNext(nextEpisode)}
                aria-label={`Play next: ${nextEpisode.name}`}
                className="hidden sm:flex h-10 w-10 items-center justify-center rounded-lg text-[#D7D9E2] hover:bg-white/10 transition-colors cursor-pointer"
              >
                <SkipForward className="h-4 w-4" />
              </button>
            )}

            <div className="hidden sm:flex items-center gap-2 ml-1">
              <button
                type="button"
                onClick={toggleMute}
                aria-label={muted ? 'Unmute' : 'Mute'}
                className="flex h-9 w-9 items-center justify-center rounded-lg text-[#D7D9E2] hover:bg-white/10 transition-colors cursor-pointer"
              >
                {muted || volume === 0 ? <VolumeX className="h-4 w-4" /> : <Volume2 className="h-4 w-4" />}
              </button>
              <input
                type="range"
                min={0}
                max={1}
                step={0.05}
                value={muted ? 0 : volume}
                aria-label="Volume"
                onChange={(e) => changeVolume(Number(e.target.value))}
                className="w-20 accent-[#E5A93C] cursor-pointer"
              />
            </div>

            <span className="ml-1 font-mono text-xs text-[#D7D9E2] tabular-nums whitespace-nowrap">
              {formatTimecode(currentTime)} <span className="text-[#6E7285]">/</span> {formatTimecode(duration)}
            </span>
          </div>

          {/* Right controls: Chapters, Captions, Settings, PiP, Fullscreen */}
          <div className="relative flex items-center gap-1.5">
            {item.chapters.length > 0 && (
              <button
                type="button"
                onClick={() => setOpenMenu((m) => (m === 'chapters' ? 'none' : 'chapters'))}
                aria-label="Chapters"
                className={`flex h-10 w-10 items-center justify-center rounded-lg transition-colors cursor-pointer ${
                  openMenu === 'chapters'
                    ? 'bg-[#E5A93C]/20 text-[#E5A93C]'
                    : 'text-[#D7D9E2] hover:bg-white/10'
                }`}
              >
                <ListVideo className="h-4 w-4" />
              </button>
            )}

            <button
              type="button"
              onClick={() => setOpenMenu((m) => (m === 'subtitles' ? 'none' : 'subtitles'))}
              aria-label="Subtitles and captions"
              className={`flex h-10 w-10 items-center justify-center rounded-lg transition-colors cursor-pointer ${
                activeSubtitleIndex !== null || openMenu === 'subtitles'
                  ? 'bg-[#E5A93C]/20 text-[#E5A93C]'
                  : 'text-[#D7D9E2] hover:bg-white/10'
              }`}
            >
              <Captions className="h-4 w-4" />
            </button>

            <button
              type="button"
              onClick={() => setOpenMenu((m) => (m === 'settings' ? 'none' : 'settings'))}
              aria-label="Playback settings"
              className={`flex h-10 w-10 items-center justify-center rounded-lg transition-colors cursor-pointer ${
                openMenu === 'settings'
                  ? 'bg-[#E5A93C]/20 text-[#E5A93C]'
                  : 'text-[#D7D9E2] hover:bg-white/10'
              }`}
            >
              <Settings className="h-4 w-4" />
            </button>

            <button
              type="button"
              onClick={togglePiP}
              aria-label="Picture in Picture"
              className="hidden sm:flex h-10 w-10 items-center justify-center rounded-lg text-[#D7D9E2] hover:bg-white/10 transition-colors cursor-pointer"
            >
              <PictureInPicture2 className="h-4 w-4" />
            </button>

            <button
              type="button"
              onClick={toggleFullscreen}
              aria-label={isFullscreen ? 'Exit fullscreen' : 'Fullscreen'}
              className="flex h-10 w-10 items-center justify-center rounded-lg text-[#D7D9E2] hover:bg-white/10 transition-colors cursor-pointer"
            >
              {isFullscreen ? <Minimize className="h-4 w-4" /> : <Maximize className="h-4 w-4" />}
            </button>

            {/* Popover: Chapters */}
            {openMenu === 'chapters' && (
              <div className="absolute bottom-14 right-0 w-72 rounded-xl border border-white/12 bg-[#111216]/96 p-3 shadow-2xl backdrop-blur-md">
                <p className="px-2 pb-2 text-xs font-semibold text-[#A0A3B1]">Chapters</p>
                <div className="max-h-64 overflow-y-auto space-y-1">
                  {item.chapters.map((ch, idx) => (
                    <button
                      key={`${ch.name}-${idx}`}
                      type="button"
                      onClick={() => {
                        seekTo(ch.startSeconds);
                        setOpenMenu('none');
                      }}
                      className="flex w-full items-center justify-between gap-3 rounded-lg px-2.5 py-2 text-left text-sm text-[#E4E6EE] hover:bg-white/[0.08] cursor-pointer"
                    >
                      <span className="truncate">{ch.name}</span>
                      <span className="font-mono text-xs text-[#8A8E9E] tabular-nums shrink-0">
                        {formatTimecode(ch.startSeconds)}
                      </span>
                    </button>
                  ))}
                </div>
              </div>
            )}

            {/* Popover: Subtitles */}
            {openMenu === 'subtitles' && (
              <div className="absolute bottom-14 right-0 w-64 rounded-xl border border-white/12 bg-[#111216]/96 p-3 shadow-2xl backdrop-blur-md">
                <p className="px-2 pb-2 text-xs font-semibold text-[#A0A3B1]">Subtitles</p>
                <div className="space-y-1">
                  <button
                    type="button"
                    onClick={() => {
                      setActiveSubtitleIndex(null);
                      setOpenMenu('none');
                    }}
                    className="flex w-full items-center justify-between rounded-lg px-2.5 py-2 text-sm text-[#E4E6EE] hover:bg-white/[0.08] cursor-pointer"
                  >
                    <span>Off</span>
                    {activeSubtitleIndex === null && <Check className="h-4 w-4 text-[#E5A93C]" />}
                  </button>
                  {item.subtitleStreams.map((sub) => (
                    <button
                      key={sub.index}
                      type="button"
                      onClick={() => {
                        setActiveSubtitleIndex(sub.index);
                        setOpenMenu('none');
                      }}
                      className="flex w-full items-center justify-between rounded-lg px-2.5 py-2 text-sm text-[#E4E6EE] hover:bg-white/[0.08] cursor-pointer"
                    >
                      <span className="truncate">{sub.displayTitle}</span>
                      {activeSubtitleIndex === sub.index && (
                        <Check className="h-4 w-4 text-[#E5A93C] shrink-0" />
                      )}
                    </button>
                  ))}
                  {item.subtitleStreams.length === 0 && (
                    <p className="px-2.5 py-2 text-xs text-[#8A8E9E]">
                      No subtitle tracks available for this title.
                    </p>
                  )}
                </div>
              </div>
            )}

            {/* Popover: Playback Settings */}
            {openMenu === 'settings' && (
              <div className="absolute bottom-14 right-0 w-72 rounded-xl border border-white/12 bg-[#111216]/96 p-4 shadow-2xl backdrop-blur-md space-y-4">
                <div>
                  <p className="text-xs font-semibold text-[#A0A3B1] mb-2">Playback Speed</p>
                  <div className="grid grid-cols-5 gap-1 rounded-lg bg-[#0A0B0F] p-1 border border-white/[0.06]">
                    {SPEED_OPTIONS.map((rate) => (
                      <button
                        key={rate}
                        type="button"
                        onClick={() => setPlaybackRate(rate)}
                        className={`py-1.5 text-xs font-mono rounded-md cursor-pointer transition-colors ${
                          playbackRate === rate
                            ? 'bg-[#E5A93C] text-[#070709] font-semibold'
                            : 'text-[#A0A3B1] hover:text-[#F4F4F6]'
                        }`}
                      >
                        {rate}x
                      </button>
                    ))}
                  </div>
                </div>

                {item.audioStreams.length > 0 && (
                  <div>
                    <p className="text-xs font-semibold text-[#A0A3B1] mb-1.5">Audio Track</p>
                    <div className="space-y-1">
                      {item.audioStreams.map((track) => (
                        <button
                          key={track.index}
                          type="button"
                          onClick={() => {
                            setSelectedAudioIndex(track.index);
                            if (connection.mode === 'jellyfin' && qualityId === 'direct') {
                              setQualityId('hls-high');
                            }
                          }}
                          className="flex w-full items-center justify-between rounded-lg px-2.5 py-1.5 text-xs text-[#E4E6EE] hover:bg-white/[0.08] cursor-pointer"
                        >
                          <span className="truncate">{track.displayTitle}</span>
                          {selectedAudioIndex === track.index && (
                            <Check className="h-3.5 w-3.5 text-[#E5A93C] shrink-0" />
                          )}
                        </button>
                      ))}
                    </div>
                  </div>
                )}

                {connection.mode === 'jellyfin' && (
                  <div>
                    <p className="text-xs font-semibold text-[#A0A3B1] mb-1.5">Stream Delivery</p>
                    <div className="space-y-1">
                      {QUALITY_OPTIONS.map((opt) => (
                        <button
                          key={opt.id}
                          type="button"
                          onClick={() => setQualityId(opt.id)}
                          className="flex w-full items-center justify-between rounded-lg px-2.5 py-1.5 text-xs text-[#E4E6EE] hover:bg-white/[0.08] cursor-pointer"
                        >
                          <span className="truncate">{opt.label}</span>
                          {qualityId === opt.id && (
                            <Check className="h-3.5 w-3.5 text-[#E5A93C] shrink-0" />
                          )}
                        </button>
                      ))}
                    </div>
                  </div>
                )}
              </div>
            )}
          </div>
        </div>
      </div>
    </div>
  );
}

export type MediaItemType = 'Movie' | 'Series' | 'Season' | 'Episode';

export interface MediaPerson {
  id: string;
  name: string;
  role: string;
  type: 'Actor' | 'Director' | 'Writer' | 'Producer' | string;
}

export interface MediaStreamTrack {
  index: number;
  type: 'Video' | 'Audio' | 'Subtitle';
  displayTitle: string;
  language?: string;
  codec?: string;
  channels?: number;
  isDefault?: boolean;
  isForced?: boolean;
  subtitleUrl?: string;
}

export interface MediaChapter {
  name: string;
  startSeconds: number;
}

export interface MediaUserData {
  playbackPositionSeconds: number;
  playedPercentage: number;
  isFavorite: boolean;
  played: boolean;
  lastPlayedDate?: string;
  unplayedItemCount?: number;
}

export interface MediaItem {
  id: string;
  name: string;
  type: MediaItemType;
  overview: string;
  tagline?: string;
  productionYear?: number;
  officialRating?: string;
  communityRating?: number;
  criticRating?: number;
  runtimeSeconds: number;
  genres: string[];
  studios: string[];
  people: MediaPerson[];
  posterUrl: string;
  backdropUrl: string;
  posterAspect?: 'portrait' | 'landscape';
  streamUrl?: string;
  hlsUrl?: string;
  mediaSourceId?: string;
  videoCodec?: string;
  resolution?: string;
  videoRange?: string;
  audioCodec?: string;
  audioChannels?: string;
  bitrateMbps?: number;
  audioStreams: MediaStreamTrack[];
  subtitleStreams: MediaStreamTrack[];
  chapters: MediaChapter[];
  seriesId?: string;
  seriesName?: string;
  seasonId?: string;
  seasonNumber?: number;
  episodeNumber?: number;
  seasonCount?: number;
  episodeCount?: number;
  userData: MediaUserData;
  accentTone?: string;
}

export interface MediaLibrary {
  id: string;
  name: string;
  collectionType: string;
}

export interface ServerConnection {
  mode: 'demo' | 'jellyfin';
  serverUrl: string;
  serverName: string;
  serverVersion?: string;
  userId: string;
  username: string;
  accessToken: string;
  deviceId: string;
}

export interface ServerPublicInfo {
  serverName: string;
  version: string;
  id: string;
  quickConnectEnabled?: boolean;
}

export interface QuickConnectSession {
  secret: string;
  code: string;
  authenticated: boolean;
}

export type ActiveNavTab = 'home' | 'movies' | 'series' | 'mylist' | 'search';

export type SortOption = 'featured' | 'newest' | 'rating' | 'title' | 'runtime';

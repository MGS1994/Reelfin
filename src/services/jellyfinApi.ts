import type {
  MediaChapter,
  MediaItem,
  MediaItemType,
  MediaLibrary,
  MediaPerson,
  MediaStreamTrack,
  QuickConnectSession,
  ServerConnection,
  ServerPublicInfo,
} from '../types/jellyfin';

const CLIENT_NAME = 'ReelFin';
const CLIENT_VERSION = '1.0.0';
const DEVICE_NAME = 'Web Browser';
const TICKS_PER_SECOND = 10_000_000;

export function getOrCreateDeviceId(): string {
  const storageKey = 'reelfin_device_id';
  try {
    const existing = localStorage.getItem(storageKey);
    if (existing) return existing;
    const generated =
      typeof crypto !== 'undefined' && crypto.randomUUID
        ? crypto.randomUUID()
        : `reelfin-${Date.now()}-${Math.random().toString(36).slice(2, 10)}`;
    localStorage.setItem(storageKey, generated);
    return generated;
  } catch {
    return `reelfin-session-${Date.now()}`;
  }
}

export function normalizeServerUrl(rawUrl: string): string {
  const trimmed = rawUrl.trim();
  if (!trimmed) {
    throw new Error('Please enter a Jellyfin server URL.');
  }
  const withScheme = /^https?:\/\//i.test(trimmed) ? trimmed : `https://${trimmed}`;
  let parsed: URL;
  try {
    parsed = new URL(withScheme);
  } catch {
    throw new Error('Invalid server URL. Example: https://jellyfin.yourdomain.com');
  }
  if (parsed.protocol !== 'http:' && parsed.protocol !== 'https:') {
    throw new Error('Only http:// and https:// server addresses are supported.');
  }
  return parsed.origin + parsed.pathname.replace(/\/+$/, '');
}

function buildAuthHeader(deviceId: string, token?: string): string {
  const parts = [
    `Client="${CLIENT_NAME}"`,
    `Device="${DEVICE_NAME}"`,
    `DeviceId="${deviceId}"`,
    `Version="${CLIENT_VERSION}"`,
  ];
  if (token) {
    parts.push(`Token="${token}"`);
  }
  return `MediaBrowser ${parts.join(', ')}`;
}

async function jfFetch<T>(
  serverUrl: string,
  path: string,
  options: {
    method?: string;
    body?: unknown;
    deviceId: string;
    token?: string;
    signal?: AbortSignal;
  }
): Promise<T> {
  const url = `${serverUrl}${path.startsWith('/') ? path : `/${path}`}`;
  const headers: Record<string, string> = {
    Accept: 'application/json',
    Authorization: buildAuthHeader(options.deviceId, options.token),
  };
  if (options.body !== undefined) {
    headers['Content-Type'] = 'application/json';
  }

  let response: Response;
  try {
    response = await fetch(url, {
      method: options.method ?? 'GET',
      headers,
      body: options.body !== undefined ? JSON.stringify(options.body) : undefined,
      signal: options.signal,
    });
  } catch {
    const isHttpsPage = typeof window !== 'undefined' && window.location.protocol === 'https:';
    const isHttpTarget = serverUrl.startsWith('http://');
    if (isHttpsPage && isHttpTarget) {
      throw new Error(
        'Blocked by browser mixed-content security. Use an https:// reverse proxy URL for your Jellyfin server when accessing from an HTTPS browser page.'
      );
    }
    throw new Error(
      'Unable to reach this Jellyfin server. Verify the URL is online and allows browser CORS requests.'
    );
  }

  if (!response.ok) {
    if (response.status === 401) {
      throw new Error('Authentication failed. Check your username, password, or Quick Connect approval.');
    }
    if (response.status === 404) {
      throw new Error('Endpoint not found on server. Confirm this address points to a Jellyfin server.');
    }
    throw new Error(`Jellyfin server returned HTTP ${response.status}.`);
  }

  if (response.status === 204) {
    return undefined as T;
  }

  const text = await response.text();
  if (!text) return undefined as T;
  return JSON.parse(text) as T;
}

export async function pingServer(rawServerUrl: string): Promise<{
  normalizedUrl: string;
  info: ServerPublicInfo;
}> {
  const normalizedUrl = normalizeServerUrl(rawServerUrl);
  const deviceId = getOrCreateDeviceId();
  const data = await jfFetch<{
    ServerName?: string;
    Version?: string;
    Id?: string;
  }>(normalizedUrl, '/System/Info/Public', { deviceId });

  let quickConnectEnabled = false;
  try {
    const qc = await jfFetch<boolean>(normalizedUrl, '/QuickConnect/Enabled', { deviceId });
    quickConnectEnabled = Boolean(qc);
  } catch {
    quickConnectEnabled = false;
  }

  return {
    normalizedUrl,
    info: {
      serverName: data.ServerName || 'Jellyfin Server',
      version: data.Version || '10.x',
      id: data.Id || 'unknown',
      quickConnectEnabled,
    },
  };
}

export async function authenticateByName(
  rawServerUrl: string,
  username: string,
  password: string
): Promise<ServerConnection> {
  const { normalizedUrl, info } = await pingServer(rawServerUrl);
  const deviceId = getOrCreateDeviceId();

  const auth = await jfFetch<{
    AccessToken: string;
    User: { Id: string; Name: string };
  }>(normalizedUrl, '/Users/AuthenticateByName', {
    method: 'POST',
    deviceId,
    body: {
      Username: username.trim(),
      Pw: password,
    },
  });

  return {
    mode: 'jellyfin',
    serverUrl: normalizedUrl,
    serverName: info.serverName,
    serverVersion: info.version,
    userId: auth.User.Id,
    username: auth.User.Name,
    accessToken: auth.AccessToken,
    deviceId,
  };
}

export async function initiateQuickConnect(rawServerUrl: string): Promise<{
  normalizedUrl: string;
  info: ServerPublicInfo;
  session: QuickConnectSession;
}> {
  const { normalizedUrl, info } = await pingServer(rawServerUrl);
  const deviceId = getOrCreateDeviceId();

  const data = await jfFetch<{
    Secret: string;
    Code: string;
    Authenticated?: boolean;
  }>(normalizedUrl, '/QuickConnect/Initiate', {
    method: 'POST',
    deviceId,
  });

  return {
    normalizedUrl,
    info,
    session: {
      secret: data.Secret,
      code: data.Code,
      authenticated: Boolean(data.Authenticated),
    },
  };
}

export async function pollQuickConnect(
  serverUrl: string,
  secret: string,
  info: ServerPublicInfo
): Promise<ServerConnection | null> {
  const deviceId = getOrCreateDeviceId();
  const state = await jfFetch<{ Authenticated?: boolean }>(
    serverUrl,
    `/QuickConnect/Connect?secret=${encodeURIComponent(secret)}`,
    { deviceId }
  );

  if (!state?.Authenticated) {
    return null;
  }

  const auth = await jfFetch<{
    AccessToken: string;
    User: { Id: string; Name: string };
  }>(serverUrl, '/Users/AuthenticateWithQuickConnect', {
    method: 'POST',
    deviceId,
    body: { Secret: secret },
  });

  return {
    mode: 'jellyfin',
    serverUrl,
    serverName: info.serverName,
    serverVersion: info.version,
    userId: auth.User.Id,
    username: auth.User.Name,
    accessToken: auth.AccessToken,
    deviceId,
  };
}

interface RawJellyfinItem {
  Id: string;
  Name: string;
  Type: string;
  Overview?: string;
  Taglines?: string[];
  ProductionYear?: number;
  OfficialRating?: string;
  CommunityRating?: number;
  CriticRating?: number;
  RunTimeTicks?: number;
  Genres?: string[];
  Studios?: Array<{ Name: string }>;
  People?: Array<{ Id?: string; Name: string; Role?: string; Type?: string }>;
  ImageTags?: { Primary?: string; Thumb?: string };
  BackdropImageTags?: string[];
  ParentBackdropItemId?: string;
  ParentBackdropImageTags?: string[];
  SeriesId?: string;
  SeriesName?: string;
  SeriesPrimaryImageTag?: string;
  SeasonId?: string;
  ParentIndexNumber?: number;
  IndexNumber?: number;
  ChildCount?: number;
  RecursiveItemCount?: number;
  Chapters?: Array<{ Name?: string; StartPositionTicks?: number }>;
  MediaSources?: Array<{
    Id: string;
    Bitrate?: number;
    MediaStreams?: Array<{
      Index: number;
      Type: string;
      DisplayTitle?: string;
      Language?: string;
      Codec?: string;
      Channels?: number;
      Height?: number;
      Width?: number;
      VideoRange?: string;
      IsDefault?: boolean;
      IsForced?: boolean;
      IsTextSubtitleStream?: boolean;
    }>;
  }>;
  UserData?: {
    PlaybackPositionTicks?: number;
    PlayedPercentage?: number;
    IsFavorite?: boolean;
    Played?: boolean;
    LastPlayedDate?: string;
    UnplayedItemCount?: number;
  };
}

function formatResolution(height?: number): string | undefined {
  if (!height) return undefined;
  if (height >= 2000) return '4K UHD';
  if (height >= 1000) return '1080p';
  if (height >= 700) return '720p';
  return `${height}p`;
}

function formatAudioChannels(channels?: number): string | undefined {
  if (!channels) return undefined;
  if (channels >= 8) return '7.1';
  if (channels >= 6) return '5.1';
  if (channels === 2) return 'Stereo';
  return `${channels}.0`;
}

function mapJellyfinItem(raw: RawJellyfinItem, conn: ServerConnection): MediaItem {
  const tokenParam = `api_key=${encodeURIComponent(conn.accessToken)}`;
  const isEpisode = raw.Type === 'Episode';

  let posterUrl = '';
  if (raw.ImageTags?.Primary) {
    posterUrl = `${conn.serverUrl}/Items/${raw.Id}/Images/Primary?fillHeight=720&quality=90&tag=${raw.ImageTags.Primary}&${tokenParam}`;
  } else if (isEpisode && raw.SeriesId && raw.SeriesPrimaryImageTag) {
    posterUrl = `${conn.serverUrl}/Items/${raw.SeriesId}/Images/Primary?fillHeight=720&quality=90&tag=${raw.SeriesPrimaryImageTag}&${tokenParam}`;
  }

  let backdropUrl = '';
  if (raw.BackdropImageTags && raw.BackdropImageTags.length > 0) {
    backdropUrl = `${conn.serverUrl}/Items/${raw.Id}/Images/Backdrop/0?fillWidth=1600&quality=88&tag=${raw.BackdropImageTags[0]}&${tokenParam}`;
  } else if (raw.ParentBackdropItemId && raw.ParentBackdropImageTags?.length) {
    backdropUrl = `${conn.serverUrl}/Items/${raw.ParentBackdropItemId}/Images/Backdrop/0?fillWidth=1600&quality=88&tag=${raw.ParentBackdropImageTags[0]}&${tokenParam}`;
  } else if (raw.ImageTags?.Thumb) {
    backdropUrl = `${conn.serverUrl}/Items/${raw.Id}/Images/Thumb?fillWidth=1400&quality=88&tag=${raw.ImageTags.Thumb}&${tokenParam}`;
  } else {
    backdropUrl = posterUrl;
  }

  const runtimeSeconds = raw.RunTimeTicks ? Math.round(raw.RunTimeTicks / TICKS_PER_SECOND) : 0;
  const playbackPositionSeconds = raw.UserData?.PlaybackPositionTicks
    ? Math.round(raw.UserData.PlaybackPositionTicks / TICKS_PER_SECOND)
    : 0;

  const computedPct =
    raw.UserData?.PlayedPercentage !== undefined
      ? raw.UserData.PlayedPercentage
      : runtimeSeconds > 0
        ? Math.min(100, (playbackPositionSeconds / runtimeSeconds) * 100)
        : 0;

  const primarySource = raw.MediaSources?.[0];
  const streams = primarySource?.MediaStreams ?? [];
  const videoStream = streams.find((s) => s.Type === 'Video');
  const audioStreams: MediaStreamTrack[] = streams
    .filter((s) => s.Type === 'Audio')
    .map((s) => ({
      index: s.Index,
      type: 'Audio',
      displayTitle:
        s.DisplayTitle ||
        `${(s.Language || 'Original').toUpperCase()} · ${(s.Codec || 'Audio').toUpperCase()}`,
      language: s.Language,
      codec: s.Codec,
      channels: s.Channels,
      isDefault: s.IsDefault,
    }));

  const subtitleStreams: MediaStreamTrack[] = streams
    .filter((s) => s.Type === 'Subtitle' && s.IsTextSubtitleStream !== false)
    .map((s) => ({
      index: s.Index,
      type: 'Subtitle',
      displayTitle: s.DisplayTitle || (s.Language || `Track ${s.Index}`).toUpperCase(),
      language: s.Language,
      codec: s.Codec,
      isDefault: s.IsDefault,
      isForced: s.IsForced,
      subtitleUrl: primarySource
        ? `${conn.serverUrl}/Videos/${raw.Id}/${primarySource.Id}/Subtitles/${s.Index}/Stream.vtt?${tokenParam}`
        : undefined,
    }));

  const mediaSourceId = primarySource?.Id || raw.Id;
  const playable = raw.Type === 'Movie' || raw.Type === 'Episode';
  const streamUrl = playable
    ? `${conn.serverUrl}/Videos/${raw.Id}/stream?static=true&MediaSourceId=${encodeURIComponent(mediaSourceId)}&${tokenParam}`
    : undefined;
  const hlsUrl = playable
    ? `${conn.serverUrl}/Videos/${raw.Id}/master.m3u8?MediaSourceId=${encodeURIComponent(mediaSourceId)}&VideoCodec=h264&AudioCodec=aac&MaxStreamingBitrate=20000000&DeviceId=${encodeURIComponent(conn.deviceId)}&${tokenParam}`
    : undefined;

  const people: MediaPerson[] = (raw.People ?? []).slice(0, 12).map((p, idx) => ({
    id: p.Id || `person-${idx}`,
    name: p.Name,
    role: p.Role || p.Type || 'Cast',
    type: p.Type || 'Actor',
  }));

  const chapters: MediaChapter[] = (raw.Chapters ?? []).map((c, idx) => ({
    name: c.Name || `Chapter ${idx + 1}`,
    startSeconds: c.StartPositionTicks ? Math.round(c.StartPositionTicks / TICKS_PER_SECOND) : 0,
  }));

  return {
    id: raw.Id,
    name: raw.Name,
    type: (raw.Type as MediaItemType) || 'Movie',
    overview: raw.Overview || 'No synopsis available for this title on your Jellyfin server.',
    tagline: raw.Taglines?.[0],
    productionYear: raw.ProductionYear,
    officialRating: raw.OfficialRating,
    communityRating: raw.CommunityRating,
    criticRating: raw.CriticRating,
    runtimeSeconds,
    genres: raw.Genres ?? [],
    studios: (raw.Studios ?? []).map((s) => s.Name),
    people,
    posterUrl,
    backdropUrl,
    posterAspect: isEpisode ? 'landscape' : 'portrait',
    streamUrl,
    hlsUrl,
    mediaSourceId,
    videoCodec: videoStream?.Codec?.toUpperCase(),
    resolution: formatResolution(videoStream?.Height),
    videoRange: videoStream?.VideoRange && videoStream.VideoRange !== 'SDR' ? videoStream.VideoRange : undefined,
    audioCodec: audioStreams[0]?.codec?.toUpperCase(),
    audioChannels: formatAudioChannels(audioStreams[0]?.channels),
    bitrateMbps: primarySource?.Bitrate ? Number((primarySource.Bitrate / 1_000_000).toFixed(1)) : undefined,
    audioStreams,
    subtitleStreams,
    chapters,
    seriesId: raw.SeriesId,
    seriesName: raw.SeriesName,
    seasonId: raw.SeasonId,
    seasonNumber: raw.ParentIndexNumber,
    episodeNumber: raw.IndexNumber,
    seasonCount: raw.ChildCount,
    episodeCount: raw.RecursiveItemCount,
    userData: {
      playbackPositionSeconds,
      playedPercentage: computedPct,
      isFavorite: Boolean(raw.UserData?.IsFavorite),
      played: Boolean(raw.UserData?.Played),
      lastPlayedDate: raw.UserData?.LastPlayedDate,
      unplayedItemCount: raw.UserData?.UnplayedItemCount,
    },
  };
}

const DEFAULT_FIELDS = 'Overview,Genres,MediaSources,People,Studios,Taglines,Chapters,ProviderIds';

export async function getUserViews(conn: ServerConnection): Promise<MediaLibrary[]> {
  const data = await jfFetch<{ Items: Array<{ Id: string; Name: string; CollectionType?: string }> }>(
    conn.serverUrl,
    `/Users/${conn.userId}/Views`,
    { deviceId: conn.deviceId, token: conn.accessToken }
  );
  return (data.Items ?? []).map((item) => ({
    id: item.Id,
    name: item.Name,
    collectionType: item.CollectionType || 'mixed',
  }));
}

export async function getResumeItems(conn: ServerConnection, limit = 12): Promise<MediaItem[]> {
  const data = await jfFetch<{ Items: RawJellyfinItem[] }>(
    conn.serverUrl,
    `/Users/${conn.userId}/Items/Resume?Limit=${limit}&MediaTypes=Video&Fields=${DEFAULT_FIELDS}&EnableImageTypes=Primary,Backdrop,Thumb`,
    { deviceId: conn.deviceId, token: conn.accessToken }
  );
  return (data.Items ?? []).map((item) => mapJellyfinItem(item, conn));
}

export async function getNextUpItems(conn: ServerConnection, limit = 12): Promise<MediaItem[]> {
  const data = await jfFetch<{ Items: RawJellyfinItem[] }>(
    conn.serverUrl,
    `/Shows/NextUp?UserId=${conn.userId}&Limit=${limit}&Fields=${DEFAULT_FIELDS}&EnableImageTypes=Primary,Backdrop,Thumb`,
    { deviceId: conn.deviceId, token: conn.accessToken }
  );
  return (data.Items ?? []).map((item) => mapJellyfinItem(item, conn));
}

export async function getLatestItems(conn: ServerConnection, limit = 20): Promise<MediaItem[]> {
  const data = await jfFetch<RawJellyfinItem[]>(
    conn.serverUrl,
    `/Users/${conn.userId}/Items/Latest?Limit=${limit}&IncludeItemTypes=Movie,Series&Fields=${DEFAULT_FIELDS}&EnableImageTypes=Primary,Backdrop,Thumb`,
    { deviceId: conn.deviceId, token: conn.accessToken }
  );
  return (data ?? []).map((item) => mapJellyfinItem(item, conn));
}

export async function getLibraryItems(
  conn: ServerConnection,
  params: {
    includeItemTypes?: string;
    parentId?: string;
    searchTerm?: string;
    genres?: string;
    isFavorite?: boolean;
    sortBy?: string;
    sortOrder?: 'Ascending' | 'Descending';
    limit?: number;
  } = {}
): Promise<MediaItem[]> {
  const qs = new URLSearchParams({
    Recursive: 'true',
    Fields: DEFAULT_FIELDS,
    EnableImageTypes: 'Primary,Backdrop,Thumb',
    Limit: String(params.limit ?? 60),
    IncludeItemTypes: params.includeItemTypes || 'Movie,Series',
    SortBy: params.sortBy || 'DateCreated',
    SortOrder: params.sortOrder || 'Descending',
  });
  if (params.parentId) qs.set('ParentId', params.parentId);
  if (params.searchTerm) qs.set('SearchTerm', params.searchTerm);
  if (params.genres) qs.set('Genres', params.genres);
  if (params.isFavorite) qs.set('IsFavorite', 'true');

  const data = await jfFetch<{ Items: RawJellyfinItem[] }>(
    conn.serverUrl,
    `/Users/${conn.userId}/Items?${qs.toString()}`,
    { deviceId: conn.deviceId, token: conn.accessToken }
  );
  return (data.Items ?? []).map((item) => mapJellyfinItem(item, conn));
}

export async function getItemDetail(conn: ServerConnection, itemId: string): Promise<MediaItem> {
  const data = await jfFetch<RawJellyfinItem>(
    conn.serverUrl,
    `/Users/${conn.userId}/Items/${itemId}?Fields=${DEFAULT_FIELDS}`,
    { deviceId: conn.deviceId, token: conn.accessToken }
  );
  return mapJellyfinItem(data, conn);
}

export async function getSeriesSeasons(conn: ServerConnection, seriesId: string): Promise<MediaItem[]> {
  const data = await jfFetch<{ Items: RawJellyfinItem[] }>(
    conn.serverUrl,
    `/Shows/${seriesId}/Seasons?UserId=${conn.userId}&Fields=Overview`,
    { deviceId: conn.deviceId, token: conn.accessToken }
  );
  return (data.Items ?? []).map((item) => mapJellyfinItem(item, conn));
}

export async function getSeasonEpisodes(
  conn: ServerConnection,
  seriesId: string,
  seasonId?: string
): Promise<MediaItem[]> {
  const seasonQuery = seasonId ? `&SeasonId=${encodeURIComponent(seasonId)}` : '';
  const data = await jfFetch<{ Items: RawJellyfinItem[] }>(
    conn.serverUrl,
    `/Shows/${seriesId}/Episodes?UserId=${conn.userId}${seasonQuery}&Fields=${DEFAULT_FIELDS}`,
    { deviceId: conn.deviceId, token: conn.accessToken }
  );
  return (data.Items ?? []).map((item) => mapJellyfinItem(item, conn));
}

export async function getSimilarItems(conn: ServerConnection, itemId: string): Promise<MediaItem[]> {
  const data = await jfFetch<{ Items: RawJellyfinItem[] }>(
    conn.serverUrl,
    `/Items/${itemId}/Similar?UserId=${conn.userId}&Limit=6&Fields=${DEFAULT_FIELDS}`,
    { deviceId: conn.deviceId, token: conn.accessToken }
  );
  return (data.Items ?? []).map((item) => mapJellyfinItem(item, conn));
}

export async function toggleJellyfinFavorite(
  conn: ServerConnection,
  itemId: string,
  makeFavorite: boolean
): Promise<void> {
  await jfFetch(conn.serverUrl, `/Users/${conn.userId}/FavoriteItems/${itemId}`, {
    method: makeFavorite ? 'POST' : 'DELETE',
    deviceId: conn.deviceId,
    token: conn.accessToken,
  });
}

export async function toggleJellyfinPlayed(
  conn: ServerConnection,
  itemId: string,
  markPlayed: boolean
): Promise<void> {
  await jfFetch(conn.serverUrl, `/Users/${conn.userId}/PlayedItems/${itemId}`, {
    method: markPlayed ? 'POST' : 'DELETE',
    deviceId: conn.deviceId,
    token: conn.accessToken,
  });
}

export async function reportPlaybackState(
  conn: ServerConnection,
  event: 'start' | 'progress' | 'stop',
  payload: {
    itemId: string;
    mediaSourceId?: string;
    positionSeconds: number;
    isPaused: boolean;
    playMethod: 'DirectStream' | 'Transcode';
  }
): Promise<void> {
  const endpoint =
    event === 'start'
      ? '/Sessions/Playing'
      : event === 'progress'
        ? '/Sessions/Playing/Progress'
        : '/Sessions/Playing/Stopped';

  try {
    await jfFetch(conn.serverUrl, endpoint, {
      method: 'POST',
      deviceId: conn.deviceId,
      token: conn.accessToken,
      body: {
        ItemId: payload.itemId,
        MediaSourceId: payload.mediaSourceId || payload.itemId,
        PositionTicks: Math.max(0, Math.floor(payload.positionSeconds * TICKS_PER_SECOND)),
        IsPaused: payload.isPaused,
        PlayMethod: payload.playMethod,
        CanSeek: true,
      },
    });
  } catch {
    // Non-blocking telemetry report to server
  }
}

export function buildJellyfinStreamUrl(
  conn: ServerConnection,
  item: MediaItem,
  options: {
    mode: 'direct' | 'hls';
    audioStreamIndex?: number;
    maxBitrate?: number;
  }
): string {
  const sourceId = item.mediaSourceId || item.id;
  const params = new URLSearchParams({
    MediaSourceId: sourceId,
    api_key: conn.accessToken,
    DeviceId: conn.deviceId,
  });

  if (options.mode === 'direct') {
    params.set('static', 'true');
    return `${conn.serverUrl}/Videos/${item.id}/stream?${params.toString()}`;
  }

  params.set('VideoCodec', 'h264');
  params.set('AudioCodec', 'aac');
  params.set('MaxStreamingBitrate', String(options.maxBitrate ?? 12_000_000));
  if (options.audioStreamIndex !== undefined) {
    params.set('AudioStreamIndex', String(options.audioStreamIndex));
  }
  return `${conn.serverUrl}/Videos/${item.id}/master.m3u8?${params.toString()}`;
}

import type { MediaItem, MediaLibrary, ServerConnection } from '../types/jellyfin';

const DEMO_STORAGE_KEY = 'reelfin_demo_userdata_v1';

// Exact generated visual artwork paths
export const ARTWORK = {
  tearsOfSteel: '/src/assets/images/hero_tears_of_steel_1796764673257.jpg',
  sintel: '/src/assets/images/poster_sintel_1796764674042.jpg',
  cosmosLaundromat: '/src/assets/images/poster_cosmos_laundromat_1796764673908.jpg',
  elephantsDream: '/src/assets/images/poster_elephants_dream_1796764675185.jpg',
  springShort: '/src/assets/images/poster_spring_short_1796764675462.jpg',
  bigBuckBunny: '/src/assets/images/poster_big_buck_bunny_1796764676015.jpg',
} as const;

export const DEMO_CONNECTION: ServerConnection = {
  mode: 'demo',
  serverUrl: 'https://demo.reelfin.local',
  serverName: 'Open Cinema Archive',
  serverVersion: '10.10.3',
  userId: 'demo-user',
  username: 'Guest',
  accessToken: '',
  deviceId: 'demo-device',
};

export const DEMO_LIBRARIES: MediaLibrary[] = [
  { id: 'lib-movies', name: 'Feature & Short Films', collectionType: 'movies' },
  { id: 'lib-series', name: 'Anthology Series', collectionType: 'tvshows' },
];

export interface DemoUserDataPatch {
  playbackPositionSeconds?: number;
  playedPercentage?: number;
  isFavorite?: boolean;
  played?: boolean;
  lastPlayedDate?: string;
}

type DemoUserDataMap = Record<string, DemoUserDataPatch>;

export function loadDemoUserData(): DemoUserDataMap {
  try {
    const raw = localStorage.getItem(DEMO_STORAGE_KEY);
    if (!raw) return {};
    return JSON.parse(raw) as DemoUserDataMap;
  } catch {
    return {};
  }
}

export function saveDemoUserDataPatch(itemId: string, patch: DemoUserDataPatch): DemoUserDataMap {
  const current = loadDemoUserData();
  const next: DemoUserDataMap = {
    ...current,
    [itemId]: {
      ...(current[itemId] ?? {}),
      ...patch,
    },
  };
  try {
    localStorage.setItem(DEMO_STORAGE_KEY, JSON.stringify(next));
  } catch {
    // Ignore storage quota errors
  }
  return next;
}

// Create real browser WebVTT caption URLs for open-cinema streams so captions work live in Demo Mode
const vttCache = new Map<string, string>();

export function createSampleVttUrl(title: string, lines: Array<[string, string, string]>): string {
  if (vttCache.has(title)) {
    return vttCache.get(title)!;
  }
  const body = ['WEBVTT', '']
    .concat(lines.flatMap(([start, end, text]) => [`${start} --> ${end}`, text, '']))
    .join('\n');
  if (typeof Blob !== 'undefined' && typeof URL !== 'undefined' && URL.createObjectURL) {
    const url = URL.createObjectURL(new Blob([body], { type: 'text/vtt' }));
    vttCache.set(title, url);
    return url;
  }
  return '';
}

const BASE_MOVIES: MediaItem[] = [
  {
    id: 'demo-tears-of-steel',
    name: 'Tears of Steel',
    type: 'Movie',
    tagline: 'In a rain-drenched future Amsterdam, memory is the last frontier.',
    overview:
      'In an apocalyptic Amsterdam, a group of scientists and former lovers gather at the Oude Kerk to stage a crucial memory reconstruction. Haunted by a fateful separation forty years earlier, Thom and Celia must confront both an encroaching mechanized force and the quiet grief that reshaped their world.',
    productionYear: 2012,
    officialRating: 'PG-13',
    communityRating: 8.1,
    criticRating: 89,
    runtimeSeconds: 734,
    genres: ['Sci-Fi', 'Drama', 'Thriller'],
    studios: ['Blender Foundation', 'Mango Open Movie'],
    people: [
      { id: 'p1', name: 'Ian Hubert', role: 'Director', type: 'Director' },
      { id: 'p2', name: 'Derek de Lint', role: 'Old Thom', type: 'Actor' },
      { id: 'p3', name: 'Sergio Hasselbaink', role: 'Barley', type: 'Actor' },
      { id: 'p4', name: 'Vanja Rukavina', role: 'Thom', type: 'Actor' },
      { id: 'p5', name: 'Denise Rebergen', role: 'Celia', type: 'Actor' },
    ],
    posterUrl: ARTWORK.tearsOfSteel,
    backdropUrl: ARTWORK.tearsOfSteel,
    posterAspect: 'portrait',
    streamUrl: 'https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/TearsOfSteel.mp4',
    mediaSourceId: 'src-tos-4k',
    videoCodec: 'H.264',
    resolution: '1080p',
    videoRange: 'HDR10',
    audioCodec: 'AAC',
    audioChannels: '5.1',
    bitrateMbps: 14.8,
    audioStreams: [
      { index: 1, type: 'Audio', displayTitle: 'English · 5.1 Surround', language: 'en', codec: 'aac', channels: 6, isDefault: true },
      { index: 2, type: 'Audio', displayTitle: 'Director Commentary · Stereo', language: 'en', codec: 'aac', channels: 2 },
    ],
    subtitleStreams: [
      {
        index: 3,
        type: 'Subtitle',
        displayTitle: 'English (CC)',
        language: 'en',
        codec: 'vtt',
        isDefault: false,
      },
    ],
    chapters: [
      { name: 'The Canal Bridge', startSeconds: 0 },
      { name: 'Observatory Perimeter', startSeconds: 165 },
      { name: 'Memory Reconstruction', startSeconds: 360 },
      { name: 'The Oude Kerk Stand', startSeconds: 545 },
    ],
    userData: {
      playbackPositionSeconds: 0,
      playedPercentage: 0,
      isFavorite: true,
      played: false,
    },
    accentTone: '#E5A93C',
  },
  {
    id: 'demo-sintel',
    name: 'Sintel',
    type: 'Movie',
    tagline: 'Across frozen peaks and volcanic ash, one promise endures.',
    overview:
      'A solitary wanderer crosses treacherous snowfields searching for Scales, the young dragon she nursed back to health and lost to the skies. Her relentless pilgrimage leads from ancient market streets to the smoking volcanic ridges of the far north, where memory and myth collide.',
    productionYear: 2010,
    officialRating: 'PG',
    communityRating: 8.6,
    criticRating: 94,
    runtimeSeconds: 888,
    genres: ['Fantasy', 'Adventure', 'Animation'],
    studios: ['Blender Institute', 'Durian Open Movie'],
    people: [
      { id: 'p6', name: 'Colin Levy', role: 'Director', type: 'Director' },
      { id: 'p7', name: 'Halina Reijn', role: 'Sintel', type: 'Actor' },
      { id: 'p8', name: 'Thom Hoffman', role: 'Shaman', type: 'Actor' },
      { id: 'p9', name: 'Esther Wouda', role: 'Writer', type: 'Writer' },
    ],
    posterUrl: ARTWORK.sintel,
    backdropUrl: ARTWORK.sintel,
    posterAspect: 'portrait',
    streamUrl: 'https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/Sintel.mp4',
    mediaSourceId: 'src-sintel-hd',
    videoCodec: 'H.264',
    resolution: '4K UHD',
    videoRange: 'HDR10',
    audioCodec: 'FLAC',
    audioChannels: '5.1',
    bitrateMbps: 18.2,
    audioStreams: [
      { index: 1, type: 'Audio', displayTitle: 'English · 5.1 Surround', language: 'en', codec: 'flac', channels: 6, isDefault: true },
    ],
    subtitleStreams: [
      {
        index: 2,
        type: 'Subtitle',
        displayTitle: 'English',
        language: 'en',
        codec: 'vtt',
        isDefault: false,
      },
    ],
    chapters: [
      { name: 'The Frozen Pass', startSeconds: 0 },
      { name: 'Streets of Ishtar', startSeconds: 210 },
      { name: 'Wings Over the Alley', startSeconds: 430 },
      { name: 'The Obsidian Cavern', startSeconds: 650 },
    ],
    userData: {
      playbackPositionSeconds: 312,
      playedPercentage: 35,
      isFavorite: true,
      played: false,
      lastPlayedDate: '2026-12-07T21:15:00Z',
    },
  },
  {
    id: 'demo-elephants-dream',
    name: 'Elephants Dream',
    type: 'Movie',
    tagline: 'Inside the endless clockwork cathedral, perception builds the walls.',
    overview:
      'Two travelers, Proog and Emo, navigate the surreal, shifting interior of an impossibly vast mechanical construct. While Proog marvels at the labyrinthine elegance of the Machine, Emo begins to suspect the iron arches and suspended catwalks are merely projections of his guide’s obsession.',
    productionYear: 2006,
    officialRating: 'PG',
    communityRating: 7.4,
    criticRating: 82,
    runtimeSeconds: 653,
    genres: ['Sci-Fi', 'Mystery', 'Animation'],
    studios: ['Orange Open Movie Project'],
    people: [
      { id: 'p10', name: 'Bassam Kurdali', role: 'Director', type: 'Director' },
      { id: 'p11', name: 'Tygo Gernandt', role: 'Proog', type: 'Actor' },
      { id: 'p12', name: 'Cas Jansen', role: 'Emo', type: 'Actor' },
    ],
    posterUrl: ARTWORK.elephantsDream,
    backdropUrl: ARTWORK.elephantsDream,
    posterAspect: 'portrait',
    streamUrl: 'https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ElephantsDream.mp4',
    mediaSourceId: 'src-ed-hd',
    videoCodec: 'H.264',
    resolution: '1080p',
    audioCodec: 'AAC',
    audioChannels: '5.1',
    bitrateMbps: 11.4,
    audioStreams: [
      { index: 1, type: 'Audio', displayTitle: 'English · 5.1 Surround', language: 'en', codec: 'aac', channels: 6, isDefault: true },
    ],
    subtitleStreams: [
      {
        index: 2,
        type: 'Subtitle',
        displayTitle: 'English',
        language: 'en',
        codec: 'vtt',
      },
    ],
    chapters: [
      { name: 'The Telephone Wire', startSeconds: 0 },
      { name: 'Clockwork Catwalk', startSeconds: 195 },
      { name: 'The Iron Hall', startSeconds: 420 },
    ],
    userData: {
      playbackPositionSeconds: 0,
      playedPercentage: 0,
      isFavorite: false,
      played: false,
    },
  },
  {
    id: 'demo-big-buck-bunny',
    name: 'Big Buck Bunny',
    type: 'Movie',
    tagline: 'Even the gentlest woodland giant reaches a breaking point.',
    overview:
      'In a sunlit forest clearing bathed in morning golden light, a peaceful giant rabbit enjoys the quiet rhythm of nature—until three mischievous woodland bullies shatter his tranquil morning and provoke an ingenious, slapstick reckoning across the redwoods.',
    productionYear: 2008,
    officialRating: 'G',
    communityRating: 7.9,
    criticRating: 88,
    runtimeSeconds: 596,
    genres: ['Animation', 'Comedy', 'Adventure'],
    studios: ['Blender Foundation', 'Peach Open Movie'],
    people: [
      { id: 'p13', name: 'Sacha Goedegebure', role: 'Director', type: 'Director' },
      { id: 'p14', name: 'Jan Morgenstern', role: 'Composer', type: 'Producer' },
    ],
    posterUrl: ARTWORK.bigBuckBunny,
    backdropUrl: ARTWORK.bigBuckBunny,
    posterAspect: 'portrait',
    streamUrl: 'https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4',
    mediaSourceId: 'src-bbb-hd',
    videoCodec: 'H.264',
    resolution: '4K UHD',
    audioCodec: 'AAC',
    audioChannels: '5.1',
    bitrateMbps: 16.5,
    audioStreams: [
      { index: 1, type: 'Audio', displayTitle: 'Original Score · 5.1', language: 'und', codec: 'aac', channels: 6, isDefault: true },
    ],
    subtitleStreams: [],
    chapters: [
      { name: 'Morning Clearing', startSeconds: 0 },
      { name: 'The Woodland Trio', startSeconds: 185 },
      { name: 'Forest Reckoning', startSeconds: 390 },
    ],
    userData: {
      playbackPositionSeconds: 410,
      playedPercentage: 69,
      isFavorite: false,
      played: false,
      lastPlayedDate: '2026-12-06T19:40:00Z',
    },
  },
];

const BASE_SERIES: MediaItem[] = [
  {
    id: 'demo-series-northern-fables',
    name: 'Northern Fables',
    type: 'Series',
    tagline: 'Quiet tales from mist-shrouded highlands and windswept coasts.',
    overview:
      'An atmospheric anthology series exploring solitary guardians, coastal drifters, and ancient seasonal spirits living along Europe’s wild northern frontier. Each standalone chapter blends poetic cinema framing with richly textured soundscapes.',
    productionYear: 2024,
    officialRating: 'TV-PG',
    communityRating: 8.8,
    criticRating: 95,
    runtimeSeconds: 540,
    genres: ['Fantasy', 'Drama', 'Animation'],
    studios: ['Nordic Open Studio'],
    people: [
      { id: 'p15', name: 'Andy Goralczyk', role: 'Creator', type: 'Director' },
      { id: 'p16', name: 'Mathieu Auvray', role: 'Co-Director', type: 'Director' },
    ],
    posterUrl: ARTWORK.springShort,
    backdropUrl: ARTWORK.springShort,
    posterAspect: 'portrait',
    resolution: '4K UHD',
    videoRange: 'Dolby Vision',
    audioChannels: '5.1',
    audioStreams: [],
    subtitleStreams: [],
    chapters: [],
    seasonCount: 1,
    episodeCount: 3,
    userData: {
      playbackPositionSeconds: 0,
      playedPercentage: 0,
      isFavorite: true,
      played: false,
      unplayedItemCount: 2,
    },
  },
  {
    id: 'demo-series-salt-and-lantern',
    name: 'Salt & Lantern',
    type: 'Series',
    tagline: 'At the edge of the North Sea, every storm brings an unexpected visitor.',
    overview:
      'Set on a remote emerald sea cliff where an old wooden jetty meets restless tides, Salt & Lantern follows the surreal encounters of island dwellers wrestling with memory, fate, and second chances beneath gathering Atlantic clouds.',
    productionYear: 2025,
    officialRating: 'TV-14',
    communityRating: 8.4,
    criticRating: 91,
    runtimeSeconds: 610,
    genres: ['Drama', 'Mystery', 'Sci-Fi'],
    studios: ['Atelier Gooseberry'],
    people: [
      { id: 'p17', name: 'Mathieu Auvray', role: 'Showrunner', type: 'Director' },
      { id: 'p18', name: 'Pierre Bokma', role: 'Franck', type: 'Actor' },
      { id: 'p19', name: 'Reinout Scholten', role: 'Victor', type: 'Actor' },
    ],
    posterUrl: ARTWORK.cosmosLaundromat,
    backdropUrl: ARTWORK.cosmosLaundromat,
    posterAspect: 'portrait',
    resolution: '1080p',
    videoRange: 'HDR10',
    audioChannels: 'Stereo',
    audioStreams: [],
    subtitleStreams: [],
    chapters: [],
    seasonCount: 1,
    episodeCount: 2,
    userData: {
      playbackPositionSeconds: 0,
      playedPercentage: 0,
      isFavorite: false,
      played: false,
      unplayedItemCount: 2,
    },
  },
];

const BASE_EPISODES: MediaItem[] = [
  {
    id: 'demo-ep-nf-1',
    name: 'The Dawn Shepherd',
    type: 'Episode',
    seriesId: 'demo-series-northern-fables',
    seriesName: 'Northern Fables',
    seasonId: 'season-nf-1',
    seasonNumber: 1,
    episodeNumber: 1,
    overview:
      'As winter mist clings to the high alpine ridge, a lone shepherd descends into a valley of towering ancient monoliths to awaken the turning of the season.',
    productionYear: 2024,
    officialRating: 'TV-PG',
    communityRating: 8.9,
    runtimeSeconds: 596,
    genres: ['Fantasy', 'Animation'],
    studios: ['Nordic Open Studio'],
    people: [{ id: 'p15', name: 'Andy Goralczyk', role: 'Director', type: 'Director' }],
    posterUrl: ARTWORK.springShort,
    backdropUrl: ARTWORK.springShort,
    posterAspect: 'landscape',
    streamUrl: 'https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4',
    mediaSourceId: 'src-nf-1',
    videoCodec: 'H.264',
    resolution: '4K UHD',
    videoRange: 'Dolby Vision',
    audioCodec: 'AAC',
    audioChannels: '5.1',
    bitrateMbps: 15.2,
    audioStreams: [
      { index: 1, type: 'Audio', displayTitle: 'Original Atmos Mix · 5.1', language: 'en', codec: 'aac', channels: 6, isDefault: true },
    ],
    subtitleStreams: [{ index: 2, type: 'Subtitle', displayTitle: 'English', language: 'en', codec: 'vtt' }],
    chapters: [
      { name: 'Alpine Ridge', startSeconds: 0 },
      { name: 'The Valley Mist', startSeconds: 220 },
      { name: 'First Light', startSeconds: 440 },
    ],
    userData: {
      playbackPositionSeconds: 0,
      playedPercentage: 100,
      isFavorite: false,
      played: true,
    },
  },
  {
    id: 'demo-ep-nf-2',
    name: 'Embers of the Ridge',
    type: 'Episode',
    seriesId: 'demo-series-northern-fables',
    seriesName: 'Northern Fables',
    seasonId: 'season-nf-1',
    seasonNumber: 1,
    episodeNumber: 2,
    overview:
      'High above the treeline, an emissary tracks distant volcanic firelight across a frozen mountain pass to recover a forgotten heirloom.',
    productionYear: 2024,
    officialRating: 'TV-PG',
    communityRating: 8.7,
    runtimeSeconds: 888,
    genres: ['Fantasy', 'Adventure'],
    studios: ['Nordic Open Studio'],
    people: [{ id: 'p6', name: 'Colin Levy', role: 'Director', type: 'Director' }],
    posterUrl: ARTWORK.sintel,
    backdropUrl: ARTWORK.sintel,
    posterAspect: 'landscape',
    streamUrl: 'https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/Sintel.mp4',
    mediaSourceId: 'src-nf-2',
    videoCodec: 'H.264',
    resolution: '4K UHD',
    audioCodec: 'AAC',
    audioChannels: '5.1',
    bitrateMbps: 16.0,
    audioStreams: [
      { index: 1, type: 'Audio', displayTitle: 'English · 5.1 Surround', language: 'en', codec: 'aac', channels: 6, isDefault: true },
    ],
    subtitleStreams: [{ index: 2, type: 'Subtitle', displayTitle: 'English', language: 'en', codec: 'vtt' }],
    chapters: [
      { name: 'Snowfall', startSeconds: 0 },
      { name: 'Ash Horizon', startSeconds: 320 },
    ],
    userData: {
      playbackPositionSeconds: 145,
      playedPercentage: 16,
      isFavorite: false,
      played: false,
      lastPlayedDate: '2026-12-08T08:20:00Z',
    },
  },
  {
    id: 'demo-ep-nf-3',
    name: 'Under the Redwoods',
    type: 'Episode',
    seriesId: 'demo-series-northern-fables',
    seriesName: 'Northern Fables',
    seasonId: 'season-nf-1',
    seasonNumber: 1,
    episodeNumber: 3,
    overview:
      'When summer returns to the lowland sanctuary, a quiet explorer follows sunbeams deep into the oldest grove on the peninsula.',
    productionYear: 2024,
    officialRating: 'TV-PG',
    communityRating: 8.5,
    runtimeSeconds: 653,
    genres: ['Fantasy', 'Drama'],
    studios: ['Nordic Open Studio'],
    people: [{ id: 'p15', name: 'Andy Goralczyk', role: 'Director', type: 'Director' }],
    posterUrl: ARTWORK.bigBuckBunny,
    backdropUrl: ARTWORK.bigBuckBunny,
    posterAspect: 'landscape',
    streamUrl: 'https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ElephantsDream.mp4',
    mediaSourceId: 'src-nf-3',
    videoCodec: 'H.264',
    resolution: '1080p',
    audioCodec: 'AAC',
    audioChannels: '5.1',
    bitrateMbps: 12.1,
    audioStreams: [
      { index: 1, type: 'Audio', displayTitle: 'English · 5.1', language: 'en', codec: 'aac', channels: 6, isDefault: true },
    ],
    subtitleStreams: [],
    chapters: [{ name: 'The Grove', startSeconds: 0 }],
    userData: {
      playbackPositionSeconds: 0,
      playedPercentage: 0,
      isFavorite: false,
      played: false,
    },
  },
  {
    id: 'demo-ep-sl-1',
    name: 'The Brass Lantern',
    type: 'Episode',
    seriesId: 'demo-series-salt-and-lantern',
    seriesName: 'Salt & Lantern',
    seasonId: 'season-sl-1',
    seasonNumber: 1,
    episodeNumber: 1,
    overview:
      'On a windswept North Sea cliff, a weary islander discovers a stranger waiting beside the weathered wooden pier with an impossible bargain.',
    productionYear: 2025,
    officialRating: 'TV-14',
    communityRating: 8.5,
    runtimeSeconds: 734,
    genres: ['Drama', 'Mystery'],
    studios: ['Atelier Gooseberry'],
    people: [{ id: 'p17', name: 'Mathieu Auvray', role: 'Director', type: 'Director' }],
    posterUrl: ARTWORK.cosmosLaundromat,
    backdropUrl: ARTWORK.cosmosLaundromat,
    posterAspect: 'landscape',
    streamUrl: 'https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/TearsOfSteel.mp4',
    mediaSourceId: 'src-sl-1',
    videoCodec: 'H.264',
    resolution: '1080p',
    videoRange: 'HDR10',
    audioCodec: 'AAC',
    audioChannels: 'Stereo',
    bitrateMbps: 11.8,
    audioStreams: [
      { index: 1, type: 'Audio', displayTitle: 'English · Stereo', language: 'en', codec: 'aac', channels: 2, isDefault: true },
    ],
    subtitleStreams: [{ index: 2, type: 'Subtitle', displayTitle: 'English', language: 'en', codec: 'vtt' }],
    chapters: [
      { name: 'Low Tide', startSeconds: 0 },
      { name: 'The Pier Bargain', startSeconds: 310 },
    ],
    userData: {
      playbackPositionSeconds: 0,
      playedPercentage: 0,
      isFavorite: false,
      played: false,
    },
  },
  {
    id: 'demo-ep-sl-2',
    name: 'Cathedral of Gears',
    type: 'Episode',
    seriesId: 'demo-series-salt-and-lantern',
    seriesName: 'Salt & Lantern',
    seasonId: 'season-sl-1',
    seasonNumber: 1,
    episodeNumber: 2,
    overview:
      'Following a coded map tucked inside the lantern’s housing, Franck ventures beneath the lighthouse cliffs into an abandoned Victorian clockwork chamber.',
    productionYear: 2025,
    officialRating: 'TV-14',
    communityRating: 8.3,
    runtimeSeconds: 653,
    genres: ['Mystery', 'Sci-Fi'],
    studios: ['Atelier Gooseberry'],
    people: [{ id: 'p17', name: 'Mathieu Auvray', role: 'Director', type: 'Director' }],
    posterUrl: ARTWORK.elephantsDream,
    backdropUrl: ARTWORK.elephantsDream,
    posterAspect: 'landscape',
    streamUrl: 'https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ElephantsDream.mp4',
    mediaSourceId: 'src-sl-2',
    videoCodec: 'H.264',
    resolution: '1080p',
    audioCodec: 'AAC',
    audioChannels: '5.1',
    bitrateMbps: 12.6,
    audioStreams: [
      { index: 1, type: 'Audio', displayTitle: 'English · 5.1', language: 'en', codec: 'aac', channels: 6, isDefault: true },
    ],
    subtitleStreams: [{ index: 2, type: 'Subtitle', displayTitle: 'English', language: 'en', codec: 'vtt' }],
    chapters: [{ name: 'Beneath the Cliffs', startSeconds: 0 }],
    userData: {
      playbackPositionSeconds: 0,
      playedPercentage: 0,
      isFavorite: false,
      played: false,
    },
  },
];

function hydrateSubtitleUrls(item: MediaItem): MediaItem {
  if (!item.subtitleStreams.length) return item;
  const sampleUrl = createSampleVttUrl(item.id, [
    ['00:00:02.000', '00:00:07.500', `${item.name} — Open Cinema Archive Stream`],
    ['00:00:08.000', '00:00:14.000', 'Playback controls, chapters, and Jellyfin sync are ready.'],
    ['00:00:15.000', '00:00:22.000', 'Use Space to pause, Left/Right to seek, and C to toggle captions.'],
  ]);
  return {
    ...item,
    subtitleStreams: item.subtitleStreams.map((sub) => ({
      ...sub,
      subtitleUrl: sub.subtitleUrl || sampleUrl,
    })),
  };
}

function mergeUserData(item: MediaItem, overrides: DemoUserDataMap): MediaItem {
  const patch = overrides[item.id];
  const hydrated = hydrateSubtitleUrls(item);
  if (!patch) return hydrated;
  return {
    ...hydrated,
    userData: {
      ...hydrated.userData,
      ...patch,
    },
  };
}

export function getDemoCatalog(overrides: DemoUserDataMap = loadDemoUserData()): {
  movies: MediaItem[];
  series: MediaItem[];
  episodes: MediaItem[];
  allTopLevel: MediaItem[];
  continueWatching: MediaItem[];
  nextUp: MediaItem[];
} {
  const movies = BASE_MOVIES.map((m) => mergeUserData(m, overrides));
  const series = BASE_SERIES.map((s) => mergeUserData(s, overrides));
  const episodes = BASE_EPISODES.map((e) => mergeUserData(e, overrides));

  const allPlayable = [...movies, ...episodes];
  const continueWatching = allPlayable
    .filter((item) => !item.userData.played && item.userData.playedPercentage > 2 && item.userData.playedPercentage < 95)
    .sort((a, b) => (b.userData.lastPlayedDate || '').localeCompare(a.userData.lastPlayedDate || ''));

  const nextUp = episodes.filter((ep) => !ep.userData.played).slice(0, 4);

  return {
    movies,
    series,
    episodes,
    allTopLevel: [...movies, ...series],
    continueWatching,
    nextUp,
  };
}

export function formatRuntime(seconds: number): string {
  if (!seconds || seconds <= 0) return '';
  const totalMinutes = Math.round(seconds / 60);
  if (totalMinutes < 60) return `${totalMinutes}m`;
  const hours = Math.floor(totalMinutes / 60);
  const mins = totalMinutes % 60;
  return mins > 0 ? `${hours}h ${mins}m` : `${hours}h`;
}

export function formatTimecode(seconds: number): string {
  if (!Number.isFinite(seconds) || seconds < 0) return '0:00';
  const total = Math.floor(seconds);
  const hrs = Math.floor(total / 3600);
  const mins = Math.floor((total % 3600) / 60);
  const secs = total % 60;
  const pad = (n: number) => String(n).padStart(2, '0');
  if (hrs > 0) {
    return `${hrs}:${pad(mins)}:${pad(secs)}`;
  }
  return `${mins}:${pad(secs)}`;
}

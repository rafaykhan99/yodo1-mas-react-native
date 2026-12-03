import { useCallback, useEffect, useRef, useState } from 'react';
import {
  AppState,
  Platform,
  Pressable,
  ScrollView,
  StyleSheet,
  Text,
  View,
  useColorScheme,
} from 'react-native';
import {
  SafeAreaProvider,
  useSafeAreaInsets,
} from 'react-native-safe-area-context';
import Yodo1Mas, {
  Yodo1MasBanner,
  Yodo1MasNativeAd,
  type BannerAdSize,
  type FullScreenAdType,
  type Yodo1MasBannerHandle,
  type Yodo1MasNativeAdHandle,
} from 'react-native-yodo1';

// MAS issues a separate app key per platform — they are tied to the store
// listing, not to the project.
const APP_KEY = Platform.select({
  ios: 'YOUR_IOS_MAS_APP_KEY',
  android: 'YOUR_ANDROID_MAS_APP_KEY',
  default: '',
});

const BANNER_SIZES: BannerAdSize[] = [
  'banner',
  'largeBanner',
  'mediumRectangle',
  'smartBanner',
  'adaptiveBanner',
];

const FULL_SCREEN: FullScreenAdType[] = ['interstitial', 'rewarded', 'appOpen'];

function Row({ children }: { children: React.ReactNode }) {
  return <View style={styles.row}>{children}</View>;
}

function Chip({
  label,
  active,
  onPress,
}: {
  label: string;
  active?: boolean;
  onPress: () => void;
}) {
  return (
    <Pressable
      onPress={onPress}
      style={({ pressed }) => [
        styles.chip,
        active && styles.chipActive,
        pressed && styles.chipPressed,
      ]}
    >
      <Text style={[styles.chipText, active && styles.chipTextActive]}>
        {label}
      </Text>
    </Pressable>
  );
}

function Demo() {
  const insets = useSafeAreaInsets();
  const isDark = useColorScheme() === 'dark';
  const theme = isDark ? styles.dark : styles.light;

  const [log, setLog] = useState<string[]>([]);
  const [ready, setReady] = useState(false);
  const [loaded, setLoaded] = useState<Record<string, boolean>>({});
  const [bannerSize, setBannerSize] = useState<BannerAdSize>('banner');
  const [showAnchored, setShowAnchored] = useState(true);
  const inlineBanner = useRef<Yodo1MasBannerHandle>(null);
  const nativeAd = useRef<Yodo1MasNativeAdHandle>(null);
  const [nativeHeight, setNativeHeight] = useState(300);

  const append = useCallback((line: string) => {
    setLog((current) =>
      [`${new Date().toLocaleTimeString()}  ${line}`, ...current].slice(0, 60)
    );
  }, []);

  const refreshLoaded = useCallback(async () => {
    const entries = await Promise.all(
      FULL_SCREEN.map(
        async (t) => [t, await Yodo1Mas.isAdLoaded(t)] as const
      )
    );
    setLoaded(Object.fromEntries(entries));
  }, []);

  useEffect(() => {
    const subs = [
      Yodo1Mas.addListener('adLoaded', (e) => {
        append(`✅ ${e.adType} loaded`);
        refreshLoaded();
      }),
      Yodo1Mas.addListener('adFailedToLoad', (e) =>
        append(`❌ ${e.adType} load failed — ${e.message} (${e.code})`)
      ),
      Yodo1Mas.addListener('adOpened', (e) => append(`▶️ ${e.adType} opened`)),
      Yodo1Mas.addListener('adFailedToOpen', (e) =>
        append(`❌ ${e.adType} open failed — ${e.message} (${e.code})`)
      ),
      Yodo1Mas.addListener('adClosed', (e) => {
        append(`⏹ ${e.adType} closed`);
        refreshLoaded();
      }),
      Yodo1Mas.addListener('adRewardEarned', () => append('🏆 reward earned')),
      Yodo1Mas.addListener('adRevenuePaid', (e) =>
        append(
          `💰 ${e.adType} $${e.revenue.toFixed(6)} ${e.currency} via ${e.network}`
        )
      ),
    ];

    let started = false;
    const startInit = () => {
      if (started) return;
      started = true;

      append(`initializing… appKey=${APP_KEY}`);
      Yodo1Mas.initialize({
        appKey: APP_KEY,
        gdpr: true,
        ccpa: false,
        coppa: false,
        ump: 'enable',
        enableATTAuthorization: true,
      })
        .then((result) => {
          setReady(true);
          append(`🚀 initialized ${JSON.stringify(result)}`);
        })
        .catch((error) => append(`💥 init failed — ${error.message}`));
    };

    // MAS presents the ATT prompt from inside init, and iOS silently drops that
    // request unless the app is already active — the prompt would then not
    // appear until the *next* launch, with init stalled until it is answered.
    // Waiting for `active` closes that window.
    let appStateSub: ReturnType<typeof AppState.addEventListener> | undefined;
    if (AppState.currentState === 'active') {
      startInit();
    } else {
      append(`waiting for app to become active (${AppState.currentState})…`);
      appStateSub = AppState.addEventListener('change', (state) => {
        if (state === 'active') {
          appStateSub?.remove();
          startInit();
        }
      });
    }

    return () => {
      subs.forEach((sub) => sub.remove());
      appStateSub?.remove();
    };
  }, [append, refreshLoaded]);

  return (
    <View style={[styles.root, theme]}>
      <ScrollView
        contentContainerStyle={[styles.content, { paddingTop: insets.top + 16 }]}
      >
        <Text style={[styles.heading, theme]}>Yodo1 MAS test harness</Text>
        <Text style={[styles.sub, theme]}>
          {Platform.OS} · SDK {Yodo1Mas.getSdkVersion() || '—'} ·{' '}
          {ready ? 'initialized' : 'not initialized'}
        </Text>

        {FULL_SCREEN.map((adType) => (
          <View key={adType} style={styles.block}>
            <Text style={[styles.label, theme]}>
              {adType}
              {loaded[adType] ? '  ·  cached' : ''}
            </Text>
            <Row>
              <Chip label="Load" onPress={() => Yodo1Mas.loadAd(adType)} />
              <Chip label="Show" onPress={() => Yodo1Mas.showAd(adType)} />
              <Chip
                label="Show @placement"
                onPress={() => Yodo1Mas.showAd(adType, 'demo_placement')}
              />
              {/* Custom data fills {CUSTOM_DATA} in S2S rewarded callbacks,
                  so the plugin only accepts it for rewarded ads. */}
              {adType === 'rewarded' && (
                <Chip
                  label="Show + customData"
                  onPress={() =>
                    Yodo1Mas.showAd(
                      'rewarded',
                      'demo_placement',
                      JSON.stringify({ source: 'example', ts: Date.now() })
                    )
                  }
                />
              )}
              <Chip label="Is loaded?" onPress={refreshLoaded} />
            </Row>
          </View>
        ))}

        <View style={styles.block}>
          <Text style={[styles.label, theme]}>Inline banner — size</Text>
          <Row>
            {BANNER_SIZES.map((size) => (
              <Chip
                key={size}
                label={size}
                active={size === bannerSize}
                onPress={() => setBannerSize(size)}
              />
            ))}
          </Row>
          <Row>
            <Chip
              label="Reload"
              onPress={() => inlineBanner.current?.loadAd()}
            />
            <Chip
              label="Destroy"
              onPress={() => inlineBanner.current?.destroyAd()}
            />
            <Chip
              label={showAnchored ? 'Hide anchored' : 'Show anchored'}
              onPress={() => setShowAnchored((v) => !v)}
            />
          </Row>
        </View>

        {/* Scrolls with the content — proof it is a real view, not an overlay. */}
        <Yodo1MasBanner
          ref={inlineBanner}
          size={bannerSize}
          placement="demo_inline"
          style={styles.inline}
          onAdLoaded={(e) =>
            append(`🖼 inline banner filled ${e.width}×${e.height}`)
          }
          onAdFailedToLoad={(e) =>
            append(`❌ inline banner — ${e.message} (${e.code})`)
          }
          onAdRevenuePaid={(e) =>
            append(`💰 banner $${e.revenue.toFixed(6)} via ${e.network}`)
          }
          onSizeChange={(size) =>
            append(`📐 inline banner slot ${size.width}×${size.height}`)
          }
        />

        <View style={styles.block}>
          <Text style={[styles.label, theme]}>Native ad — slot height</Text>
          <Row>
            {[120, 300].map((height) => (
              <Chip
                key={height}
                label={`${height}`}
                active={height === nativeHeight}
                onPress={() => setNativeHeight(height)}
              />
            ))}
            <Chip label="Reload" onPress={() => nativeAd.current?.loadAd()} />
            <Chip
              label="Destroy"
              onPress={() => nativeAd.current?.destroyAd()}
            />
          </Row>
        </View>

        {/* The template is fitted to the box at request time; Reload after
            changing the height to see it re-laid out. */}
        <Yodo1MasNativeAd
          ref={nativeAd}
          placement="demo_native"
          adBackgroundColor={isDark ? '#1b1b22' : '#ffffff'}
          style={[styles.native, { height: nativeHeight }]}
          onAdLoaded={(e) =>
            append(`🧩 native ad filled ${e.width}×${e.height}`)
          }
          onAdFailedToLoad={(e) =>
            append(`❌ native ad — ${e.message} (${e.code})`)
          }
          onAdClicked={() => append('👆 native ad clicked')}
          onAdRevenuePaid={(e) =>
            append(`💰 native $${e.revenue.toFixed(6)} via ${e.network}`)
          }
        />

        <View style={styles.block}>
          <Text style={[styles.label, theme]}>Tools</Text>
          <Row>
            <Chip
              label="Mediation debugger"
              onPress={() => Yodo1Mas.showDebugger()}
            />
            <Chip
              label="Report ad"
              onPress={() => Yodo1Mas.showPopupToReportAd()}
            />
            <Chip
              label="Privacy"
              onPress={async () =>
                append(
                  `privacy ${JSON.stringify(await Yodo1Mas.getPrivacySettings())}`
                )
              }
            />
            <Chip
              label="Privacy settings (UMP)"
              onPress={async () => {
                const result = await Yodo1Mas.showUmpForExistingUser();
                append(
                  result.ok
                    ? '🔐 UMP form dismissed'
                    : `🔐 UMP not shown — ${result.message} (${result.code})`
                );
              }}
            />
            <Chip label="Clear log" onPress={() => setLog([])} />
          </Row>
        </View>

        <Text style={[styles.label, theme]}>Event log</Text>
        {log.map((line, index) => (
          <Text key={index} style={[styles.logLine, theme]}>
            {line}
          </Text>
        ))}
      </ScrollView>

      {/* Anchored above the nav bar — an ordinary flex sibling, not an overlay. */}
      {showAnchored && (
        <View style={{ paddingBottom: insets.bottom }}>
          <Yodo1MasBanner
            size="adaptiveBanner"
            placement="demo_anchored"
            onAdLoaded={(e) =>
              append(`🖼 anchored banner filled ${e.width}×${e.height}`)
            }
            onAdFailedToLoad={(e) =>
              append(`❌ anchored banner — ${e.message} (${e.code})`)
            }
          />
        </View>
      )}
    </View>
  );
}

export default function App() {
  return (
    <SafeAreaProvider>
      <Demo />
    </SafeAreaProvider>
  );
}

const styles = StyleSheet.create({
  root: { flex: 1 },
  light: { backgroundColor: '#fbfbfd', color: '#111' },
  dark: { backgroundColor: '#0d0d10', color: '#ececf1' },
  content: { padding: 16, paddingBottom: 32, gap: 4 },
  heading: { fontSize: 22, fontWeight: '700' },
  sub: { fontSize: 13, opacity: 0.6, marginBottom: 8 },
  block: { marginTop: 14, gap: 6 },
  label: { fontSize: 13, fontWeight: '700', opacity: 0.85 },
  row: { flexDirection: 'row', flexWrap: 'wrap', gap: 8 },
  chip: {
    paddingHorizontal: 12,
    paddingVertical: 8,
    borderRadius: 999,
    backgroundColor: '#e6e6ef',
  },
  chipActive: { backgroundColor: '#3b5bfd' },
  chipPressed: { opacity: 0.6 },
  chipText: { fontSize: 13, color: '#1a1a22', fontWeight: '600' },
  chipTextActive: { color: '#fff' },
  inline: { alignSelf: 'center', marginTop: 8 },
  native: { marginTop: 8, borderRadius: 12, overflow: 'hidden' },
  logLine: {
    fontSize: 11,
    fontFamily: Platform.OS === 'ios' ? 'Menlo' : 'monospace',
    opacity: 0.85,
  },
});

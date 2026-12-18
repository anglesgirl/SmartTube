# SmartTube integration notes

The SmartTube app consumes this library as a local Gradle module. The local adaptation targets Android API 34, Java 8 bytecode, Kotlin 1.8.10, NDK 28.2.13676358, and the app's `arm64-v8a`, `armeabi-v7a`, and `x86` test APK ABIs. Native dependencies are built from the pinned sources in `third_party/` by the root Gradle `buildAndroidNativeDeps` task.

The app routes only `POST https://www.youtube.com/youtubei/v1/browse` and `POST https://m.youtube.com/youtubei/v1/browse`. Common SmartTube headers, auth, visitor data, and API query parameters are enriched first. API 26+ uses KatHttp3 strictly; pre-26 uses a separately reported OkHttp compatibility route. The H3 resolver uses the app-configured resolver for A/AAAA and a Cloudflare DoH HTTPS-record query for ECH configuration.

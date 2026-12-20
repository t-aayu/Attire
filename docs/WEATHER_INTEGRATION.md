# Weather Integration (Phase 2.1)

## Provider & Endpoints
- **Provider:** WeatherAPI.com (designed for the free plan: 100,000 calls/month, 3-day forecast, hourly forecasts, location search).
- **Endpoints (HTTPS only, `usesCleartextTraffic="false"`):**
  - `GET https://api.weatherapi.com/v1/forecast.json` (`days=3`, `aqi=no`, `alerts=no`, coordinates `lat,lon` from saved location).
  - `GET https://api.weatherapi.com/v1/search.json` (debounced 500 ms on city search).
  - `GET https://api.weatherapi.com/v1/current.json` (lightweight API key validation for `Test Connection`).

## API Key Security
- User-supplied API key only; no hardcoded or fallback developer keys.
- Encrypted via **Android Keystore** (`AES/GCM/NoPadding`, 256-bit key) and stored in app-private `files/weather_key.enc`.
- Never logged, attached to exception messages, stored in Room/DataStore, or included in `.attirebackup` exports.

## Location Handling
- Zero Android location permissions (`ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION` / `ACCESS_BACKGROUND_LOCATION` are never requested).
- Users manually search or enter coordinates; `Mussoorie, Uttarakhand, India` is offered as a one-tap suggestion when no location is configured.

## Caching, Refresh & Override Precedence
- Persistent Room cache (`weather_locations` & `weather_cache` in `AttireDatabase` v6) keyed per `locationId`.
- Foreground refresh plus optional WorkManager background refresh (`WeatherRefreshWorker`, configurable 4h, 6h, 12h, or Foreground only; default 4h cache freshness).
- Concurrent fetch deduplication via `Mutex` + in-flight `Deferred`; failed refreshes retain valid cached forecasts.
- `HourlyWeatherAggregator` aggregates covered hours in the location's `ZoneId` for `Morning (06–10)`, `Daytime (10–17)`, `Evening (17–22)`, and `Full day (06–22)`, excluding elapsed hours on the current day.
- **Manual Override Precedence:** Manual weather (`MANUAL`) or `Ignore Weather` scoped to `(date, segment, location)` takes precedence over automatic forecasts and is never overwritten by foreground refreshes.

## Data Transmitted
- Only the API key, configured location query, and forecast parameters (`days=3`, `aqi=no`, `alerts=no`) plus standard HTTPS connection metadata (e.g., IP address) are sent to WeatherAPI.com. Zero wardrobe, garment, photo, or personal data is ever transmitted.

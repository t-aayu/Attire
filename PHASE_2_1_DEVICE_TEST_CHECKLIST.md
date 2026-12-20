# Phase 2.1 Physical-Device Testing Checklist

## API Configuration
- [ ] Create a free WeatherAPI.com account and enter the API key in **Settings -> Weather Settings**.
- [ ] Verify Show/Hide key toggle and **Test Connection** succeeds (`Connected`).
- [ ] Test an invalid API key and verify clear error message (`Invalid API key`) without exposing the key.
- [ ] Replace/remove the key, force-close and reopen Attire, and verify Keystore-backed persistence.

## Location Management
- [ ] Tap **Use suggested: Mussoorie, Uttarakhand, India** (or search for Mussoorie).
- [ ] Add a second location (e.g., Delhi or Dehradun) and switch between saved locations.
- [ ] Verify forecasts update to match the selected location.
- [ ] Verify Android System Settings -> App Info -> Permissions shows **no** location permission requested.

## Forecast & Outfit Intelligence
- [ ] View current temperature vs. expected outfit-period min/max and feels-like range on **Today**.
- [ ] Open Weather Details sheet and inspect the horizontal hourly forecast list.
- [ ] Switch outfit period (`Morning`, `Academic Session`, `Evening`, `All Day`) and verify weather summary updates.
- [ ] Generate outfits for **Today** and **Tomorrow**; compare cold vs. warm day layering (e.g., removable sweater on cold morning + warmer afternoon).
- [ ] Verify matching suit and mandatory dress code rules remain enforced regardless of weather.

## Offline, Override & Privacy
- [ ] Fetch a forecast online, enable **Airplane Mode**, restart Attire, and verify cached weather persists and outfit generation works.
- [ ] Enter **Manual Weather** and verify it takes precedence over cached/automatic weather; tap **Use Automatic Weather** to revert.
- [ ] Test **Ignore Weather** and verify recommendations continue with weather omitted.

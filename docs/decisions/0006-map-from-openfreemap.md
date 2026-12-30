# 0006 The map behind a run comes from OpenFreeMap, through MapLibre
Date: 2026-12-29    Status: active
## Context
The user asked for a map behind the route of a run. The app used no internet until then, and nothing left the phone (0003).
A map of the whole world does not fit in the app: it has to be downloaded, area by area.
## Decision
- The map is drawn by MapLibre Native, with the styles and tiles of openfreemap.org. This is the only use of internet in the app.
- The server gets the area of the map, never the route: the line, the numbers and the marks are drawn on the phone.
  It does not get the name of the app either: the library sends it with each request, so the app replaces it by "MapLibre Native".
- A setting turns the map off. Without it, and without internet, the route is drawn alone.
## Alternatives
- Google Maps: needs an account, a key and Google's services on the phone, and a key cannot stay secret in a public repo.
- The tiles of openstreetmap.org: their rules keep them for light use, and they want each app to give its name.
- Mapbox, MapTiler: a key, and a limit on the number of maps.
- Drawing the route alone, as before: the user finds the page poorer for it.
## Consequences
- The APK goes from 10 to 23 MB: the library is code for each kind of processor.
- openfreemap.org is free and promises no service. If it closes, the address of the style is one constant in `run/ui/RouteMap.kt`; the runs stay readable without it.
- The names "OpenFreeMap © OpenMapTiles, Data from OpenStreetMap" must show wherever the map shows.
- The areas already seen stay in the cache of the phone, and show without internet.
- Once the app is shared, the requests should carry its real name, so that the owner of the server can reach us: to decide with the first release.

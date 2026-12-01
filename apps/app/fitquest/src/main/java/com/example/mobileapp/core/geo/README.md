# Geo (`core/geo`)

## Overview
Geospatial H3 hex indexing and GeoJSON conversion utilities for FitQuest. Wraps Uber's native H3 library behind `HexIndexer` and maps hex IDs to MapLibre `FeatureCollection` / GeoJSON strings.

## Interface
- `HexIndexer` ([HexIndexer.kt](./HexIndexer.kt)): Abstraction for `isAvailable()`, `latLngToHexId(latitude, longitude, resolution)`, `hexBoundary(hexId)`, and `getHexesInRadius(latitude, longitude, resolution, ringSize)`.
- `UberH3HexIndexer` ([UberH3HexIndexer.kt](./UberH3HexIndexer.kt)): `HexIndexer` backed by `H3Core.newSystemInstance()`.
- `HexGeoJsonMapper` ([HexGeoJsonMapper.kt](./HexGeoJsonMapper.kt)): `toFeatureCollection(hexIndexer, hexIds)`, `toGeoJsonString(hexIndexer, hexIds)`, and `toLabeledGeoJsonString(hexIndexer, labeledHexes)`.

## Invariants
- `[UberH3HexIndexer.kt:h3CoreOrNull]`: Native H3 initialization failure is caught and degraded gracefully (`isAvailable() == false`, returning empty string/lists) rather than crashing.
- `[HexGeoJsonMapper.kt:toFeatureCollection]`: Closes each polygon ring by appending `points.first()` and skips any hex whose boundary resolution fails or is empty.

## Side Effects
- Native JNI loading: `[UberH3HexIndexer.kt:h3CoreOrNull]` lazily loads native H3 shared libraries via `H3Core.newSystemInstance()` and logs errors to `Log.e` (`UberH3HexIndexer`) on failure.

## Verification
- Run: `./gradlew :app:testLocalDebugUnitTest` (from `apps/app`)

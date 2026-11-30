# Future grocery integration

PesoTrack 0.1.0 does not contact grocery price services. The production app has no catalog synchronization or remote dependencies.

## Offline grocery planner

Start with shopping lists, products, quantities and units, spending estimates, and a checklist. Add manual price entry, personal purchase price history, supermarket-specific observations, and comparisons. Barcode and receipt scanning can capture product and purchase details after user review. Allow users to associate the list with a grocery budget and convert a completed list into an expense. Conversion should use a unique list reference and a Room transaction so retries cannot create duplicate ledger entries.

## Optional public reference catalog

A Python collector and validator should run only against authorized public sources. Publish immutable, versioned JSON catalogs with a manifest and checksums using GitHub Actions. Cloudflare Pages can serve public files. An optional Android sync adapter should validate the manifest and schema, stage Room cache writes transactionally, and keep the last known good catalog available offline.

Records include product identifier, product name, brand, category, quantity, unit, price in integer centavos, currency, retailer, location, source, observation date, and last updated timestamp. Currency is an ISO 4217 code and observation dates are ISO-8601 dates. Validate unique record keys, decimal quantities, price bounds, and source provenance before publication.

The `GroceryCatalog` interface offers a reference-only read boundary. Store public catalogs separately from private lists and receipts. In UI, label public prices as estimates with source and observation date. Actual checkout prices and personal purchase history stay private and are never sent to GitHub or a catalog service.

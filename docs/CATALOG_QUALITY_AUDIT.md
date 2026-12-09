# Catalog and Product Image Audit

Audit update: December 9, 2026. This replaces the previous summary, which described a different seed catalog. The current DataSeeder initializes 24 products only when the database has no categories. Persistent databases can retain older records.

## Image URL check

The 24 distinct image URLs in DataSeeder were checked with HTTP HEAD on December 9, 2026. Twenty-two returned HTTP 200 with image/jpeg. Two returned HTTP 403 with text/plain:

| Product | Previous image source | Result | Replacement |
|---|---|---|---|
| Casa Essential Ceramic Cookware Set | Wikimedia thumbnail for the enamel cookware photo | 403 | Unsplash photo by Jason Briscoe |
| Casa Essential Air Fryer | Wikimedia Air_Fryer_2020.jpg | 403 | Unsplash photo by Kelsey Todd |

Replacement URLs were separately checked; both returned HTTP 200 with image/jpeg. The matching seed entries now use these source pages:

- Cookware: https://unsplash.com/photos/orange-cookiware-set-PkkLkjJdUZw
- Air fryer: https://unsplash.com/photos/a-close-up-of-a-black-blender-on-a-table-tdUOpMLDPGo

The linked pages describe the photos as free to use under the Unsplash License. The air fryer photo page title says “blender,” but its description identifies the pictured appliance as a Philips Air Fryer. Image URLs are remote and require network access in the browser. A screenshot in a restricted/offline browser can therefore show missing thumbnails even when the image URL is available from the host.

Flyway V4 replaces rows whose stored image URL exactly matches either broken source. Earlier V1-V3 migrations remain unchanged. The seeder and migration use the same replacement URLs.

## Seed data limitations

- An empty database receives eight categories, eight brands, 24 products, one admin, and three demo customers.
- Prices and stock are deterministic demo values, not researched retail prices. Descriptions are generic category copy.
- The seed does not create real product reviews or ratings.
- Existing persistent volumes may contain records from older seed versions or API runs. V4 only changes the two exact broken image URLs; it preserves all other product and transaction data.

Check a migrated database for references to either broken URL:

~~~sql
SELECT id, name, image_url
FROM products
WHERE image_url LIKE '%thumb.wikimedia.org/wikipedia/commons/thumb/2/2a/Rood_emaille_pannenset%'
   OR image_url = 'https://upload.wikimedia.org/wikipedia/commons/d/d3/Air_Fryer_2020.jpg';
~~~

The query should return no rows after Flyway V4 runs.

# Dhaka Mart Firestore Seed Data

This folder contains the verified datasets extracted from `dhakamart.fashion` and `Dhaka-Mart-Products-Real-Data-2026-12-08.xlsx`:

- `products.json` — 914 verified products (document ID = `slug`)
- `categories.json` — 28 verified categories (document ID = `slug`)
- `outlets.json` — 3 showroom outlets (document ID = `id`)

## Seeding Firestore (using Firebase Admin SDK / Node.js)

Download your Firebase service account key from **Firebase Console → Project Settings → Service accounts → Generate new private key**, then run:

```bash
npm install firebase-admin
GOOGLE_APPLICATION_CREDENTIALS=./service-account.json node data/seed_firestore.mjs
```

After seeding, edit the **`settings/shop`** document in **Firebase Console → Firestore Database** to configure any optional shop policies (`delivery_charge_inside_dhaka`, `delivery_charge_outside_dhaka`, `delivery_charge_international`, `payment_methods`, `return_exchange_window`, `coupons`, `outlet_hours`, `minimum_order_value_tk`, `order_tracking_method`). Any empty setting is omitted cleanly in the app UI.

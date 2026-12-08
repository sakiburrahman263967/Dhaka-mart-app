import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import admin from 'firebase-admin';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
admin.initializeApp({ credential: admin.credential.applicationDefault() });
const db = admin.firestore();

async function seedCollection(collectionName, items, idKey) {
  const CHUNK = 400;
  for (let i = 0; i < items.length; i += CHUNK) {
    const batch = db.batch();
    for (const item of items.slice(i, i + CHUNK)) {
      const docId = String(item[idKey]);
      batch.set(db.collection(collectionName).doc(docId), item, { merge: true });
    }
    await batch.commit();
  }
  console.log(`Seeded ${items.length} docs into ${collectionName}`);
}

const products = JSON.parse(fs.readFileSync(path.join(__dirname, 'products.json'), 'utf8'));
const categories = JSON.parse(fs.readFileSync(path.join(__dirname, 'categories.json'), 'utf8'));
const outlets = JSON.parse(fs.readFileSync(path.join(__dirname, 'outlets.json'), 'utf8'));

await seedCollection('products', products, 'slug');
await seedCollection('categories', categories, 'slug');
await seedCollection('outlets', outlets, 'id');

const settingsRef = db.collection('settings').doc('shop');
const existing = await settingsRef.get();
if (!existing.exists) {
  await settingsRef.set({
    delivery_charge_inside_dhaka: null,
    delivery_charge_outside_dhaka: null,
    delivery_charge_international: null,
    payment_methods: [],
    return_exchange_window: '',
    coupons: [],
    outlet_hours: '',
    minimum_order_value_tk: null,
    order_tracking_method: ''
  });
  console.log('Initialized empty settings/shop template document');
}

console.log('Done.');
process.exit(0);

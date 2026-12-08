use jni::objects::{JClass, JString};
use jni::sys::{jint, jlong, jstring};
use jni::JNIEnv;
use serde::{Deserialize, Serialize};
use std::sync::{OnceLock, RwLock};

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct Product {
    pub name: String,
    pub slug: String,
    #[serde(default)]
    pub url: String,
    #[serde(default)]
    pub price_tk: Option<i64>,
    #[serde(default)]
    pub sku: String,
    #[serde(default)]
    pub product_id: Option<i64>,
    #[serde(default)]
    pub tags: String,
    #[serde(default)]
    pub barcode: String,
    #[serde(default)]
    pub colour: String,
    #[serde(default)]
    pub fabric: String,
    #[serde(default)]
    pub category: String,
    #[serde(default)]
    pub category_slug: String,
    #[serde(default)]
    pub stock: String,
    #[serde(default)]
    pub image: String,
    #[serde(default)]
    pub images: Vec<String>,
    #[serde(default)]
    pub local_image: String,
    #[serde(default)]
    pub description: String,
    #[serde(default)]
    pub verified: bool,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct CategoryInfo {
    pub name: String,
    pub slug: String,
    pub product_count: usize,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct SearchResponse {
    pub data: Vec<Product>,
    pub total: usize,
    pub page: usize,
    pub limit: usize,
    pub pages: usize,
    pub available_colours: Vec<String>,
    pub available_fabrics: Vec<String>,
}

#[derive(Debug, Clone, Deserialize)]
pub struct OrderItemInput {
    pub slug: String,
    pub quantity: i64,
}

#[derive(Debug, Clone, Deserialize)]
pub struct OrderInput {
    pub customer_name: String,
    pub phone: String,
    pub address: String,
    pub city: String,
    pub delivery_area: String,
    pub payment_method: String,
    pub items: Vec<OrderItemInput>,
}

#[derive(Debug, Clone, Serialize)]
pub struct OrderValidationResult {
    pub valid: bool,
    pub subtotal_tk: i64,
    pub delivery_tk: i64,
    pub total_tk: i64,
    pub formatted_subtotal: String,
    pub formatted_total: String,
    pub errors: Vec<String>,
}

static CATALOGUE: OnceLock<RwLock<Vec<Product>>> = OnceLock::new();

fn catalogue_lock() -> &'static RwLock<Vec<Product>> {
    CATALOGUE.get_or_init(|| RwLock::new(Vec::new()))
}

pub fn format_tk(amount: i64) -> String {
    let neg = amount < 0;
    let digits = amount.abs().to_string();
    let mut out = String::with_capacity(digits.len() + 6);
    for (i, ch) in digits.chars().rev().enumerate() {
        if i > 0 && i % 3 == 0 {
            out.push(',');
        }
        out.push(ch);
    }
    let formatted: String = out.chars().rev().collect();
    if neg {
        format!("-Tk {}", formatted)
    } else {
        format!("Tk {}", formatted)
    }
}

pub fn init_catalogue_from_json(json: &str) -> usize {
    let parsed: Vec<Product> = serde_json::from_str(json).unwrap_or_default();
    let count = parsed.len();
    if let Ok(mut guard) = catalogue_lock().write() {
        *guard = parsed;
    }
    count
}

fn matches_category(p: &Product, cat_slug: &str) -> bool {
    if cat_slug.is_empty() || cat_slug == "all" || cat_slug == "best-sellers" {
        return true;
    }
    let target = cat_slug.to_lowercase();
    let p_slug = p.category_slug.to_lowercase();
    let p_cat = p.category.to_lowercase();
    let p_name = p.name.to_lowercase();

    match target.as_str() {
        "saree" => p_slug != "dress",
        "new-in" => p.verified,
        "sale" => p_name.contains("sale") || p_name.contains("discount"),
        "traditional-saree" => ["kanchipuram", "katan", "jamdani", "gadwal", "muslin", "tussar"]
            .iter()
            .any(|k| p_name.contains(k)),
        "exclusive-saree-1" => p.price_tk.unwrap_or(0) >= 6000,
        "kanchipuram-saree" => p_name.contains("kanchipuram") || p_cat.contains("kanchipuram"),
        "katan-saree" => p_name.contains("katan") || p_cat.contains("katan"),
        "jamdani-saree" => p_name.contains("jamdani") || p_cat.contains("jamdani"),
        "georgette-saree" => p_name.contains("georgette") || p_cat.contains("georgette"),
        "kashmiri-kani-saree" => {
            p_name.contains("kashmiri kani") || p_cat.contains("kashmiri kani")
        }
        "khaddi-saree" => p_name.contains("khaddi") || p_cat.contains("khaddi"),
        "inspired-gadwal-saree" => p_name.contains("gadwal") || p_cat.contains("gadwal"),
        "bridal" => p_name.contains("bridal") || p_cat == "bridal",
        "bridal-dupatta" => p_name.contains("bridal dupatta") || p_cat.contains("dupatta"),
        "party-saree" => p_name.contains("party") || p_cat.contains("party"),
        "dress" => p_name.contains("dress") || p_cat == "dress",
        _ => {
            let kw = target.replace("-saree", "").replace('-', " ");
            p_slug == target || p_name.contains(&kw) || p_cat.contains(&kw)
        }
    }
}

pub fn compute_categories() -> Vec<CategoryInfo> {
    let guard = catalogue_lock().read().ok();
    let list = guard.as_deref().map(|v| v.as_slice()).unwrap_or(&[]);

    let defs = [
        ("Saree", "saree"),
        ("Kanchipuram", "kanchipuram-saree"),
        ("Soft Silk", "soft-silk"),
        ("Boutique", "boutique-saree"),
        ("Khaddi", "khaddi-saree"),
        ("Half Silk", "half-silk"),
        ("Party Saree", "party-saree"),
        ("Patola", "patola-saree"),
        ("Inspired Gadwal", "inspired-gadwal-saree"),
        ("Georgette", "georgette-saree"),
        ("Velvet", "velvet-saree"),
        ("Net", "net-saree"),
        ("Kashmiri Kani", "kashmiri-kani-saree"),
        ("Bridal", "bridal"),
        ("Katan", "katan-saree"),
        ("Linen", "linen-saree"),
        ("Bridal Dupatta", "bridal-dupatta"),
        ("Tussar", "tussar-saree"),
        ("Cotton", "cotton-saree"),
        ("Muslin", "muslin-saree"),
        ("Jamdani", "jamdani-saree"),
        ("Tissue", "tissue-saree"),
        ("Dress", "dress"),
        ("Organza", "organza-saree"),
        ("Traditional Saree", "traditional-saree"),
        ("Exclusive Saree", "exclusive-saree-1"),
        ("New In", "new-in"),
        ("Sale", "sale"),
    ];

    defs.iter()
        .map(|(name, slug)| {
            let count = list.iter().filter(|p| matches_category(p, slug)).count();
            CategoryInfo {
                name: (*name).to_string(),
                slug: (*slug).to_string(),
                product_count: count,
            }
        })
        .collect()
}

fn score_product(p: &Product, query: &str) -> i32 {
    if query.is_empty() {
        return if p.verified { 10 } else { 0 };
    }
    let q = query.trim().to_lowercase();
    let name_l = p.name.to_lowercase();
    let sku_l = p.sku.to_lowercase();
    let col_l = p.colour.to_lowercase();
    let fab_l = p.fabric.to_lowercase();
    let cat_l = p.category.to_lowercase();
    let tags_l = p.tags.to_lowercase();

    let mut score = 0;
    if sku_l == q {
        score += 120;
    } else if sku_l.contains(&q) {
        score += 70;
    }
    if name_l.starts_with(&q) {
        score += 65;
    } else if name_l.contains(&q) {
        score += 45;
    }
    if cat_l.contains(&q) {
        score += 25;
    }
    if col_l.contains(&q) || fab_l.contains(&q) || tags_l.contains(&q) {
        score += 20;
    }

    let words: Vec<&str> = q.split_whitespace().collect();
    if words.len() > 1 {
        let mut all_match = true;
        for w in &words {
            if name_l.contains(w)
                || cat_l.contains(w)
                || col_l.contains(w)
                || fab_l.contains(w)
                || sku_l.contains(w)
            {
                score += 15;
            } else {
                all_match = false;
            }
        }
        if !all_match && score < 40 {
            return 0;
        }
    }

    if score > 0 && p.verified {
        score += 5;
    }
    score
}

pub fn search_products(
    query: &str,
    category: &str,
    min_price: i64,
    max_price: i64,
    colour: &str,
    fabric: &str,
    sort_mode: &str,
    page: usize,
    limit: usize,
) -> SearchResponse {
    let guard = catalogue_lock().read().ok();
    let list = guard.as_deref().map(|v| v.as_slice()).unwrap_or(&[]);

    let q_trim = query.trim();
    let col_filter = colour.trim().to_lowercase();
    let fab_filter = fabric.trim().to_lowercase();

    let mut colours_set = std::collections::BTreeSet::new();
    let mut fabrics_set = std::collections::BTreeSet::new();

    let mut matched: Vec<(i32, &Product)> = Vec::new();
    for p in list {
        if !matches_category(p, category) {
            continue;
        }
        if !p.colour.is_empty() {
            colours_set.insert(p.colour.clone());
        }
        if !p.fabric.is_empty() {
            fabrics_set.insert(p.fabric.clone());
        }

        let price = p.price_tk.unwrap_or(0);
        if min_price > 0 && price < min_price {
            continue;
        }
        if max_price > 0 && price > max_price {
            continue;
        }
        if !col_filter.is_empty() && !p.colour.to_lowercase().contains(&col_filter) {
            continue;
        }
        if !fab_filter.is_empty() && !p.fabric.to_lowercase().contains(&fab_filter) {
            continue;
        }
        let s = score_product(p, q_trim);
        if !q_trim.is_empty() && s == 0 {
            continue;
        }
        matched.push((s, p));
    }

    match sort_mode {
        "price_asc" => matched.sort_by_key(|(_, p)| p.price_tk.unwrap_or(i64::MAX)),
        "price_desc" => {
            matched.sort_by_key(|(_, p)| std::cmp::Reverse(p.price_tk.unwrap_or(0)))
        }
        "newest" => matched.sort_by_key(|(_, p)| (!p.verified, p.local_image.is_empty())),
        _ => {
            if !q_trim.is_empty() {
                matched.sort_by(|(s1, _), (s2, _)| s2.cmp(s1));
            }
        }
    }

    let safe_limit = limit.clamp(1, 100);
    let total = matched.len();
    let pages = ((total + safe_limit - 1) / safe_limit).max(1);
    let safe_page = page.max(1).min(pages);
    let start = (safe_page - 1) * safe_limit;
    let data: Vec<Product> = matched
        .into_iter()
        .skip(start)
        .take(safe_limit)
        .map(|(_, p)| p.clone())
        .collect();

    SearchResponse {
        data,
        total,
        page: safe_page,
        limit: safe_limit,
        pages,
        available_colours: colours_set.into_iter().take(24).collect(),
        available_fabrics: fabrics_set.into_iter().take(24).collect(),
    }
}

pub fn validate_order(input: &OrderInput) -> OrderValidationResult {
    let mut errors = Vec::new();
    if input.customer_name.trim().len() < 2 {
        errors.push("Please enter your full name.".to_string());
    }
    let digits: String = input.phone.chars().filter(|c| c.is_ascii_digit()).collect();
    let valid_bd = (digits.len() == 11 && digits.starts_with("01"))
        || (digits.len() == 13 && digits.starts_with("8801"));
    if !valid_bd {
        errors.push("Enter a valid Bangladesh phone number (e.g. 017XXXXXXXX).".to_string());
    }
    if input.address.trim().len() < 5 {
        errors.push("Please enter your full delivery address.".to_string());
    }
    if input.city.trim().is_empty() {
        errors.push("Please select a city or district.".to_string());
    }
    if !matches!(
        input.delivery_area.as_str(),
        "inside_dhaka" | "outside_dhaka" | "international"
    ) {
        errors.push("Please choose a delivery option.".to_string());
    }
    // payment_method may come dynamically from Firestore settings/shop (or be empty if not configured)
    if input.items.is_empty() {
        errors.push("Your cart is empty.".to_string());
    }

    let guard = catalogue_lock().read().ok();
    let list = guard.as_deref().map(|v| v.as_slice()).unwrap_or(&[]);

    let mut subtotal_tk: i64 = 0;
    for item in &input.items {
        if item.quantity <= 0 {
            errors.push("Item quantity must be at least 1.".to_string());
            continue;
        }
        if let Some(p) = list.iter().find(|p| p.slug == item.slug || p.sku == item.slug) {
            if p.stock == "out_of_stock" {
                errors.push(format!("{} is currently out of stock.", p.name));
            }
            subtotal_tk += p.price_tk.unwrap_or(0) * item.quantity;
        } else {
            errors.push(format!("Product '{}' not found in catalogue.", item.slug));
        }
    }

    let delivery_tk = 0; // Delivery charge to confirm with the shop
    let total_tk = subtotal_tk + delivery_tk;
    OrderValidationResult {
        valid: errors.is_empty(),
        subtotal_tk,
        delivery_tk,
        total_tk,
        formatted_subtotal: format_tk(subtotal_tk),
        formatted_total: format_tk(total_tk),
        errors,
    }
}

// ---------------------------------------------------------------------------
// JNI exports for com.dhakamart.sareeapp.core.RustCore
// ---------------------------------------------------------------------------

fn get_str(env: &mut JNIEnv, s: JString) -> String {
    env.get_string(&s)
        .map(|js| js.into())
        .unwrap_or_default()
}

fn ret_str(env: &mut JNIEnv, s: String) -> jstring {
    env.new_string(s)
        .map(|js| js.into_raw())
        .unwrap_or(std::ptr::null_mut())
}

#[no_mangle]
pub extern "system" fn Java_com_dhakamart_sareeapp_core_RustCore_nativeInitCatalogue(
    mut env: JNIEnv,
    _cls: JClass,
    products_json: JString,
) -> jint {
    let json = get_str(&mut env, products_json);
    init_catalogue_from_json(&json) as jint
}

#[no_mangle]
pub extern "system" fn Java_com_dhakamart_sareeapp_core_RustCore_nativeGetCategoriesJson(
    mut env: JNIEnv,
    _cls: JClass,
) -> jstring {
    let cats = compute_categories();
    let json = serde_json::to_string(&cats).unwrap_or_else(|_| "[]".to_string());
    ret_str(&mut env, json)
}

#[no_mangle]
pub extern "system" fn Java_com_dhakamart_sareeapp_core_RustCore_nativeSearchProductsJson(
    mut env: JNIEnv,
    _cls: JClass,
    query: JString,
    category: JString,
    min_price: jlong,
    max_price: jlong,
    colour: JString,
    fabric: JString,
    sort_mode: JString,
    page: jint,
    limit: jint,
) -> jstring {
    let q = get_str(&mut env, query);
    let cat = get_str(&mut env, category);
    let col = get_str(&mut env, colour);
    let fab = get_str(&mut env, fabric);
    let sort = get_str(&mut env, sort_mode);

    let res = search_products(
        &q,
        &cat,
        min_price,
        max_price,
        &col,
        &fab,
        &sort,
        page.max(1) as usize,
        limit.max(1) as usize,
    );
    let json = serde_json::to_string(&res).unwrap_or_else(|_| "{}".to_string());
    ret_str(&mut env, json)
}

#[no_mangle]
pub extern "system" fn Java_com_dhakamart_sareeapp_core_RustCore_nativeGetProductBySlugJson(
    mut env: JNIEnv,
    _cls: JClass,
    slug: JString,
) -> jstring {
    let key = get_str(&mut env, slug);
    let found = catalogue_lock().read().ok().and_then(|list| {
        list.iter()
            .find(|p| p.slug == key || p.sku == key)
            .cloned()
    });
    let json = match found {
        Some(p) => serde_json::to_string(&p).unwrap_or_else(|_| "null".to_string()),
        None => "null".to_string(),
    };
    ret_str(&mut env, json)
}

#[no_mangle]
pub extern "system" fn Java_com_dhakamart_sareeapp_core_RustCore_nativeGetRelatedProductsJson(
    mut env: JNIEnv,
    _cls: JClass,
    slug: JString,
    limit: jint,
) -> jstring {
    let key = get_str(&mut env, slug);
    let items: Vec<Product> = catalogue_lock()
        .read()
        .ok()
        .map(|list| {
            let cat = list
                .iter()
                .find(|p| p.slug == key)
                .map(|p| p.category_slug.clone())
                .unwrap_or_default();
            list.iter()
                .filter(|p| p.slug != key && (cat.is_empty() || p.category_slug == cat))
                .take(limit.max(1) as usize)
                .cloned()
                .collect()
        })
        .unwrap_or_default();
    let json = serde_json::to_string(&items).unwrap_or_else(|_| "[]".to_string());
    ret_str(&mut env, json)
}

#[no_mangle]
pub extern "system" fn Java_com_dhakamart_sareeapp_core_RustCore_nativeFormatPriceTk(
    mut env: JNIEnv,
    _cls: JClass,
    amount: jlong,
) -> jstring {
    ret_str(&mut env, format_tk(amount))
}

#[no_mangle]
pub extern "system" fn Java_com_dhakamart_sareeapp_core_RustCore_nativeValidateOrderJson(
    mut env: JNIEnv,
    _cls: JClass,
    order_json: JString,
) -> jstring {
    let raw = get_str(&mut env, order_json);
    let result = match serde_json::from_str::<OrderInput>(&raw) {
        Ok(input) => validate_order(&input),
        Err(e) => OrderValidationResult {
            valid: false,
            subtotal_tk: 0,
            delivery_tk: 0,
            total_tk: 0,
            formatted_subtotal: format_tk(0),
            formatted_total: format_tk(0),
            errors: vec![format!("Invalid order payload: {}", e)],
        },
    };
    let json = serde_json::to_string(&result).unwrap_or_else(|_| "{}".to_string());
    ret_str(&mut env, json)
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn test_format_tk() {
        assert_eq!(format_tk(3650), "Tk 3,650");
        assert_eq!(format_tk(15900), "Tk 15,900");
        assert_eq!(format_tk(950), "Tk 950");
    }
}

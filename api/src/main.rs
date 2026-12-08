//! Dhaka Mart product API — Rust (Axum) server.
//!
//! Serves the data scraped by `scrape_products.py` (`products.json`).
//! Zero business logic beyond filtering / pagination — the JSON files
//! are the source of truth. Re-run the scraper daily to refresh data.
//!
//! Run:   cargo run            (listens on http://localhost:3000)
//!        PORT=8080 cargo run
//!
//! Endpoints:
//!   GET /api/health                 -> { status, products, updated_at }
//!   GET /api/categories             -> { data: [ { name, slug, product_count } ] }
//!   GET /api/products               -> paginated list
//!       ?category=<slug>  filter by category slug
//!       ?search=<text>    match against name / sku / tags / colour
//!       ?page=1           page number (default 1)
//!       ?limit=20         items per page (default 20, max 100)
//!   GET /api/products/:slug         -> single product or 404

use axum::{
    extract::{Path, Query, State},
    http::StatusCode,
    response::IntoResponse,
    routing::{get, post},
    Json, Router,
};
use serde::{Deserialize, Serialize};
use std::{
    collections::HashMap,
    env, fs,
    net::SocketAddr,
    path::PathBuf,
    sync::{Arc, RwLock},
};
use tower_http::cors::{Any, CorsLayer};

#[derive(Debug, Clone, Serialize, Deserialize)]
struct Product {
    name: String,
    slug: String,
    url: String,
    #[serde(default)]
    price_tk: Option<i64>,
    #[serde(default)]
    sku: String,
    #[serde(default)]
    product_id: Option<i64>,
    #[serde(default)]
    tags: String,
    #[serde(default)]
    barcode: String,
    #[serde(default)]
    colour: String,
    #[serde(default)]
    fabric: String,
    #[serde(default)]
    category: String,
    #[serde(default)]
    category_slug: String,
    #[serde(default)]
    stock: String,
    #[serde(default)]
    image: String,
    #[serde(default)]
    description: String,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
struct Category {
    name: String,
    slug: String,
    product_count: usize,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
struct Outlet {
    id: String,
    name: String,
    address: String,
    phone: String,
    hours: String,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
struct OrderItem {
    sku: String,
    name: String,
    price_tk: i64,
    quantity: i64,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
struct CreateOrderRequest {
    customer_name: String,
    phone: String,
    address: String,
    city: String,
    delivery_area: String,
    payment_method: String,
    items: Vec<OrderItem>,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
struct OrderRecord {
    id: String,
    status: String,
    customer_name: String,
    phone: String,
    address: String,
    city: String,
    delivery_area: String,
    payment_method: String,
    subtotal_tk: i64,
    total_tk: i64,
    items: Vec<OrderItem>,
}

#[derive(Debug, Clone, Serialize)]
struct ListMeta {
    total: usize,
    page: usize,
    limit: usize,
    pages: usize,
}

#[derive(Debug, Clone, Serialize)]
struct ListResponse<T> {
    data: Vec<T>,
    meta: ListMeta,
}

#[derive(Debug, Deserialize)]
struct ListQuery {
    category: Option<String>,
    search: Option<String>,
    q: Option<String>,
    page: Option<usize>,
    limit: Option<usize>,
}

#[derive(Debug)]
struct AppState {
    products: Vec<Product>,
    categories: Vec<Category>,
    outlets: Vec<Outlet>,
    orders: RwLock<HashMap<String, OrderRecord>>,
    updated_at: Option<String>,
    scraped_ok: usize,
    failed: usize,
}

fn data_dir() -> PathBuf {
    if let Ok(dir) = env::var("DATA_DIR") {
        return PathBuf::from(dir);
    }
    let cwd = env::current_dir().unwrap_or_else(|_| PathBuf::from("."));
    if cwd.join("products.json").exists() {
        return cwd;
    }
    if let Ok(exe) = env::current_exe() {
        if let Some(dir) = exe.parent() {
            let api_dir = dir.join("../../");
            if api_dir.join("products.json").exists() {
                return api_dir;
            }
            return dir.to_path_buf();
        }
    }
    cwd
}

fn load_json<T: for<'de> Deserialize<'de>>(path: &PathBuf, what: &str) -> Option<T> {
    match fs::read_to_string(path) {
        Ok(text) => match serde_json::from_str(&text) {
            Ok(v) => Some(v),
            Err(e) => {
                eprintln!("[api] could not parse {}: {}", what, e);
                None
            }
        },
        Err(e) => {
            eprintln!("[api] could not read {} ({}): {}", what, path.display(), e);
            None
        }
    }
}

fn load_state() -> AppState {
    let dir = data_dir();
    let products: Vec<Product> =
        load_json(&dir.join("products.json"), "products.json").unwrap_or_default();
    let categories: Vec<Category> =
        load_json(&dir.join("categories.json"), "categories.json").unwrap_or_default();
    let outlets: Vec<Outlet> =
        load_json(&dir.join("outlets.json"), "outlets.json").unwrap_or_else(|| {
            vec![
                Outlet {
                    id: "dhanmondi".into(),
                    name: "Dhanmondi".into(),
                    address: "Rupayan ZR Plaza, House-46, Satmosjid Road, Dhanmondi".into(),
                    phone: "01794561702".into(),
                    hours: "To confirm with shop".into(),
                },
                Outlet {
                    id: "mirpur-1".into(),
                    name: "Mirpur 1".into(),
                    address: "2/9 Bardhanbari, Dhaka-1216".into(),
                    phone: "01958344155".into(),
                    hours: "To confirm with shop".into(),
                },
                Outlet {
                    id: "uttara".into(),
                    name: "Uttara".into(),
                    address: "16 Garibe Nawaz Avenue, Sector 11, Uttara".into(),
                    phone: "01980505556".into(),
                    hours: "To confirm with shop".into(),
                },
            ]
        });
    let log: Option<serde_json::Value> =
        load_json(&dir.join("scrape_log.json"), "scrape_log.json");
    let updated_at = log
        .as_ref()
        .and_then(|l| l.get("finished_at"))
        .and_then(|v| v.as_str())
        .map(|s| s.to_string());
    let scraped_ok = log
        .as_ref()
        .and_then(|l| l.get("scraped_ok"))
        .and_then(|v| v.as_u64())
        .unwrap_or(products.len() as u64) as usize;
    let failed = log
        .as_ref()
        .and_then(|l| l.get("failed"))
        .and_then(|v| v.as_u64())
        .unwrap_or(0) as usize;

    println!(
        "[api] data dir: {} — {} products, {} categories, {} outlets",
        dir.display(),
        products.len(),
        categories.len(),
        outlets.len()
    );
    AppState {
        products,
        categories,
        outlets,
        orders: RwLock::new(HashMap::new()),
        updated_at,
        scraped_ok,
        failed,
    }
}

async fn health(State(state): State<Arc<AppState>>) -> impl IntoResponse {
    Json(serde_json::json!({
        "status": "ok",
        "products": state.products.len(),
        "categories": state.categories.len(),
        "outlets": state.outlets.len(),
        "updated_at": state.updated_at,
        "scraped_ok": state.scraped_ok,
        "failed": state.failed,
    }))
}

async fn remote_config() -> impl IntoResponse {
    Json(serde_json::json!({
        "hero_video_id": "4t-V3O0g6Lg",
        "sale_enabled": false,
        "sale_title": "Sale — up to 40% off",
        "hotline": "01958-344155",
        "email": "mail@dhakamart.fashion"
    }))
}

async fn list_categories(State(state): State<Arc<AppState>>) -> impl IntoResponse {
    Json(serde_json::json!({ "data": state.categories }))
}

async fn list_outlets(State(state): State<Arc<AppState>>) -> impl IntoResponse {
    Json(serde_json::json!({ "data": state.outlets }))
}

async fn list_products(
    State(state): State<Arc<AppState>>,
    Query(q): Query<ListQuery>,
) -> impl IntoResponse {
    let page = q.page.unwrap_or(1).max(1);
    let limit = q.limit.unwrap_or(20).clamp(1, 100);

    let mut list: Vec<&Product> = state.products.iter().collect();

    if let Some(category) = q.category.as_ref().map(|c| c.to_lowercase()) {
        if !category.is_empty() && category != "saree" && category != "all" {
            list.retain(|p| {
                p.category_slug.to_lowercase() == category
                    || p.name.to_lowercase().contains(&category.replace('-', " "))
            });
        }
    }
    let needle_opt = q.search.as_ref().or(q.q.as_ref()).map(|s| s.to_lowercase());
    if let Some(search) = needle_opt {
        let needle = search.trim();
        if !needle.is_empty() {
            list.retain(|p| {
                format!("{} {} {} {} {} {}", p.name, p.sku, p.tags, p.colour, p.category, p.fabric)
                    .to_lowercase()
                    .contains(needle)
            });
        }
    }

    let total = list.len();
    let pages = ((total + limit - 1) / limit).max(1);
    let page = page.min(pages);
    let start = (page - 1) * limit;
    let data: Vec<Product> = list.into_iter().skip(start).take(limit).cloned().collect();

    Json(ListResponse {
        data,
        meta: ListMeta { total, page, limit, pages },
    })
}

async fn get_product(
    State(state): State<Arc<AppState>>,
    Path(key): Path<String>,
) -> impl IntoResponse {
    match state
        .products
        .iter()
        .find(|p| p.slug == key || p.sku.eq_ignore_ascii_case(&key))
    {
        Some(product) => (StatusCode::OK, Json(serde_json::json!({ "data": product })))
            .into_response(),
        None => (
            StatusCode::NOT_FOUND,
            Json(serde_json::json!({
                "error": "product_not_found",
                "key": key,
            })),
        )
            .into_response(),
    }
}

async fn create_order(
    State(state): State<Arc<AppState>>,
    Json(req): Json<CreateOrderRequest>,
) -> impl IntoResponse {
    if req.items.is_empty() || req.customer_name.trim().is_empty() || req.phone.trim().is_empty() {
        return (
            StatusCode::BAD_REQUEST,
            Json(serde_json::json!({ "error": "invalid_order_payload" })),
        )
            .into_response();
    }
    let subtotal: i64 = req.items.iter().map(|i| i.price_tk * i.quantity).sum();
    let count = state.orders.read().map(|m| m.len()).unwrap_or(0) + 1001;
    let id = format!("DM-2026-{}", count);
    let order = OrderRecord {
        id: id.clone(),
        status: "Processing".into(),
        customer_name: req.customer_name,
        phone: req.phone,
        address: req.address,
        city: req.city,
        delivery_area: req.delivery_area,
        payment_method: req.payment_method,
        subtotal_tk: subtotal,
        total_tk: subtotal,
        items: req.items,
    };
    if let Ok(mut guard) = state.orders.write() {
        guard.insert(id.clone(), order.clone());
    }
    (StatusCode::CREATED, Json(serde_json::json!({ "data": order }))).into_response()
}

async fn get_order(
    State(state): State<Arc<AppState>>,
    Path(id): Path<String>,
) -> impl IntoResponse {
    let found = state.orders.read().ok().and_then(|m| m.get(&id).cloned());
    match found {
        Some(order) => (StatusCode::OK, Json(serde_json::json!({ "data": order }))).into_response(),
        None => (
            StatusCode::NOT_FOUND,
            Json(serde_json::json!({ "error": "order_not_found", "id": id })),
        )
            .into_response(),
    }
}

async fn not_found() -> impl IntoResponse {
    (
        StatusCode::NOT_FOUND,
        Json(serde_json::json!({
            "error": "not_found",
            "hint": "Try GET /api/health, /api/categories, /api/products, /api/outlets",
        })),
    )
}

#[tokio::main]
async fn main() {
    let state = Arc::new(load_state());
    let port: u16 = env::var("PORT")
        .ok()
        .and_then(|p| p.parse().ok())
        .unwrap_or(3000);

    let app = Router::new()
        .route("/api/health", get(health))
        .route("/health", get(health))
        .route("/api/config", get(remote_config))
        .route("/api/categories", get(list_categories))
        .route("/categories", get(list_categories))
        .route("/api/products", get(list_products))
        .route("/products", get(list_products))
        .route("/api/products/:key", get(get_product))
        .route("/products/:key", get(get_product))
        .route("/api/search", get(list_products))
        .route("/search", get(list_products))
        .route("/api/outlets", get(list_outlets))
        .route("/outlets", get(list_outlets))
        .route("/api/orders", post(create_order))
        .route("/orders", post(create_order))
        .route("/api/orders/:id", get(get_order))
        .route("/orders/:id", get(get_order))
        .fallback(not_found)
        .layer(CorsLayer::new().allow_origin(Any))
        .with_state(state);

    let addr = SocketAddr::from(([0, 0, 0, 0], port));
    println!("[api] Dhaka Mart product API (Rust + Axum) on http://localhost:{}", port);
    let listener = tokio::net::TcpListener::bind(addr).await.unwrap();
    axum::serve(listener, app).await.unwrap();
}

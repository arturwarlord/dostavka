import { createClient } from "https://esm.sh/@supabase/supabase-js@2.120.0";
import { SUPABASE_URL, SUPABASE_PUBLISHABLE_KEY, STORAGE_BUCKET } from "./config.js";

const supabase = createClient(SUPABASE_URL, SUPABASE_PUBLISHABLE_KEY, {
  auth: { persistSession: true, autoRefreshToken: true, detectSessionInUrl: true }
});
const $ = (selector, root = document) => root.querySelector(selector);
const money = (minor) => new Intl.NumberFormat("ru-RU", { style: "currency", currency: "RUB", maximumFractionDigits: 0 }).format(Number(minor || 0) / 100);
const esc = (v) => String(v ?? "").replace(/[&<>"']/g, (c) => ({ "&":"&amp;", "<":"&lt;", ">":"&gt;", '"':"&quot;", "'":"&#39;" }[c]));
const imageUrl = (path) => path ? supabase.storage.from(STORAGE_BUCKET).getPublicUrl(path).data.publicUrl : "";
const PRODUCT_LOCAL_IMAGES = {
  philadelphia:"./assets/products/philadelphia.webp",
  dragon:"./assets/products/dragon.webp",
  california:"./assets/products/california.webp",
  baked:"./assets/promo/baked-rolls.webp",
  pepperoni:"./assets/promo/pizza.webp",
  wok:"./assets/promo/wok.webp",
  set:"./assets/promo/sets-evening.webp",
  nigiri:"./assets/products/philadelphia.webp"
};
const CATEGORY_LOCAL_IMAGES = {
  rolls:"./assets/promo/baked-rolls.webp",
  sushi:"./assets/products/philadelphia.webp",
  pizza:"./assets/promo/pizza.webp",
  wok:"./assets/promo/wok.webp",
  sets:"./assets/promo/sets-evening.webp"
};
const CATEGORY_FALLBACK_ICONS = { drinks:"🥤", rolls:"🍣", sushi:"🍙", pizza:"🍕", wok:"🍜", sets:"🍱" };
const productImageUrl = (product) =>
  imageUrl(product?.image_storage_path) ||
  PRODUCT_LOCAL_IMAGES[product?.id] ||
  CATEGORY_LOCAL_IMAGES[product?.category_id] ||
  "";
const productFallbackIcon = (product) => CATEGORY_FALLBACK_ICONS[product?.category_id] || "🍣";
const statusText = { pending:"Ожидает подтверждения", confirmed:"Принят", preparing:"Готовится", ready:"Готов", delivering:"Передан курьеру", completed:"Доставлен", cancelled:"Отменён" };
const statusOrder = ["pending","confirmed","preparing","ready","delivering","completed"];
const state = {
  page:"home", products:[], categories:[], promotions:[], cart:JSON.parse(localStorage.getItem("sushi_cart") || "{}"),
  favorites:JSON.parse(localStorage.getItem("sushi_favorites") || "[]"), user:null, profile:null, orders:[], addresses:[],
  category:"Все", search:"", sort:"popular", authStage:"phone", authPhone:"", toastTimer:null, currentProfileTab:"profile",
  promoIndex:1, promoTimer:null, promoPauseUntil:0, promoPointerX:null, promoListenersBound:false
};
const view = $("#view");
const modalRoot = $("#modal-root");

function toast(message) {
  const box = $("#toast"); box.textContent = message; box.classList.add("show");
  clearTimeout(state.toastTimer); state.toastTimer = setTimeout(() => box.classList.remove("show"), 2800);
}
function setCart() { localStorage.setItem("sushi_cart", JSON.stringify(state.cart)); updateCartCount(); }
function updateCartCount() { $("#cart-count").textContent = Object.values(state.cart).reduce((a,b) => a + Number(b), 0); }
function productById(id) { return state.products.find(p => p.id === id); }
function cartProducts() { return Object.entries(state.cart).map(([id,qty]) => ({ product:productById(id), qty:Number(qty) })).filter(x => x.product && x.qty > 0); }
function cartTotal() { return cartProducts().reduce((sum,x) => sum + x.product.price_minor * x.qty, 0); }
function cartCount() { return Object.values(state.cart).reduce((a,b) => a + Number(b), 0); }
function getQty(id) { return Number(state.cart[id] || 0); }
function isFavorite(id) { return state.favorites.includes(id); }

async function loadCatalog() {
  const [cats, products, promos] = await Promise.all([
    supabase.from("categories").select("id,name,sort_order,is_active").eq("is_active", true).order("sort_order"),
    supabase.from("products").select("id,category_id,name,description,price_minor,currency,weight_label,portion_label,emoji,image_storage_path,sort_order,is_available").eq("is_available", true).eq("currency", "RUB").order("sort_order"),
    supabase.from("promotions").select("id,title,subtitle,image_storage_path,target_category_id,starts_at,ends_at,sort_order,is_active").eq("is_active", true).order("sort_order")
  ]);
  if (cats.error) throw cats.error;
  if (products.error) throw products.error;
  state.categories = cats.data || [];
  state.products = products.data || [];
  const now = Date.now();
  state.promotions = (promos.data || []).filter(p => (!p.starts_at || Date.parse(p.starts_at) <= now) && (!p.ends_at || Date.parse(p.ends_at) > now));
}
async function loadUserData() {
  if (!state.user) { state.profile = null; state.orders = []; state.addresses = []; return; }
  const [profile, orders, addresses, favorites] = await Promise.all([
    supabase.from("profiles").select("id,full_name,phone").eq("id", state.user.id).maybeSingle(),
    supabase.from("orders").select("id,status,fulfillment_method,recipient_name,recipient_phone,address_line,created_at,currency,items_subtotal_minor,delivery_fee_minor,total_minor,order_items(id,product_name,unit_price_minor,quantity,line_total_minor)").order("created_at", { ascending:false }),
    supabase.from("addresses").select("id,label,address_line,apartment,entrance,floor,intercom,courier_comment,is_default").order("created_at", { ascending:false }),
    supabase.from("user_favorites").select("product_id")
  ]);
  if (profile.error) console.warn(profile.error);
  if (orders.error) console.warn(orders.error);
  if (addresses.error) console.warn(addresses.error);
  if (favorites.error) console.warn(favorites.error);
  state.profile = profile.data || null;
  state.orders = orders.data || [];
  state.addresses = addresses.data || [];
  if (!favorites.error) {
    state.favorites = (favorites.data || []).map(x => x.product_id);
    localStorage.setItem("sushi_favorites", JSON.stringify(state.favorites));
  }
}
function productCard(p) {
  const url = productImageUrl(p);
  const qty = getQty(p.id);
  const meta = [p.weight_label, p.portion_label].filter(Boolean).join(" · ");
  return `
    <article class="product-card">
      <div class="product-picture ${url ? "has-photo" : "no-photo"}" data-action="details" data-id="${esc(p.id)}">
        ${url ? '<img loading="lazy" src="' + esc(url) + '" alt="' + esc(p.name) + '">' : '<span class="product-fallback-icon">' + esc(productFallbackIcon(p)) + '</span>'}
        <span class="product-picture-shade"></span>
        <button class="favorite-toggle ${isFavorite(p.id) ? "selected" : ""}" data-action="favorite" data-id="${esc(p.id)}" aria-label="В избранное">${isFavorite(p.id) ? "♥" : "♡"}</button>
        <span class="product-photo-tag">SUSHI_TIME</span>
      </div>
      <div class="product-info">
        <h3>${esc(p.name)}</h3>
        <p>${esc(p.description || "Приготовим специально для вас")}</p>
        ${meta ? '<div class="product-meta">' + esc(meta) + '</div>' : '<div class="product-meta product-meta-empty">Sushi_Time</div>'}
        <div class="product-bottom">
          <span class="price">${money(p.price_minor)}</span>
          ${qty ? '<div class="qty-control"><button class="qty-button" data-action="minus" data-id="' + esc(p.id) + '">−</button><span>' + qty + '</span><button class="qty-button" data-action="plus" data-id="' + esc(p.id) + '">+</button></div>' :
          '<button class="add-button" data-action="add" data-id="' + esc(p.id) + '" aria-label="Добавить в корзину">＋</button>'}
        </div>
      </div>
    </article>`;
}
function productGrid(list) {
  if (!list.length) return '<div class="empty-state"><div class="empty-icon">🍣</div><h3>Здесь пока пусто</h3><p>Попробуйте выбрать другую категорию или изменить поиск.</p></div>';
  return '<div class="product-grid">' + list.map(productCard).join("") + '</div>';
}
function visibleProducts() {
  let list = [...state.products];
  if (state.category !== "Все") {
    const cat = state.categories.find(c => c.name === state.category);
    if (cat) list = list.filter(p => p.category_id === cat.id);
  }
  if (state.search.trim()) {
    const q = state.search.toLowerCase();
    list = list.filter(p => (p.name + " " + p.description).toLowerCase().includes(q));
  }
  if (state.sort === "cheap") list.sort((a,b) => a.price_minor - b.price_minor);
  if (state.sort === "expensive") list.sort((a,b) => b.price_minor - a.price_minor);
  if (state.sort === "name") list.sort((a,b) => a.name.localeCompare(b.name, "ru"));
  return list;
}
const PROMO_SLIDES = [
  { eyebrow:"ХИТЫ ВЕЧЕРА", title:"Сеты для|хорошего вечера", subtitle:"Любимые сочетания в одном заказе", cta:"Смотреть сеты", category:"Сеты", image:"sets-evening.webp", imageUrl:"https://images.pexels.com/photos/37417634/pexels-photo-37417634.jpeg?auto=compress&cs=tinysrgb&w=1920", imagePosition:"center" },
  { eyebrow:"ИЗ ПЕЧИ", title:"Запечённые|роллы", subtitle:"Румяные и насыщенные по вкусу", cta:"Смотреть роллы", category:"Роллы", image:"hero-baked-rolls.webp", imagePosition:"center" },
  { eyebrow:"ГОРЯЧЕЕ ИЗ ПЕЧИ", title:"Ароматная|пицца", subtitle:"С хрустящей корочкой и сочной начинкой", cta:"Смотреть пиццу", category:"Пицца", image:"pizza.webp", imageUrl:"https://images.pexels.com/photos/29605927/pexels-photo-29605927/free-photo-of-delicious-pepperoni-pizza-slice-being-served.jpeg?auto=compress&dpr=1&h=750&w=1260", imagePosition:"center" },
  { eyebrow:"ГОРЯЧЕЕ МЕНЮ", title:"Вок для вкусного|перерыва", subtitle:"Горячее блюдо с ярким вкусом", cta:"Смотреть вок", category:"Вок", image:"wok.webp", imageUrl:"https://images.pexels.com/photos/17308535/pexels-photo-17308535.jpeg?auto=compress&cs=tinysrgb&w=1920", imagePosition:"center" }
];

function promoCategoryName(slide) {
  const match = state.categories.find(c => c.name.trim().toLocaleLowerCase("ru") === slide.category.toLocaleLowerCase("ru"));
  return match ? match.name : "Все";
}
function promoSliderMarkup() {
  const active = ((state.promoIndex % PROMO_SLIDES.length) + PROMO_SLIDES.length) % PROMO_SLIDES.length;
  return `
    <section class="promo-slider" id="promo-slider" aria-label="Подборки Sushi_Time" aria-roledescription="карусель">
      <div class="promo-track">
        ${PROMO_SLIDES.map((slide, i) => {
          const titleParts = slide.title.split("|");
          const fullTitle = titleParts.join(" ");
          return `
          <button class="promo-slide ${i === active ? "is-active" : ""}" type="button"
            data-action="promo-go" data-category="${esc(promoCategoryName(slide))}"
            aria-label="${esc(fullTitle)} — ${esc(slide.cta)}" aria-hidden="${i !== active}">
            <img class="promo-slide-image" src="${esc(slide.imageUrl || "./assets/promo/" + slide.image)}" alt="" ${i === active ? 'fetchpriority="high"' : 'loading="lazy"'} style="object-position:${esc(slide.imagePosition)}">
            <span class="promo-slide-shade"></span>
            <span class="promo-embers" aria-hidden="true"></span>
            <span class="promo-slide-copy">
              <span class="promo-slide-eyebrow"><i></i>${esc(slide.eyebrow)}</span>
              <span class="promo-slide-title"><span>${esc(titleParts[0])}</span><em>${esc(titleParts[1] || "")}</em></span>
              <span class="promo-slide-subtitle">${esc(slide.subtitle)}</span>
              <span class="promo-slide-cta">${esc(slide.cta)} <b>→</b></span>
            </span>
          </button>`;
        }).join("")}
      </div>
      <div class="promo-slider-bottom">
        <div class="promo-slider-dots" role="group" aria-label="Выбрать слайд">
          ${PROMO_SLIDES.map((slide, i) => `<button type="button" class="promo-dot ${i === active ? "active" : ""}" data-action="promo-dot" data-index="${i}" aria-label="Слайд ${i + 1}" aria-current="${i === active ? "true" : "false"}"></button>`).join("")}
        </div>
        <span class="promo-slider-count"><b>${String(active + 1).padStart(2,"0")}</b><i>/</i>${String(PROMO_SLIDES.length).padStart(2,"0")}</span>
        <div class="promo-slider-arrows">
          <button type="button" class="promo-arrow" data-action="promo-prev" aria-label="Предыдущий слайд">←</button>
          <button type="button" class="promo-arrow" data-action="promo-next" aria-label="Следующий слайд">→</button>
        </div>
      </div>
    </section>`;
}
function setPromoSlide(index, fromUser = false) {
  state.promoIndex = (index + PROMO_SLIDES.length) % PROMO_SLIDES.length;
  if (fromUser) state.promoPauseUntil = Date.now() + 10000;
  render();
}
function syncPromoTimer() {
  if (state.page !== "home") {
    if (state.promoTimer) window.clearInterval(state.promoTimer);
    state.promoTimer = null;
    return;
  }
  if (state.promoTimer) return;
  state.promoTimer = window.setInterval(() => {
    if (document.hidden || Date.now() < state.promoPauseUntil || !document.querySelector("#promo-slider")) return;
    setPromoSlide(state.promoIndex + 1, false);
  }, 7000);
}
function bindPromoGestures() {
  if (state.promoListenersBound) return;
  state.promoListenersBound = true;
  document.addEventListener("pointerdown", event => {
    if (!event.target.closest("#promo-slider") || event.target.closest(".promo-slider-bottom")) return;
    state.promoPointerX = event.clientX;
  }, { passive:true });
  document.addEventListener("pointerup", event => {
    if (state.promoPointerX === null) return;
    const distance = event.clientX - state.promoPointerX;
    state.promoPointerX = null;
    if (Math.abs(distance) > 48 && state.page === "home") setPromoSlide(state.promoIndex + (distance < 0 ? 1 : -1), true);
  }, { passive:true });
  document.addEventListener("pointercancel", () => { state.promoPointerX = null; }, { passive:true });
  window.addEventListener("scroll", () => { state.promoPauseUntil = Math.max(state.promoPauseUntil, Date.now() + 2800); }, { passive:true });
  document.addEventListener("visibilitychange", () => {
    if (!document.hidden && state.page === "home") state.promoPauseUntil = Date.now() + 1200;
  });
}
function homePage() {
  // Build the home catalogue from the live Supabase categories and products.
  // Empty categories are omitted so every category tile has a real destination.
  const homeCategories = state.categories
    .map(category => ({
      ...category,
      products: state.products.filter(product => product.category_id === category.id)
    }))
    .filter(category => category.products.length > 0);

  const categoryCards = homeCategories.map(category => {
    const image = CATEGORY_LOCAL_IMAGES[category.id] || "";
    return '<button class="category-card" data-action="home-category-scroll" data-category-id="' + esc(category.id) + '" aria-label="Перейти к категории ' + esc(category.name) + '"><span class="category-card-copy"><b>' + esc(category.name) + '</b><small>Смотреть блюда <span>→</span></small></span>' + (image ? '<span class="category-card-photo"><img loading="lazy" src="' + esc(image) + '" alt=""></span>' : '') + '</button>';
  }).join("");

  const preferredIds = ["set","philadelphia","pepperoni","wok"];
  const preferredProducts = preferredIds
    .map(id => state.products.find(product => product.id === id))
    .filter(Boolean);
  const popularProducts = preferredProducts.length
    ? preferredProducts
    : state.products.slice(0, 4);

  const categorySections = homeCategories.map(category => {
    const targetId = "home-category-" + category.id;
    return '<section class="section home-category-section" id="' + esc(targetId) + '" aria-labelledby="' + esc(targetId) + '-title">' +
      '<div class="section-head">' +
        '<div><span class="section-kicker">КАТЕГОРИЯ МЕНЮ</span><h2 id="' + esc(targetId) + '-title">' + esc(category.name) + '</h2><p>Блюда из категории «' + esc(category.name) + '»</p></div>' +
        '<button class="text-link section-link" data-action="category" data-category="' + esc(category.name) + '">Все блюда <span>↗</span></button>' +
      '</div>' +
      productGrid(category.products) +
    '</section>';
  }).join("");

  return `
    <section class="home-experience">
      ${promoSliderMarkup()}
      <div class="benefit-row">
        <div class="benefit-item">
          <span class="benefit-icon" aria-hidden="true">
            <svg viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg"><path d="M3 7h11v10H3zM14 10h4l3 3v4h-7z" stroke="currentColor" stroke-width="1.7" stroke-linejoin="round"/><circle cx="7.5" cy="18" r="2" fill="#111112" stroke="currentColor" stroke-width="1.7"/><circle cx="17.5" cy="18" r="2" fill="#111112" stroke="currentColor" stroke-width="1.7"/><path d="M17 10v3h4" stroke="currentColor" stroke-width="1.7" stroke-linecap="round"/></svg>
          </span>
          <span><b>Быстрая доставка</b><small>от 30 минут</small></span>
        </div>
        <div class="benefit-item">
          <span class="benefit-icon" aria-hidden="true">
            <svg viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg"><path d="M3 10h18v11H3zM2 6h20v4H2zM12 6v15M12 6H8.7C6.5 6 6 3.2 7.7 2.4 9.5 1.6 12 6 12 6Zm0 0h3.3c2.2 0 2.7-2.8 1-3.6C14.5 1.6 12 6 12 6Z" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"/></svg>
          </span>
          <span><b>Выгодные акции</b><small>и сеты</small></span>
        </div>
        <div class="benefit-item">
          <span class="benefit-icon" aria-hidden="true">
            <svg viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg"><rect x="2.5" y="5" width="19" height="14" rx="2.5" stroke="currentColor" stroke-width="1.7"/><path d="M3 9h18M6 15h4" stroke="currentColor" stroke-width="1.7" stroke-linecap="round"/></svg>
          </span>
          <span><b>Удобная оплата</b><small>онлайн и при получении</small></span>
        </div>
      </div>
    </section>
    <section class="section category-section">
      <div class="section-head">
        <div><span class="section-kicker">НАШЕ МЕНЮ</span><h2>Что сегодня выбираем?</h2><p>Найдите любимое или откройте для себя новое</p></div>
        <button class="text-link section-link" data-page="menu">Все категории <span>↗</span></button>
      </div>
      <div class="category-grid">${categoryCards}</div>
    </section>
    <section class="section popular-section">
      <div class="section-head">
        <div><span class="section-kicker">ВЫБОР ГОСТЕЙ</span><h2>Популярное</h2><p>Блюда, с которых приятно начать</p></div>
        <button class="text-link section-link" data-page="menu">Перейти в меню <span>↗</span></button>
      </div>
      ${productGrid(popularProducts)}
    </section>
    <div class="home-category-sections">${categorySections}</div>
    ${state.promotions.length ? '<section class="section"><div class="section-head"><div><span class="section-kicker">СПЕЦИАЛЬНО ДЛЯ ВАС</span><h2>Акции и предложения</h2><p>Актуальные предложения ресторана</p></div></div><div class="category-grid">' + state.promotions.map(p => '<div class="category-card"><span class="category-card-copy"><b>' + esc(p.title) + '</b><small>' + esc(p.subtitle) + '</small></span></div>').join("") + '</div></section>' : ""}
  `;
}
function menuPage() {
  const chips = ["Все"].concat(state.categories.map(c => c.name));
  const count = visibleProducts().length;
  return `
    <section class="menu-hero">
      <div><span class="section-kicker">SUSHI_TIME · КАТАЛОГ</span><h1 class="page-title">Меню</h1><p>Выберите то, что хочется сегодня</p></div>
      <div class="menu-hero-mark">寿</div>
    </section>
    <div class="menu-tools">
      <label class="menu-search-wrap"><span>⌕</span><input id="menu-search" class="field search-field" placeholder="Найти любимое блюдо…" value="${esc(state.search)}"></label>
      <label class="sort-wrap"><span>Сортировка</span><select id="sort-products" class="select-field"><option value="popular">По популярности</option><option value="cheap">Сначала дешевле</option><option value="expensive">Сначала дороже</option><option value="name">По названию</option></select></label>
    </div>
    <div class="menu-category-bar">
      <span class="menu-filter-label">КАТЕГОРИИ</span>
      <div class="chip-row">${chips.map(c => '<button class="chip ' + (state.category === c ? "active" : "") + '" data-action="category" data-category="' + esc(c) + '">' + esc(c) + '</button>').join("")}</div>
    </div>
    <div class="menu-result-line"><span>${state.category === "Все" ? "Все блюда" : esc(state.category)}</span><b>${count} ${count === 1 ? "позиция" : count > 1 && count < 5 ? "позиции" : "позиций"}</b></div>
    <section class="section menu-products">${productGrid(visibleProducts())}</section>
  `;
}
function cartPage() {
  const items = cartProducts();
  if (!items.length) return '<div class="empty-state"><div class="empty-icon">🛍️</div><h3>Корзина пока пустая</h3><p>Добавьте блюда из меню — они появятся здесь.</p><button class="primary-button" data-page="menu">Открыть меню</button></div>';
  return '<div class="section-head"><div><h1 class="page-title">Корзина</h1><p>' + cartCount() + ' блюд в вашем заказе</p></div><button class="text-link" data-action="clear-cart">Очистить корзину</button></div>' +
    '<div class="cart-layout"><div class="cart-list">' + items.map(x => {
      const p=x.product,u=productImageUrl(p);
      return '<div class="cart-row"><div class="cart-thumb">' + (u ? '<img src="' + esc(u) + '" alt="">' : esc(productFallbackIcon(p))) + '</div><div><h3>' + esc(p.name) + '</h3><small>' + money(p.price_minor) + ' за шт.</small><div class="qty-control" style="margin-top:8px"><button class="qty-button" data-action="minus" data-id="' + esc(p.id) + '">−</button><span>' + x.qty + '</span><button class="qty-button" data-action="plus" data-id="' + esc(p.id) + '">+</button></div></div><div><div class="price">' + money(p.price_minor*x.qty) + '</div><button class="text-link" data-action="remove" data-id="' + esc(p.id) + '">Удалить</button></div></div>';
    }).join("") + '<div style="padding-top:15px"><label class="form-field"><span class="muted">Комментарий ресторану</span><textarea id="restaurant-comment" class="textarea" maxlength="300" placeholder="Пожелания к заказу…">' + esc(localStorage.getItem("sushi_comment") || "") + '</textarea></label></div></div>' +
    '<aside class="summary-card"><h3>Ваш заказ</h3><div class="summary-line"><span>Блюда · ' + cartCount() + '</span><b>' + money(cartTotal()) + '</b></div><div class="summary-line"><span>Доставка</span><span>Уточняется по адресу</span></div><div class="summary-line total"><span>Сумма блюд</span><b>' + money(cartTotal()) + '</b></div><button class="primary-button" data-page="checkout">Оформить заказ →</button><p class="muted" style="font-size:11px;line-height:1.6">Стоимость доставки и окончательная сумма будут подтверждены рестораном. Не добавляем неподтверждённые тарифы.</p></aside></div>';
}
function authPanel() {
  if (state.authStage === "code") return '<div class="auth-card"><span class="eyebrow">ПОДТВЕРЖДЕНИЕ НОМЕРА</span><h2>Введите код из SMS</h2><p class="muted">Отправили код на ' + esc(state.authPhone) + '</p><input id="otp-code" class="field" inputmode="numeric" autocomplete="one-time-code" maxlength="6" placeholder="Код из SMS"><button class="primary-button" style="width:100%" data-action="verify-otp">Подтвердить</button><button class="text-link" data-action="change-phone">Изменить номер</button><div class="notice">Для входа нужен включённый Phone Auth и настроенный SMS-провайдер в Supabase.</div></div>';
  return '<div class="auth-card"><span class="eyebrow">ВАШ SUSHI_TIME</span><h2>Войти или создать профиль</h2><p class="muted">Введите номер телефона. Мы отправим одноразовый код подтверждения.</p><input id="auth-phone" class="field" type="tel" autocomplete="tel" placeholder="+7 999 123-45-67" value="' + esc(state.authPhone) + '"><button class="primary-button" style="width:100%" data-action="send-otp">Получить код</button><p class="muted" style="font-size:11px;line-height:1.6">Продолжая, вы подтверждаете согласие на обработку данных для входа и оформления заказа.</p></div>';
}
function profilePage() {
  if (!state.user) return authPanel();
  const p = state.profile || {};
  const name = p.full_name || state.user.phone || "Покупатель";
  const tab = state.currentProfileTab;
  let content = "";
  if (tab === "profile") content = '<div class="panel-card"><h2>Личные данные</h2><div class="form-grid"><div class="form-field full"><label>Имя</label><input id="profile-name" class="field" maxlength="60" value="' + esc(p.full_name || "") + '" placeholder="Ваше имя"></div><div class="form-field full"><label>Телефон</label><input class="field" disabled value="' + esc(state.user.phone || "") + '"></div></div><button class="primary-button" style="margin-top:16px" data-action="save-profile">Сохранить</button></div>';
  if (tab === "addresses") content = '<div class="panel-card"><div class="section-head"><h2>Мои адреса</h2><button class="primary-button" data-action="add-address">＋ Добавить</button></div>' + (state.addresses.length ? state.addresses.map(a => '<div class="address-card"><div><b>' + esc(a.label) + (a.is_default ? ' · По умолчанию' : '') + '</b><small>' + esc(a.address_line) + ', кв. ' + esc(a.apartment) + ', подъезд ' + esc(a.entrance) + '</small></div><button class="text-link" data-action="delete-address" data-id="' + esc(a.id) + '">Удалить</button></div>').join("") : '<p class="muted">Сохранённых адресов пока нет.</p>') + '</div>';
  if (tab === "favorites") content = '<div class="panel-card"><h2>Избранное</h2>' + productGrid(state.products.filter(x => isFavorite(x.id))) + '</div>';
  if (tab === "orders") content = '<div class="panel-card"><h2>История заказов</h2>' + orderCards() + '</div>';
  return '<div class="section-head"><div><h1 class="page-title">Профиль</h1><p>Ваши данные и настройки</p></div></div><div class="profile-grid"><aside class="profile-side"><div class="profile-avatar">' + esc((name[0] || "S").toUpperCase()) + '</div><b>' + esc(name) + '</b><button class="profile-item ' + (tab==="profile"?"active":"") + '" data-action="profile-tab" data-tab="profile">Личные данные</button><button class="profile-item ' + (tab==="addresses"?"active":"") + '" data-action="profile-tab" data-tab="addresses">Мои адреса</button><button class="profile-item ' + (tab==="favorites"?"active":"") + '" data-action="profile-tab" data-tab="favorites">Избранное</button><button class="profile-item ' + (tab==="orders"?"active":"") + '" data-action="profile-tab" data-tab="orders">История заказов</button><button class="profile-item" data-action="sign-out">Выйти из аккаунта</button></aside><div>' + content + '</div></div>';
}
function orderCards() {
  if (!state.orders.length) return '<div class="empty-state"><div class="empty-icon">📦</div><h3>Заказов пока нет</h3><p>Когда вы оформите первый заказ, он появится здесь.</p><button class="primary-button" data-page="menu">Выбрать блюда</button></div>';
  return '<div class="orders-list">' + state.orders.map(o => '<article class="order-card"><div><h3>Заказ #' + esc(o.id.slice(0,8).toUpperCase()) + '</h3><small>' + new Date(o.created_at).toLocaleString("ru-RU") + ' · ' + esc(o.fulfillment_method === "pickup" ? "Самовывоз" : "Доставка") + '</small><p class="muted" style="font-size:12px">' + (o.order_items || []).map(i => esc(i.product_name) + ' × ' + i.quantity).join(", ") + '</p><div class="status-steps">' + statusOrder.map((s,i) => '<span class="' + (statusOrder.indexOf(o.status) >= i ? "done" : "") + '"></span>').join("") + '</div></div><div><span class="status-pill">' + esc(statusText[o.status] || o.status) + '</span><div class="price" style="margin-top:12px">' + (o.total_minor == null ? money(o.items_subtotal_minor) + " + доставка" : money(o.total_minor)) + '</div></div></article>').join("") + '</div>';
}
function ordersPage() {
  if (!state.user) return '<div class="section-head"><div><h1 class="page-title">Мои заказы</h1><p>Войдите, чтобы видеть историю и статусы заказов</p></div></div>' + authPanel();
  return '<div class="section-head"><div><h1 class="page-title">Мои заказы</h1><p>История и актуальные статусы</p></div><button class="secondary-button" data-action="refresh-orders">Обновить</button></div>' + orderCards();
}
function checkoutPage() {
  if (!state.user) return '<div class="section-head"><div><h1 class="page-title">Оформление</h1><p>Для отправки заказа войдите по номеру телефона</p></div></div>' + authPanel();
  const profile = state.profile || {};
  if (!cartProducts().length) return cartPage();
  const phone = state.user.phone || profile.phone || "";
  const comment = localStorage.getItem("sushi_comment") || "";
  return '<div class="section-head"><div><h1 class="page-title">Оформление заказа</h1><p>Проверьте контактные данные и состав заказа</p></div></div><div class="cart-layout"><div class="cart-list">' +
    '<h3>Способ получения</h3><div class="radio-row"><label class="radio-card"><input type="radio" name="fulfillment" value="delivery" checked> Доставка</label><label class="radio-card"><input type="radio" name="fulfillment" value="pickup"> Самовывоз</label></div>' +
    '<div class="form-grid" style="margin-top:18px"><div class="form-field"><label>Имя получателя</label><input class="field" id="checkout-name" value="' + esc(profile.full_name || "") + '" placeholder="Ваше имя"></div><div class="form-field"><label>Телефон</label><input class="field" id="checkout-phone" value="' + esc(phone) + '" placeholder="+79991234567"></div>' +
    '<div class="form-field full" id="address-wrap"><label>Адрес доставки</label><input class="field" id="checkout-address" placeholder="Город, улица, дом"></div><div class="form-field"><label>Квартира</label><input class="field" id="checkout-apartment"></div><div class="form-field"><label>Подъезд</label><input class="field" id="checkout-entrance"></div><div class="form-field"><label>Этаж</label><input class="field" id="checkout-floor"></div><div class="form-field"><label>Домофон</label><input class="field" id="checkout-intercom"></div>' +
    '<div class="form-field full" id="courier-comment-wrap"><label>Комментарий курьеру</label><textarea class="textarea" id="courier-comment" placeholder="Как найти дом, код ворот…"></textarea></div><div class="form-field full"><label>Комментарий ресторану</label><textarea class="textarea" id="checkout-restaurant-comment" maxlength="300">' + esc(comment) + '</textarea></div><div class="form-field full"><label>Предпочтение оплаты</label><div class="radio-row"><label class="radio-card"><input type="radio" name="payment" value="cash_on_receipt" checked> Наличными при получении</label><label class="radio-card"><input type="radio" name="payment" value="card_on_receipt"> Картой при получении</label></div></div></div>' +
    '<div class="notice">Оплата онлайн пока не подключена. Выбор способа оплаты — только предпочтение для ресторана. Стоимость доставки будет уточнена отдельно.</div></div><aside class="summary-card"><h3>Ваш заказ</h3>' +
    cartProducts().map(x => '<div class="summary-line"><span>' + esc(x.product.name) + ' × ' + x.qty + '</span><b>' + money(x.product.price_minor*x.qty) + '</b></div>').join("") +
    '<div class="summary-line"><span>Доставка</span><span>Уточняется</span></div><div class="summary-line total"><span>Блюда</span><b>' + money(cartTotal()) + '</b></div><button class="primary-button" style="width:100%" data-action="submit-order">Подтвердить заказ</button></aside></div>';
}
function favoritesPage() {
  return '<div class="section-head"><div><h1 class="page-title">Избранное</h1><p>Блюда, которые вы сохранили</p></div></div>' + productGrid(state.products.filter(p => isFavorite(p.id)));
}
function render() {
  document.querySelectorAll("[data-page]").forEach(b => b.classList.toggle("active", b.dataset.page === state.page));
  if (state.page === "home") view.innerHTML = homePage();
  else if (state.page === "menu") view.innerHTML = menuPage();
  else if (state.page === "favorites") view.innerHTML = favoritesPage();
  else if (state.page === "cart") view.innerHTML = cartPage();
  else if (state.page === "checkout") view.innerHTML = checkoutPage();
  else if (state.page === "orders") view.innerHTML = ordersPage();
  else if (state.page === "profile") view.innerHTML = profilePage();
  const sort = $("#sort-products"); if (sort) sort.value = state.sort;
  updateCartCount();
  if (state.page === "home") bindPromoGestures();
  syncPromoTimer();
}
function navigate(page) { state.page = page; render(); window.scrollTo({top:0,behavior:"smooth"}); }
function changeQty(id, delta) {
  const next = getQty(id) + delta;
  if (next <= 0) delete state.cart[id]; else state.cart[id] = Math.min(99,next);
  setCart(); render();
}
function openModal(title, body) {
  modalRoot.innerHTML = '<div class="modal-backdrop" data-action="close-modal"><section class="modal" role="dialog" aria-modal="true"><div class="modal-head"><h2>' + title + '</h2><button class="modal-close" data-action="close-modal">×</button></div><div class="modal-body">' + body + '</div></section></div>';
}
function closeModal() { modalRoot.innerHTML = ""; }
function details(id) {
  const p=productById(id); if(!p) return;
  const u=productImageUrl(p), qty=getQty(id);
  openModal(esc(p.name), '<div class="detail-picture">' + (u ? '<img src="' + esc(u) + '" alt="' + esc(p.name) + '">' : '<span class="product-fallback-icon">' + esc(productFallbackIcon(p)) + '</span>') + '</div><p class="muted" style="line-height:1.7">' + esc(p.description) + '</p><p class="muted">' + esc(p.weight_label) + ' · ' + esc(p.portion_label) + '</p><div class="product-bottom"><span class="price">' + money(p.price_minor) + '</span>' + (qty ? '<div class="qty-control"><button class="qty-button" data-action="minus" data-id="' + esc(id) + '">−</button><b>' + qty + '</b><button class="qty-button" data-action="plus" data-id="' + esc(id) + '">+</button></div>' : '<button class="primary-button" data-action="add" data-id="' + esc(id) + '">Добавить в корзину</button>') + '</div>');
}
async function toggleFavorite(id) {
  if (isFavorite(id)) state.favorites = state.favorites.filter(x => x !== id);
  else state.favorites.push(id);
  localStorage.setItem("sushi_favorites", JSON.stringify(state.favorites));
  if (state.user) {
    if (isFavorite(id)) {
      await supabase.from("user_favorites").upsert({ user_id:state.user.id, product_id:id }, { onConflict:"user_id,product_id", ignoreDuplicates:true });
    } else {
      await supabase.from("user_favorites").delete().eq("user_id",state.user.id).eq("product_id",id);
    }
  }
  render();
}
async function sendOtp() {
  const phone = ($("#auth-phone")?.value || state.authPhone).replace(/[^\d+]/g,"");
  if (!/^\+[1-9]\d{9,14}$/.test(phone)) return toast("Введите телефон в международном формате, например +79991234567");
  state.authPhone = phone;
  const { error } = await supabase.auth.signInWithOtp({ phone });
  if (error) return toast("Не удалось отправить SMS: " + error.message);
  state.authStage = "code"; render(); toast("Код отправлен на ваш номер");
}
async function verifyOtp() {
  const token = ($("#otp-code")?.value || "").trim();
  if (!/^\d{6}$/.test(token)) return toast("Введите шестизначный код из SMS");
  const { data, error } = await supabase.auth.verifyOtp({ phone:state.authPhone, token, type:"sms" });
  if (error) return toast("Код не принят: " + error.message);
  state.user = data.user;
  await loadUserData();
  state.currentProfileTab = "profile";
  state.authStage = "phone";
  render();
  toast("Вы вошли в Sushi_Time");
}
async function saveProfile() {
  const name = ($("#profile-name")?.value || "").trim();
  if (name.length < 2 || name.length > 60) return toast("Имя должно содержать от 2 до 60 символов");
  const { error } = await supabase.from("profiles").upsert({ id:state.user.id, full_name:name, phone:state.user.phone || "" });
  if (error) return toast("Не удалось сохранить профиль: " + error.message);
  await loadUserData(); render(); toast("Профиль сохранён");
}
async function addAddress() {
  openModal("Новый адрес", '<div class="form-grid"><div class="form-field full"><label>Название</label><input id="address-label" class="field" value="Дом"></div><div class="form-field full"><label>Адрес</label><input id="address-line" class="field" placeholder="Город, улица, дом"></div><div class="form-field"><label>Квартира</label><input id="address-apartment" class="field"></div><div class="form-field"><label>Подъезд</label><input id="address-entrance" class="field"></div><div class="form-field"><label>Этаж</label><input id="address-floor" class="field"></div><div class="form-field"><label>Домофон</label><input id="address-intercom" class="field"></div><div class="form-field full"><label>Комментарий курьеру</label><textarea id="address-comment" class="textarea"></textarea></div><div class="form-field full"><label class="radio-card"><input id="address-default" type="checkbox"> Сделать адресом по умолчанию</label></div></div><button class="primary-button" style="width:100%;margin-top:15px" data-action="save-address">Сохранить адрес</button>');
}
async function saveAddress() {
  const address = ($("#address-line")?.value || "").trim();
  if (address.length < 5) return toast("Укажите полный адрес");
  const row = { user_id:state.user.id, label:($("#address-label").value || "Дом").trim(), address_line:address,
    apartment:$("#address-apartment").value.trim(), entrance:$("#address-entrance").value.trim(), floor:$("#address-floor").value.trim(),
    intercom:$("#address-intercom").value.trim(), courier_comment:$("#address-comment").value.trim(), is_default:$("#address-default").checked };
  const { error } = await supabase.from("addresses").insert(row);
  if (error) return toast("Не удалось сохранить адрес: " + error.message);
  closeModal(); await loadUserData(); render(); toast("Адрес сохранён");
}
async function deleteAddress(id) {
  if (!confirm("Удалить сохранённый адрес?")) return;
  const { error } = await supabase.from("addresses").delete().eq("id",id);
  if (error) return toast("Не удалось удалить адрес: " + error.message);
  await loadUserData(); render();
}
async function submitOrder() {
  const items = cartProducts();
  if (!items.length) return toast("Корзина пуста");
  const fulfillment = $('input[name="fulfillment"]:checked')?.value || "delivery";
  const payment = $('input[name="payment"]:checked')?.value || "cash_on_receipt";
  const recipientName = ($("#checkout-name")?.value || "").trim();
  const phone = ($("#checkout-phone")?.value || "").replace(/[^\d+]/g,"");
  const address = ($("#checkout-address")?.value || "").trim();
  if (recipientName.length < 2) return toast("Введите имя получателя");
  if (!/^\+[1-9]\d{9,14}$/.test(phone)) return toast("Проверьте номер телефона в международном формате");
  if (fulfillment === "delivery" && address.length < 5) return toast("Укажите адрес доставки");
  const comment = ($("#checkout-restaurant-comment")?.value || "").slice(0,300);
  localStorage.setItem("sushi_comment",comment);
  const args = {
    p_request_id:crypto.randomUUID(), p_fulfillment_method:fulfillment, p_recipient_name:recipientName,
    p_recipient_phone:phone, p_address_line:fulfillment === "delivery" ? address : null,
    p_apartment:$("#checkout-apartment")?.value.trim() || "", p_entrance:$("#checkout-entrance")?.value.trim() || "",
    p_floor:$("#checkout-floor")?.value.trim() || "", p_intercom:$("#checkout-intercom")?.value.trim() || "",
    p_courier_comment:fulfillment === "delivery" ? ($("#courier-comment")?.value.trim() || "") : "",
    p_restaurant_comment:comment, p_payment_preference:payment,
    p_items:items.map(x => ({ product_id:x.product.id, quantity:x.qty }))
  };
  const button = $('[data-action="submit-order"]'); if(button) {button.disabled=true;button.textContent="Отправляем…";}
  const { data, error } = await supabase.rpc("create_order", args);
  if (error) { if(button){button.disabled=false;button.textContent="Подтвердить заказ";} return toast("Не удалось оформить заказ: " + error.message); }
  state.cart = {}; setCart(); localStorage.removeItem("sushi_comment");
  await loadUserData(); navigate("orders"); toast("Заказ создан. Номер: " + String(data).slice(0,8).toUpperCase());
}
async function signOut() {
  await supabase.auth.signOut();
  state.user=null;state.profile=null;state.orders=[];state.addresses=[];state.page="profile";render();toast("Вы вышли из аккаунта");
}
async function init() {
  updateCartCount();
  if (!SUPABASE_URL || !SUPABASE_PUBLISHABLE_KEY) {
    view.innerHTML='<div class="empty-state"><h3>Не настроено подключение</h3><p>Добавьте Supabase URL и publishable key в config.js.</p></div>';return;
  }
  try {
    await loadCatalog();
    const { data } = await supabase.auth.getSession();
    state.user = data.session?.user || null;
    await loadUserData();
    render();
  } catch (e) {
    console.error(e);
    view.innerHTML='<div class="empty-state"><div class="empty-icon">⚠️</div><h3>Не удалось загрузить меню</h3><p>' + esc(e.message || "Проверьте подключение к интернету и настройки Supabase.") + '</p><button class="primary-button" data-action="reload">Повторить</button></div>';
  }
  supabase.auth.onAuthStateChange((_event, session) => {
    const newUser = session?.user || null;
    if (newUser?.id !== state.user?.id) {
      state.user = newUser;
      // Do not await Supabase requests inside onAuthStateChange; defer to avoid auth-lock deadlocks.
      Promise.resolve().then(async()=>{ await loadUserData(); render(); });
    }
  });
  document.addEventListener("click", async (event) => {
    const pageButton = event.target.closest("[data-page]");
    if (pageButton) { event.preventDefault(); navigate(pageButton.dataset.page); return; }
    const button = event.target.closest("[data-action]");
    if (!button) return;
    const action = button.dataset.action, id = button.dataset.id;
    if (action === "promo-next") { setPromoSlide(state.promoIndex + 1, true); return; }
    else if (action === "promo-prev") { setPromoSlide(state.promoIndex - 1, true); return; }
    else if (action === "promo-dot") { setPromoSlide(Number(button.dataset.index) || 0, true); return; }
    else if (action === "promo-go") {
      const categoryName = button.dataset.category || "Все";
      const targetCategory = state.categories.find(c => c.name.trim().toLocaleLowerCase("ru") === categoryName.trim().toLocaleLowerCase("ru"));
      const targetSection = targetCategory ? document.getElementById("home-category-" + targetCategory.id) : null;
      if (state.page === "home" && targetSection) {
        targetSection.scrollIntoView({ behavior:"smooth", block:"start" });
        return;
      }
      state.category = targetCategory ? targetCategory.name : "Все";
      state.page = "menu"; state.search = ""; render(); window.scrollTo({top:0,behavior:"smooth"}); return;
    }
    if (action === "add" || action === "plus") changeQty(id,1);
    else if (action === "minus") changeQty(id,-1);
    else if (action === "remove") { delete state.cart[id]; setCart(); render(); }
    else if (action === "favorite") { event.stopPropagation(); await toggleFavorite(id); }
    else if (action === "details") details(id);
    else if (action === "home-category-scroll") {
      const targetSection = document.getElementById("home-category-" + button.dataset.categoryId);
      if (targetSection) targetSection.scrollIntoView({ behavior:"smooth", block:"start" });
    }
    else if (action === "category") { state.category=button.dataset.category;state.page="menu";state.search="";render(); }
    else if (action === "clear-cart") { if(confirm("Очистить корзину?")){state.cart={};setCart();render();} }
    else if (action === "send-otp") await sendOtp();
    else if (action === "verify-otp") await verifyOtp();
    else if (action === "change-phone") {state.authStage="phone";render();}
    else if (action === "save-profile") await saveProfile();
    else if (action === "profile-tab") {state.currentProfileTab=button.dataset.tab;render();}
    else if (action === "sign-out") await signOut();
    else if (action === "add-address") addAddress();
    else if (action === "save-address") await saveAddress();
    else if (action === "delete-address") await deleteAddress(id);
    else if (action === "submit-order") await submitOrder();
    else if (action === "refresh-orders") {await loadUserData();render();toast("Заказы обновлены");}
    else if (action === "close-modal") { if(event.target === button || button.classList.contains("modal-close")) closeModal(); }
    else if (action === "reload") { view.innerHTML='<section class="loading-state"><div class="spinner"></div><p>Загружаем меню…</p></section>';await init();}
  });
  document.addEventListener("input", (event) => {
    if (event.target.id === "menu-search") { state.search=event.target.value; const pos=event.target.selectionStart; render(); const field=$("#menu-search");if(field){field.focus();field.setSelectionRange(pos,pos);} }
    if (event.target.id === "restaurant-comment") localStorage.setItem("sushi_comment",event.target.value.slice(0,300));
  });
  document.addEventListener("change", (event) => {
    if (event.target.id === "sort-products") {state.sort=event.target.value;render();}
    if (event.target.name === "fulfillment") {
      const pickup=event.target.value==="pickup";
      $("#address-wrap")?.classList.toggle("hidden",pickup);
      $("#courier-comment-wrap")?.classList.toggle("hidden",pickup);
    }
  });
  $("#search-focus")?.addEventListener("click",()=>{navigate("menu");setTimeout(()=>$("#menu-search")?.focus(),50);});
  supabase.channel("client-order-updates").on("postgres_changes",{event:"UPDATE",schema:"public",table:"orders"},async()=>{if(state.user){await loadUserData();if(state.page==="orders"||state.page==="profile")render();}}).subscribe();
  supabase.channel("client-catalog-updates")
    .on("postgres_changes",{event:"*",schema:"public",table:"products"},async()=>{await loadCatalog();render();})
    .on("postgres_changes",{event:"*",schema:"public",table:"promotions"},async()=>{await loadCatalog();render();})
    .subscribe();
  // Polling is retained as a fallback if Realtime is not enabled for this project.
  window.setInterval(async()=>{if(state.user&&(state.page==="orders"||state.page==="profile")){await loadUserData();render();}},30000);
  window.setInterval(async()=>{if(state.page==="home"||state.page==="menu"){await loadCatalog();render();}},90000);
}
init();

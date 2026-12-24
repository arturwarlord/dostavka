import { createClient } from "https://esm.sh/@supabase/supabase-js@2.120.0";
import { SUPABASE_URL, SUPABASE_PUBLISHABLE_KEY, STORAGE_BUCKET } from "./config.js";

const supabase = createClient(SUPABASE_URL, SUPABASE_PUBLISHABLE_KEY, { auth:{persistSession:true,autoRefreshToken:true} });
const app = document.querySelector("#app");
const modalRoot = document.querySelector("#modal-root");
const money = (minor) => new Intl.NumberFormat("ru-RU",{style:"currency",currency:"RUB",maximumFractionDigits:0}).format(Number(minor||0)/100);
const esc = (v) => String(v ?? "").replace(/[&<>"']/g,(c)=>({"&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;","'":"&#39;"}[c]));
const imageUrl = (path) => path ? supabase.storage.from(STORAGE_BUCKET).getPublicUrl(path).data.publicUrl : "";
const statuses = ["pending","confirmed","preparing","ready","delivering","completed","cancelled"];
const statusText = {pending:"Новый",confirmed:"Принят",preparing:"Готовится",ready:"Готов",delivering:"У курьера",completed:"Завершён",cancelled:"Отменён"};
const state = {user:null,role:null,orders:[],products:[],categories:[],promotions:[],page:"overview",orderFilter:"all",search:"",loading:false};
let toastTimer = null;
function toast(message){const el=document.querySelector("#toast");el.textContent=message;el.classList.add("show");clearTimeout(toastTimer);toastTimer=setTimeout(()=>el.classList.remove("show"),3000);}
function isManager(){return state.role==="owner"||state.role==="manager";}
function roleText(){return ({owner:"Владелец",manager:"Менеджер",operator:"Оператор"}[state.role]||"Администратор");}
function loginPage(error=""){
  app.innerHTML='<main class="login-page"><section class="login-card"><div class="brand"><span class="brand-mark">寿</span><span>Sushi_<b>Time</b></span></div><span class="eyebrow">ПАНЕЛЬ УПРАВЛЕНИЯ</span><h1>Добро пожаловать</h1><p class="muted">Войдите, чтобы управлять заказами, меню и работой ресторана.</p><form id="login-form"><label class="label" for="login-name">Логин</label><input id="login-name" class="field" autocomplete="username" value="admin" required><label class="label" for="login-password">Пароль</label><input id="login-password" class="field" type="password" autocomplete="current-password" placeholder="Введите пароль" required><button class="primary-button" id="login-submit" type="submit">Войти в панель →</button><div class="error-text">' + esc(error) + '</div></form><div class="login-foot">Доступ разрешён только активным администраторам Sushi_Time. Роль проверяется по защищённой записи Supabase, а не по введённому логину.</div></section></main>';
  document.querySelector("#login-form").addEventListener("submit",login);
}
async function validateAdmin(){
  const {data:{session}}=await supabase.auth.getSession();
  if(!session){state.user=null;state.role=null;return false;}
  const {data:membership,error}=await supabase.from("admin_users").select("role,is_active").eq("user_id",session.user.id).maybeSingle();
  if(error||!membership||!membership.is_active||!["owner","manager","operator"].includes(membership.role)){
    await supabase.auth.signOut();state.user=null;state.role=null;return false;
  }
  state.user=session.user;state.role=membership.role;return true;
}
async function login(event){
  event.preventDefault();
  const button=document.querySelector("#login-submit");button.disabled=true;button.textContent="Проверяем…";
  const loginName=document.querySelector("#login-name").value.trim();
  const password=document.querySelector("#login-password").value;
  if(loginName!=="admin"){
    loginPage("Используйте логин, назначенный для панели: admin.");return;
  }
  const {data,error}=await supabase.functions.invoke("admin-login",{body:{login:loginName,password}});
  if(error||!data?.access_token||!data?.refresh_token){
    loginPage("Не удалось войти. Проверьте пароль и настройки авторизации.");return;
  }
  const {error:setError}=await supabase.auth.setSession({access_token:data.access_token,refresh_token:data.refresh_token});
  if(setError){loginPage("Не удалось создать защищённую сессию: "+setError.message);return;}
  if(!(await validateAdmin())){loginPage("У этого аккаунта нет активной роли администратора.");return;}
  await loadAll();render();
}
async function loadAll(){
  state.loading=true;
  const [orders,products,categories,promotions]=await Promise.all([
    supabase.from("orders").select("id,status,fulfillment_method,recipient_name,recipient_phone,address_line,apartment,entrance,floor,intercom,courier_comment,restaurant_comment,payment_preference,currency,items_subtotal_minor,delivery_fee_minor,total_minor,created_at,order_items(id,product_id,product_name,unit_price_minor,quantity,line_total_minor)").order("created_at",{ascending:false}),
    supabase.from("products").select("id,name,description,category_id,price_minor,currency,weight_label,portion_label,emoji,image_storage_path,sort_order,is_available").order("sort_order"),
    supabase.from("categories").select("id,name,sort_order,is_active").order("sort_order"),
    supabase.from("promotions").select("id,title,subtitle,image_storage_path,target_category_id,starts_at,ends_at,sort_order,is_active").order("sort_order")
  ]);
  if(orders.error)toast("Ошибка загрузки заказов: "+orders.error.message);
  if(products.error)toast("Ошибка загрузки меню: "+products.error.message);
  state.orders=orders.data||[];state.products=products.data||[];state.categories=categories.data||[];state.promotions=promotions.data||[];
  state.loading=false;
}
function metric(label,value,icon,sub){return '<article class="metric"><div class="metric-top"><span>'+label+'</span><span class="metric-icon">'+icon+'</span></div><strong>'+value+'</strong><small>'+sub+'</small></article>';}
function dashboard(){
  const pending=state.orders.filter(o=>o.status==="pending").length;
  const inWork=state.orders.filter(o=>["confirmed","preparing","ready","delivering"].includes(o.status)).length;
  const completed=state.orders.filter(o=>o.status==="completed").length;
  const today=new Date().toDateString();
  const todayOrders=state.orders.filter(o=>new Date(o.created_at).toDateString()===today);
  return '<div class="page-head"><div><h2>Обзор</h2><p>Текущая ситуация в Sushi_Time</p></div><button class="secondary-button" data-action="refresh">↻ Обновить</button></div><div class="metrics">'+
    metric("Новые заказы",pending,"✦","Требуют внимания")+metric("В работе",inWork,"◷","Приняты и готовятся")+metric("За сегодня",todayOrders.length,"▤","Заказы за текущий день")+metric("Завершено",completed,"✓","За всё время")+
    '</div><section class="panel" style="margin-top:20px"><div class="panel-head"><h3>Последние заказы</h3><button class="table-action" data-page="orders">Все заказы →</button></div>'+ordersTable(state.orders.slice(0,7),true)+'</section>';
}
function ordersTable(orders,compact=false){
  if(!orders.length)return '<div class="empty"><b>Заказов пока нет</b>Новые заказы появятся здесь автоматически.</div>';
  return '<div class="table-wrap"><table><thead><tr><th>Заказ</th><th>Клиент</th><th>Получение</th><th>Сумма блюд</th><th>Статус</th><th></th></tr></thead><tbody>'+orders.map(o=>{
    const ref=o.id.slice(0,8).toUpperCase();
    return '<tr><td><span class="table-main">#'+esc(ref)+'</span><div class="table-sub">'+new Date(o.created_at).toLocaleString("ru-RU")+'</div></td><td><span class="table-main">'+esc(o.recipient_name)+'</span><div class="table-sub">'+esc(o.recipient_phone)+'</div></td><td>'+ (o.fulfillment_method==="pickup"?"Самовывоз":"Доставка") +'</td><td><span class="table-main">'+money(o.items_subtotal_minor)+'</span><div class="table-sub">'+(o.total_minor==null?"Доставка уточняется": "Итого: "+money(o.total_minor))+'</div></td><td><span class="status '+esc(o.status)+'">'+esc(statusText[o.status]||o.status)+'</span></td><td><button class="table-action" data-action="order-detail" data-id="'+esc(o.id)+'">Открыть</button></td></tr>';
  }).join("")+'</tbody></table></div>';
}
function ordersPage(){
  const filtered=state.orders.filter(o=>state.orderFilter==="all"||o.status===state.orderFilter);
  return '<div class="page-head"><div><h2>Заказы</h2><p>Очередь и статусы заказов клиентов</p></div><button class="secondary-button" data-action="refresh">↻ Обновить</button></div><div class="filters"><input id="order-search" class="field" placeholder="Поиск по номеру, имени или телефону" value="'+esc(state.search)+'"><select id="order-filter" class="select-field">'+
    '<option value="all">Все статусы</option>'+statuses.map(s=>'<option value="'+s+'">'+statusText[s]+'</option>').join("")+'</select></div><section class="panel">'+ordersTable(filtered)+'</section>';
}
function productsPage(){
  const list=state.products.filter(p=>(p.name+" "+p.description).toLowerCase().includes(state.search.toLowerCase()));
  return '<div class="page-head"><div><h2>Меню</h2><p>Блюда, цены, фотографии и наличие</p></div>'+(isManager()?'<button class="primary-button" data-action="new-product">＋ Добавить блюдо</button>':'')+'</div><div class="filters"><input id="product-search" class="field" placeholder="Найти блюдо…" value="'+esc(state.search)+'"></div><section class="panel"><div class="table-wrap"><table><thead><tr><th>Блюдо</th><th>Категория</th><th>Цена</th><th>Наличие</th><th></th></tr></thead><tbody>'+
    list.map(p=>{const u=imageUrl(p.image_storage_path);return '<tr><td><div class="product-mini"><span class="product-thumb">'+(u?'<img src="'+esc(u)+'" alt="">':esc(p.emoji||"🍣"))+'</span><div><span class="table-main">'+esc(p.name)+'</span><div class="table-sub">'+esc(p.weight_label||"")+' · '+esc(p.portion_label||"")+'</div></div></div></td><td>'+esc(categoryName(p.category_id))+'</td><td><span class="table-main">'+money(p.price_minor)+'</span></td><td><span class="status '+(p.is_available?"completed":"cancelled")+'">'+(p.is_available?"Доступно":"Скрыто")+'</span></td><td>'+(isManager()?'<button class="table-action" data-action="edit-product" data-id="'+esc(p.id)+'">Изменить</button>':'—')+'</td></tr>';}).join("")+
    '</tbody></table></div></section>';
}
function categoryName(id){return state.categories.find(c=>c.id===id)?.name||id;}
function categoriesPage(){
  return '<div class="page-head"><div><h2>Категории</h2><p>Разделы каталога клиентского сайта</p></div>'+(isManager()?'<button class="primary-button" data-action="new-category">＋ Добавить категорию</button>':'')+'</div><section class="panel"><div class="table-wrap"><table><thead><tr><th>Название</th><th>ID</th><th>Блюд</th><th>Видимость</th><th></th></tr></thead><tbody>'+
    state.categories.map(c=>'<tr><td><span class="table-main">'+esc(c.name)+'</span></td><td><span class="subtle">'+esc(c.id)+'</span></td><td>'+state.products.filter(p=>p.category_id===c.id).length+'</td><td><span class="status '+(c.is_active?'completed':'cancelled')+'">'+(c.is_active?'Активна':'Скрыта')+'</span></td><td>'+(isManager()?'<button class="table-action" data-action="toggle-category" data-id="'+esc(c.id)+'">'+(c.is_active?'Скрыть':'Показать')+'</button>':'—')+'</td></tr>').join("")+
    '</tbody></table></div></section>';
}
function promotionsPage(){
  return '<div class="page-head"><div><h2>Акции и баннеры</h2><p>Управление промо-блоками на клиентском сайте</p></div>'+(isManager()?'<button class="primary-button" data-action="new-promotion">＋ Новая акция</button>':'')+'</div><section class="panel"><div class="table-wrap"><table><thead><tr><th>Акция</th><th>Категория</th><th>Период</th><th>Статус</th><th></th></tr></thead><tbody>'+
    (state.promotions.length?state.promotions.map(p=>'<tr><td><span class="table-main">'+esc(p.title)+'</span><div class="table-sub">'+esc(p.subtitle)+'</div></td><td>'+esc(p.target_category_id?categoryName(p.target_category_id):"—")+'</td><td>'+(p.starts_at?new Date(p.starts_at).toLocaleDateString("ru-RU"):"Без даты")+' — '+(p.ends_at?new Date(p.ends_at).toLocaleDateString("ru-RU"):"Без даты")+'</td><td><span class="status '+(p.is_active?"completed":"cancelled")+'">'+(p.is_active?"Активна":"Выключена")+'</span></td><td>'+(isManager()?'<button class="table-action" data-action="edit-promotion" data-id="'+esc(p.id)+'">Изменить</button>':'—')+'</td></tr>').join(""):'<tr><td colspan="5"><div class="empty"><b>Акций пока нет</b>Добавьте первое предложение ресторана.</div></td></tr>')+
    '</tbody></table></div></section>';
}
function render(){
  if(!state.user){loginPage();return;}
  const pages={overview:"Обзор",orders:"Заказы",products:"Меню",categories:"Категории",promotions:"Акции"};
  const body=state.page==="overview"?dashboard():state.page==="orders"?ordersPage():state.page==="products"?productsPage():state.page==="categories"?categoriesPage():promotionsPage();
  app.innerHTML='<div class="app-shell"><aside class="sidebar"><div class="brand"><span class="brand-mark">寿</span><span>Sushi_<b>Time</b></span></div><div class="sidebar-label">РАБОЧЕЕ ПРОСТРАНСТВО</div>'+
    '<button class="side-link '+(state.page==="overview"?"active":"")+'" data-page="overview"><span>▦</span>Обзор</button><button class="side-link '+(state.page==="orders"?"active":"")+'" data-page="orders"><span>▤</span>Заказы</button>'+
    '<div class="sidebar-label">КАТАЛОГ</div><button class="side-link '+(state.page==="products"?"active":"")+'" data-page="products"><span>🍣</span>Меню</button><button class="side-link '+(state.page==="categories"?"active":"")+'" data-page="categories"><span>▦</span>Категории</button><button class="side-link '+(state.page==="promotions"?"active":"")+'" data-page="promotions"><span>✦</span>Акции и баннеры</button>'+
    '<div class="sidebar-spacer"></div><div class="user-block"><span class="avatar">'+esc((state.user.email||"A")[0].toUpperCase())+'</span><div><b>Администратор</b><small>'+esc(roleText())+'</small></div></div></aside>'+
    '<main class="main-area"><header class="topbar"><h1>'+esc(pages[state.page])+'</h1><div class="topbar-right"><span class="live-dot">Подключено к базе</span><button class="logout" data-action="logout">Выйти</button></div></header><div class="content">'+body+'</div></main></div>';
  const filter=$("#order-filter");if(filter)filter.value=state.orderFilter;
}
function openModal(title,body){modalRoot.innerHTML='<div class="modal-backdrop" data-action="close-modal"><section class="modal" role="dialog" aria-modal="true"><div class="modal-head"><h2>'+title+'</h2><button class="modal-close" data-action="close-modal">×</button></div><div class="modal-body">'+body+'</div></section></div>';}
function closeModal(){modalRoot.innerHTML="";}
function orderDetail(id){
  const o=state.orders.find(x=>x.id===id);if(!o)return;
  const items=o.order_items||[];
  const itemRows=items.map(i=>'<div class="summary-row"><span>'+esc(i.product_name)+' × '+i.quantity+'</span><b>'+money(i.line_total_minor)+'</b></div>').join("");
  openModal("Заказ #"+esc(id.slice(0,8).toUpperCase()),'<div class="order-detail-grid"><div class="detail-block"><small>Клиент</small><b>'+esc(o.recipient_name)+'<br>'+esc(o.recipient_phone)+'</b></div><div class="detail-block"><small>Получение</small><b>'+(o.fulfillment_method==="pickup"?"Самовывоз":"Доставка")+'<br>'+esc(o.address_line||"")+'</b></div><div class="detail-block"><small>Детали адреса</small><b>Кв. '+esc(o.apartment||"—")+' · Подъезд '+esc(o.entrance||"—")+' · Этаж '+esc(o.floor||"—")+' · Домофон '+esc(o.intercom||"—")+'</b></div><div class="detail-block"><small>Оплата</small><b>'+(o.payment_preference==="cash_on_receipt"?"Наличными при получении":"Картой при получении")+'</b></div></div><h3 style="font:700 14px Manrope;margin:20px 0 10px">Состав заказа</h3>'+itemRows+'<div class="detail-block" style="margin-top:12px"><small>Комментарий ресторану</small><b>'+esc(o.restaurant_comment||"—")+'</b><small style="margin-top:12px">Комментарий курьеру</small><b>'+esc(o.courier_comment||"—")+'</b></div><div class="detail-block" style="margin-top:12px"><small>Сумма блюд / доставка / итог</small><b>'+money(o.items_subtotal_minor)+' / '+(o.delivery_fee_minor==null?"уточняется":money(o.delivery_fee_minor))+' / '+(o.total_minor==null?"не рассчитан":money(o.total_minor))+'</b></div><label class="label">Статус заказа</label><select class="select-field" id="detail-status">'+statuses.map(s=>'<option value="'+s+'" '+(o.status===s?"selected":"")+'>'+statusText[s]+'</option>').join("")+'</select><button class="primary-button" style="width:100%;margin-top:14px" data-action="save-order-status" data-id="'+esc(id)+'">Сохранить статус</button>');
}
function productForm(p){
  const editing=!!p;
  const id=p?.id||("item-"+Date.now());
  openModal(editing?"Редактировать блюдо":"Новое блюдо",'<form id="product-form" data-id="'+esc(id)+'"><div class="form-grid"><div class="form-field full"><label>Название</label><input class="field" name="name" required maxlength="100" value="'+esc(p?.name||"")+'"></div><div class="form-field full"><label>Описание и состав</label><textarea class="textarea" name="description">'+esc(p?.description||"")+'</textarea></div><div class="form-field"><label>Категория</label><select class="select-field" name="category_id" required>'+state.categories.map(c=>'<option value="'+esc(c.id)+'" '+(p?.category_id===c.id?"selected":"")+'>'+esc(c.name)+'</option>').join("")+'</select></div><div class="form-field"><label>Цена, ₽</label><input class="field" name="price" type="number" min="1" step="1" required value="'+(p?Number(p.price_minor)/100:"")+'"></div><div class="form-field"><label>Вес</label><input class="field" name="weight_label" value="'+esc(p?.weight_label||"")+'"></div><div class="form-field"><label>Порция / количество</label><input class="field" name="portion_label" value="'+esc(p?.portion_label||"")+'"></div><div class="form-field"><label>Эмодзи (если нет фото)</label><input class="field" name="emoji" value="'+esc(p?.emoji||"🍣")+'"></div><div class="form-field"><label>Фотография блюда</label><input class="field" name="image" type="file" accept="image/jpeg,image/png,image/webp"></div><div class="form-field full"><label class="check-row"><input name="is_available" type="checkbox" '+(p?.is_available!==false?"checked":"")+'> Показывать блюдо клиентам и принимать заказ</label></div></div><div class="notice">Фотографии сохраняются в защищённый от записи для клиентов bucket sushi-product-images. Максимальный размер — 5 МБ.</div><button class="primary-button" style="width:100%;margin-top:14px" type="submit">Сохранить блюдо</button></form>');
  $("#product-form").addEventListener("submit",e=>saveProduct(e,p,id));
}
async function saveProduct(event,old,id){
  event.preventDefault();
  const form=event.currentTarget,fd=new FormData(form),name=String(fd.get("name")||"").trim(),price=Number(fd.get("price"));
  if(name.length<2||!Number.isFinite(price)||price<=0)return toast("Проверьте название и цену");
  const row={id,name,description:String(fd.get("description")||""),category_id:String(fd.get("category_id")),price_minor:Math.round(price*100),currency:"RUB",weight_label:String(fd.get("weight_label")||""),portion_label:String(fd.get("portion_label")||""),emoji:String(fd.get("emoji")||""),sort_order:old?.sort_order||0,is_available:fd.get("is_available")==="on"};
  const file=fd.get("image");
  if(file&&file.size){
    if(file.size>5*1024*1024)return toast("Фото должно быть меньше 5 МБ");
    const safeName=file.name.replace(/[^a-zA-Z0-9._-]/g,"_");
    const path="products/"+id+"/"+crypto.randomUUID()+"-"+safeName;
    const {error:uploadError}=await supabase.storage.from(STORAGE_BUCKET).upload(path,file,{upsert:false,contentType:file.type});
    if(uploadError)return toast("Не удалось загрузить фото: "+uploadError.message);
    row.image_storage_path=path;
  } else if(old?.image_storage_path) row.image_storage_path=old.image_storage_path;
  const {error}=await supabase.from("products").upsert(row);
  if(error)return toast("Не удалось сохранить блюдо: "+error.message);
  closeModal();await loadAll();render();toast("Блюдо сохранено");
}
async function deleteProduct(id){
  const p=state.products.find(x=>x.id===id);if(!p)return;
  if(!confirm("Скрыть и удалить блюдо «"+p.name+"»? Заказы сохраняют свой снимок названия и цены."))return;
  const {error}=await supabase.from("products").delete().eq("id",id);
  if(error)return toast("Не удалось удалить блюдо: "+error.message);
  await loadAll();render();toast("Блюдо удалено");
}
function promotionForm(p){
  const id=p?.id||("promo-"+Date.now());
  openModal(p?"Изменить акцию":"Новая акция",'<form id="promotion-form" data-id="'+esc(id)+'"><div class="form-grid"><div class="form-field full"><label>Заголовок</label><input class="field" name="title" maxlength="100" required value="'+esc(p?.title||"")+'"></div><div class="form-field full"><label>Подзаголовок</label><textarea class="textarea" name="subtitle">'+esc(p?.subtitle||"")+'</textarea></div><div class="form-field"><label>Категория перехода</label><select class="select-field" name="target_category_id"><option value="">Не выбрана</option>'+state.categories.map(c=>'<option value="'+esc(c.id)+'" '+(p?.target_category_id===c.id?"selected":"")+'>'+esc(c.name)+'</option>').join("")+'</select></div><div class="form-field"><label>Баннер, изображение</label><input class="field" name="image" type="file" accept="image/jpeg,image/png,image/webp"></div><div class="form-field"><label>Начало показа</label><input class="field" name="starts_at" type="datetime-local" value="'+(p?.starts_at?new Date(p.starts_at).toISOString().slice(0,16):"")+'"></div><div class="form-field"><label>Конец показа</label><input class="field" name="ends_at" type="datetime-local" value="'+(p?.ends_at?new Date(p.ends_at).toISOString().slice(0,16):"")+'"></div><div class="form-field full"><label class="check-row"><input type="checkbox" name="is_active" '+(p?.is_active?"checked":"")+'> Активна на клиентском сайте</label></div></div><button class="primary-button" style="width:100%;margin-top:14px" type="submit">Сохранить акцию</button></form>');
  $("#promotion-form").addEventListener("submit",e=>savePromotion(e,p,id));
}
async function savePromotion(event,old,id){
  event.preventDefault();const fd=new FormData(event.currentTarget);
  const title=String(fd.get("title")||"").trim();if(title.length<2)return toast("Укажите заголовок акции");
  const starts=fd.get("starts_at")?new Date(String(fd.get("starts_at"))).toISOString():null;
  const ends=fd.get("ends_at")?new Date(String(fd.get("ends_at"))).toISOString():null;
  if(starts&&ends&&Date.parse(ends)<=Date.parse(starts))return toast("Дата окончания должна быть позже начала");
  const row={id,title,subtitle:String(fd.get("subtitle")||""),target_category_id:String(fd.get("target_category_id")||"")||null,starts_at:starts,ends_at:ends,sort_order:old?.sort_order||0,is_active:fd.get("is_active")==="on"};
  const file=fd.get("image");
  if(file&&file.size){
    if(file.size>5*1024*1024)return toast("Изображение должно быть меньше 5 МБ");
    const path="promotions/"+id+"/"+crypto.randomUUID()+"-"+file.name.replace(/[^a-zA-Z0-9._-]/g,"_");
    const {error}=await supabase.storage.from(STORAGE_BUCKET).upload(path,file,{upsert:false,contentType:file.type});
    if(error)return toast("Ошибка загрузки баннера: "+error.message);
    row.image_storage_path=path;
  } else if(old?.image_storage_path)row.image_storage_path=old.image_storage_path;
  const {error}=await supabase.from("promotions").upsert(row);
  if(error)return toast("Не удалось сохранить акцию: "+error.message);
  closeModal();await loadAll();render();toast("Акция сохранена");
}
function categoryForm(){
  openModal("Новая категория",'<form id="category-form"><div class="form-field"><label>Название категории</label><input class="field" name="name" required maxlength="60" placeholder="Например, Салаты"></div><button class="primary-button" type="submit" style="width:100%;margin-top:14px">Создать категорию</button></form>');
  $("#category-form").addEventListener("submit",async(e)=>{
    e.preventDefault();const name=String(new FormData(e.currentTarget).get("name")||"").trim();
    if(name.length<2)return toast("Название слишком короткое");
    const id="category-"+Date.now();
    const nextOrder=Math.max(0,...state.categories.map(c=>Number(c.sort_order)||0))+1;
    const {error}=await supabase.from("categories").insert({id,name,sort_order:nextOrder,is_active:true});
    if(error)return toast("Не удалось создать категорию: "+error.message);
    closeModal();await loadAll();render();toast("Категория создана");
  });
}
async function toggleCategory(id){
  const c=state.categories.find(x=>x.id===id);if(!c)return;
  const {error}=await supabase.from("categories").update({is_active:!c.is_active}).eq("id",id);
  if(error)return toast("Не удалось изменить категорию: "+error.message);
  await loadAll();render();toast(c.is_active?"Категория скрыта":"Категория включена");
}
async function updateOrderStatus(id,status){
  if(!statuses.includes(status))return toast("Неизвестный статус");
  const {error}=await supabase.from("orders").update({status}).eq("id",id);
  if(error)return toast("Не удалось изменить статус: "+error.message);
  await loadAll();render();closeModal();toast("Статус заказа обновлён");
}
async function logout(){await supabase.auth.signOut();state.user=null;state.role=null;loginPage();}
async function refresh(){await loadAll();render();toast("Данные обновлены");}
document.addEventListener("click",async(event)=>{
  const page=event.target.closest("[data-page]");
  if(page){state.page=page.dataset.page;state.search="";render();return;}
  const b=event.target.closest("[data-action]");if(!b)return;
  const action=b.dataset.action,id=b.dataset.id;
  if(action==="logout")await logout();
  else if(action==="refresh")await refresh();
  else if(action==="order-detail")orderDetail(id);
  else if(action==="save-order-status")await updateOrderStatus(id,$("#detail-status").value);
  else if(action==="new-product")productForm(null);
  else if(action==="new-category")categoryForm();
  else if(action==="toggle-category")await toggleCategory(id);
  else if(action==="edit-product")productForm(state.products.find(p=>p.id===id));
  else if(action==="delete-product")await deleteProduct(id);
  else if(action==="new-promotion")promotionForm(null);
  else if(action==="edit-promotion")promotionForm(state.promotions.find(p=>p.id===id));
  else if(action==="close-modal"&&(event.target===b||b.classList.contains("modal-close")))closeModal();
});
document.addEventListener("change",event=>{
  if(event.target.id==="order-filter"){state.orderFilter=event.target.value;render();}
});
document.addEventListener("input",event=>{
  if(event.target.id==="order-search"){state.search=event.target.value;const pos=event.target.selectionStart;render();const i=$("#order-search");if(i){i.focus();i.setSelectionRange(pos,pos);}}
  if(event.target.id==="product-search"){state.search=event.target.value;const pos=event.target.selectionStart;render();const i=$("#product-search");if(i){i.focus();i.setSelectionRange(pos,pos);}}
});
async function start(){
  if(!SUPABASE_URL||!SUPABASE_PUBLISHABLE_KEY){loginPage("Не настроены параметры подключения к Supabase.");return;}
  const ok=await validateAdmin();
  if(!ok){loginPage();return;}
  await loadAll();render();
  supabase.channel("admin-order-updates").on("postgres_changes",{event:"*",schema:"public",table:"orders"},async()=>{await loadAll();if(state.page==="overview"||state.page==="orders")render();}).subscribe();
  // Polling guarantees that new orders appear even before project Realtime settings are enabled.
  window.setInterval(async()=>{if(state.user){await loadAll();if(state.page==="overview"||state.page==="orders")render();}},20000);
}
start();

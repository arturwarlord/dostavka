package com.sushitime.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import com.sushitime.app.ui.theme.ManropeFamily
import com.sushitime.app.ui.theme.SushiTypography
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sushitime.app.data.AuthValidation
import com.sushitime.app.data.Food
import com.sushitime.app.data.MenuRepository
import com.sushitime.app.data.MenuSortOrder
import com.sushitime.app.data.FulfillmentMethod
import com.sushitime.app.data.OrderDraft
import com.sushitime.app.data.OrderDraftValidation
import com.sushitime.app.data.PaymentPreference
import com.sushitime.app.data.remote.CatalogRepository
import com.sushitime.app.data.remote.SupabaseClientProvider
import android.util.Log
import kotlinx.coroutines.CancellationException

private val Background = Color(0xFF0D0D0F)
private val SurfaceColor = Color(0xFF1B1B1F)
private val Elevated = Color(0xFF2A2A2E)
private val Accent = Color(0xFFFF6A2A)
private val AccentPressed = Color(0xFFE9571C)
private val TextPrimary = Color(0xFFF5F5F5)
private val TextSecondary = Color(0xFFB9B9BE)
private val TextMuted = Color(0xFF85858D)
private val Stroke = Color(0xFF3B3B40)
private val Success = Color(0xFF22C55E)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(13, 13, 15)
        window.navigationBarColor = android.graphics.Color.rgb(13, 13, 15)
        window.decorView.systemUiVisibility = 0
        setContent { SushiTimeApp() }
    }
}

private enum class AppTab(val label: String, val icon: ImageVector) {
    Home("Главная", Icons.Filled.Home),
    Menu("Меню", Icons.Filled.GridView),
    Cart("Корзина", Icons.Filled.ShoppingCart),
    Orders("Заказы", Icons.Filled.ReceiptLong),
    Profile("Профиль", Icons.Filled.Person)
}

@Composable
private fun SushiTimeApp() {
    var selectedTab by remember { mutableStateOf(AppTab.Home) }
    var selectedProduct by remember { mutableStateOf<Food?>(null) }
    var showCheckout by remember { mutableStateOf(false) }
    var showFavorites by remember { mutableStateOf(false) }
    var showAuthFlow by remember { mutableStateOf(false) }
    var showProfileEditor by remember { mutableStateOf(false) }
    var selectedCategory by remember { mutableStateOf("Все") }
    var menuProducts by remember { mutableStateOf(MenuRepository.products) }
    var menuCategories by remember { mutableStateOf(MenuRepository.categories) }
    var catalogFromServer by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (SupabaseClientProvider.isConfigured) {
            try {
                val catalog = CatalogRepository(SupabaseClientProvider.client).loadCatalog()
                if (catalog.products.isNotEmpty()) {
                    menuProducts = catalog.products
                    menuCategories = catalog.categories
                    catalogFromServer = true
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Log.w(
                    "SushiTimeCatalog",
                    "Remote catalog unavailable; keeping bundled catalog.",
                    error
                )
            }
        }
    }

    val context = LocalContext.current
    val preferences = remember(context) {
        context.getSharedPreferences("sushi_time_local_v1", android.content.Context.MODE_PRIVATE)
    }
    var demoProfileActive by remember {
        mutableStateOf(preferences.getBoolean("demo_profile_active", false))
    }
    var profileName by remember {
        mutableStateOf(preferences.getString("demo_profile_name", "").orEmpty())
    }
    var sessionPhone by remember { mutableStateOf("") }
    var orderDraft by remember {
        mutableStateOf(
            OrderDraft(
                orderComment = preferences.getString("order_comment", "").orEmpty()
            )
        )
    }
    val onOrderDraftChange: (OrderDraft) -> Unit = { updated ->
        orderDraft = updated
        preferences.edit().putString("order_comment", updated.orderComment).apply()
    }

    val cart = remember {
        mutableStateMapOf<String, Int>().apply {
            preferences.getString("cart_items", "").orEmpty()
                .split(";")
                .filter { it.isNotBlank() }
                .forEach { entry ->
                    val parts = entry.split("=")
                    val quantity = parts.getOrNull(1)?.toIntOrNull() ?: 0
                    if (parts.size == 2 && quantity > 0) put(parts[0], quantity)
                }
        }
    }
    val favorites = remember {
        mutableStateListOf<String>().apply {
            addAll(preferences.getString("favorite_items", "").orEmpty()
                .split(",")
                .filter { it.isNotBlank() })
        }
    }

    LaunchedEffect(cart.toMap()) {
        val serialized = cart.entries.joinToString(";") { "${it.key}=${it.value}" }
        preferences.edit().putString("cart_items", serialized).apply()
    }
    LaunchedEffect(favorites.toList()) {
        preferences.edit().putString("favorite_items", favorites.joinToString(",")).apply()
    }

    val cartCount = cart.values.sum()
    val cartItems = menuProducts.mapNotNull { food ->
        val quantity = cart[food.id] ?: 0
        if (quantity > 0) food to quantity else null
    }
    val cartTotal = cartItems.sumOf { it.first.price * it.second }

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Accent,
            onPrimary = Background,
            background = Background,
            surface = SurfaceColor,
            onSurface = TextPrimary,
            secondary = Accent,
            onBackground = TextPrimary
        ),
        typography = SushiTypography
    ) {
        Scaffold(
            containerColor = Background,
            contentWindowInsets = WindowInsets(0.dp),
            bottomBar = {
                if (selectedProduct == null && !showCheckout && !showFavorites &&
                    !showAuthFlow && !showProfileEditor
                ) {
                    BottomNavigation(
                        selected = selectedTab,
                        cartCount = cartCount,
                        onSelect = {
                            selectedTab = it
                            selectedProduct = null
                        }
                    )
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .background(Background)
            ) {
                when {
                    selectedProduct != null -> ProductDetailsScreen(
                        food = selectedProduct!!,
                        quantity = cart[selectedProduct!!.id] ?: 0,
                        isFavorite = favorites.contains(selectedProduct!!.id),
                        onBack = { selectedProduct = null },
                        onFavorite = {
                            val id = selectedProduct!!.id
                            if (favorites.contains(id)) favorites.remove(id) else favorites.add(id)
                        },
                        onAdd = {
                            val id = selectedProduct!!.id
                            cart[id] = (cart[id] ?: 0) + 1
                        },
                        onRemove = {
                            val id = selectedProduct!!.id
                            val count = cart[id] ?: 0
                            if (count <= 1) cart.remove(id) else cart[id] = count - 1
                        }
                    )
                    showFavorites -> FavoritesScreen(
                        products = menuProducts,
                        favorites = favorites,
                        cart = cart,
                        onBack = { showFavorites = false },
                        onBrowseMenu = {
                            showFavorites = false
                            selectedTab = AppTab.Menu
                            selectedCategory = "Все"
                        },
                        onProduct = { selectedProduct = it },
                        onFavorite = { food ->
                            if (favorites.contains(food.id)) favorites.remove(food.id)
                            else favorites.add(food.id)
                        },
                        onAdd = { food -> cart[food.id] = (cart[food.id] ?: 0) + 1 },
                        onRemove = { food ->
                            val count = cart[food.id] ?: 0
                            if (count <= 1) cart.remove(food.id) else cart[food.id] = count - 1
                        }
                    )
                    showAuthFlow -> AuthFlowScreen(
                        onBack = { showAuthFlow = false },
                        onComplete = { name, phone ->
                            profileName = name.trim()
                            sessionPhone = phone
                            demoProfileActive = true
                            preferences.edit()
                                .putBoolean("demo_profile_active", true)
                                .putString("demo_profile_name", profileName)
                                .apply()
                            showAuthFlow = false
                            selectedTab = AppTab.Profile
                        }
                    )
                    showProfileEditor -> ProfileEditScreen(
                        initialName = profileName,
                        sessionPhone = sessionPhone,
                        onBack = { showProfileEditor = false },
                        onSave = { name ->
                            profileName = name.trim()
                            preferences.edit().putString("demo_profile_name", profileName).apply()
                            showProfileEditor = false
                        },
                        onSignOut = {
                            demoProfileActive = false
                            profileName = ""
                            sessionPhone = ""
                            preferences.edit()
                                .putBoolean("demo_profile_active", false)
                                .remove("demo_profile_name")
                                .apply()
                            showProfileEditor = false
                        }
                    )
                    showCheckout -> CheckoutScreen(
                        items = cartItems,
                        total = cartTotal,
                        draft = orderDraft,
                        onDraftChange = onOrderDraftChange,
                        onBack = { showCheckout = false }
                    )
                    selectedTab == AppTab.Home -> HomeScreen(
                        products = menuProducts,
                        catalogFromServer = catalogFromServer,
                        cartCount = cartCount,
                        cart = cart,
                        favorites = favorites,
                        onFavorite = { food ->
                            if (favorites.contains(food.id)) favorites.remove(food.id)
                            else favorites.add(food.id)
                        },
                        onCategory = {
                            selectedCategory = it
                            selectedTab = AppTab.Menu
                        },
                        onProduct = { selectedProduct = it },
                        onAdd = { food -> cart[food.id] = (cart[food.id] ?: 0) + 1 },
                        onRemove = { food ->
                            val count = cart[food.id] ?: 0
                            if (count <= 1) cart.remove(food.id) else cart[food.id] = count - 1
                        },
                        onNotifications = { selectedTab = AppTab.Orders }
                    )
                    selectedTab == AppTab.Menu -> MenuScreen(
                        products = menuProducts,
                        categories = menuCategories,
                        initialCategory = selectedCategory,
                        favorites = favorites,
                        cart = cart,
                        onCategory = { selectedCategory = it },
                        onProduct = { selectedProduct = it },
                        onFavorite = { food ->
                            if (favorites.contains(food.id)) favorites.remove(food.id)
                            else favorites.add(food.id)
                        },
                        onAdd = { food -> cart[food.id] = (cart[food.id] ?: 0) + 1 },
                        onRemove = { food ->
                            val count = cart[food.id] ?: 0
                            if (count <= 1) cart.remove(food.id) else cart[food.id] = count - 1
                        }
                    )
                    selectedTab == AppTab.Cart -> CartScreen(
                        items = cartItems,
                        total = cartTotal,
                        draft = orderDraft,
                        onDraftChange = onOrderDraftChange,
                        onBackToMenu = { selectedTab = AppTab.Menu },
                        onCheckout = {
                            orderDraft = orderDraft.copy(
                                customerName = orderDraft.customerName.ifBlank { profileName },
                                phone = orderDraft.phone.ifBlank { sessionPhone }
                            )
                            showCheckout = true
                        },
                        onAdd = { food -> cart[food.id] = (cart[food.id] ?: 0) + 1 },
                        onRemove = { food ->
                            val count = cart[food.id] ?: 0
                            if (count <= 1) cart.remove(food.id) else cart[food.id] = count - 1
                        },
                        onDelete = { food -> cart.remove(food.id) },
                        onClear = {
                            cart.clear()
                            orderDraft = OrderDraft()
                            preferences.edit().remove("order_comment").apply()
                        }
                    )
                    selectedTab == AppTab.Orders -> OrdersScreen()
                    selectedTab == AppTab.Profile -> ProfileScreen(
                        favoriteCount = favorites.size,
                        demoProfileActive = demoProfileActive,
                        profileName = profileName,
                        onSignIn = { showAuthFlow = true },
                        onEditProfile = { showProfileEditor = true },
                        onFavorites = { showFavorites = true },
                        onOrders = { selectedTab = AppTab.Orders }
                    )
                }
            }
        }
    }
}

@Composable
private fun BottomNavigation(
    selected: AppTab,
    cartCount: Int,
    onSelect: (AppTab) -> Unit
) {
    Surface(color = SurfaceColor, tonalElevation = 0.dp) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .height(68.dp)
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppTab.entries.forEach { tab ->
                val active = tab == selected
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSelect(tab) }
                        .padding(vertical = 7.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Box {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.label,
                            tint = if (active) Accent else TextMuted,
                            modifier = Modifier.size(22.dp)
                        )
                        if (tab == AppTab.Cart && cartCount > 0) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .size(15.dp)
                                    .clip(CircleShape)
                                    .background(Accent),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (cartCount > 9) "9+" else cartCount.toString(),
                                    color = Background,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    Text(
                        text = tab.label,
                        color = if (active) Accent else TextMuted,
                        fontSize = 10.sp,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal
                    )
                }
            }
        }
    }
}

@Composable
private fun BrandHeader(onNotifications: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(
                    Brush.linearGradient(listOf(Color(0xFF4A2517), Color(0xFF171719)))
                ),
            contentAlignment = Alignment.Center
        ) {
            Text("🍣", fontSize = 22.sp)
        }
        Spacer(Modifier.width(9.dp))
        Text("Sushi_", color = TextPrimary, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, fontFamily = ManropeFamily)
        Text("Time", color = Accent, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, fontFamily = ManropeFamily)
        Spacer(Modifier.weight(1f))
        IconButton(onClick = onNotifications) {
            Icon(Icons.Filled.NotificationsNone, contentDescription = "Уведомления", tint = TextPrimary)
        }
    }
}

@Composable
private fun HomeScreen(
    products: List<Food>,
    catalogFromServer: Boolean,
    cartCount: Int,
    cart: Map<String, Int>,
    favorites: List<String>,
    onFavorite: (Food) -> Unit,
    onCategory: (String) -> Unit,
    onProduct: (Food) -> Unit,
    onAdd: (Food) -> Unit,
    onRemove: (Food) -> Unit,
    onNotifications: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item { BrandHeader(onNotifications) }
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(SurfaceColor)
                    .clickable { onCategory("Все") }
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.LocationOn, contentDescription = null, tint = Accent)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("Доставка по адресу", color = TextMuted, fontSize = 11.sp)
                    Text("Выберите адрес доставки", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                }
                Icon(Icons.Filled.KeyboardArrowRight, contentDescription = null, tint = TextSecondary)
            }
        }
        item {
            HomePromoSlider(
                modifier = Modifier,
                onCategory = onCategory
            )
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionTitle("Категории", action = "Все", onAction = { onCategory("Все") })
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    val categoryItems = listOf(
                        "Роллы" to "🍣", "Суши" to "🍙", "Пицца" to "🍕",
                        "Вок" to "🍜", "Сеты" to "🍱", "Напитки" to "🥤"
                    )
                    items(categoryItems) { item ->
                        CategoryTile(item.first, item.second) { onCategory(item.first) }
                    }
                }
            }
        }
        item {
            SectionTitle("Популярное", action = "Все блюда", onAction = { onCategory("Все") }, modifier = Modifier.padding(horizontal = 16.dp))
        }
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(products.take(4), key = { it.id }) { food ->
                    CompactProductCard(
                        food = food,
                        isFavorite = favorites.contains(food.id),
                        quantity = cart[food.id] ?: 0,
                        onOpen = { onProduct(food) },
                        onFavorite = { onFavorite(food) },
                        onAdd = { onAdd(food) },
                        onRemove = { onRemove(food) }
                    )
                }
            }
        }
        item {
            Surface(
                modifier = Modifier.padding(horizontal = 16.dp),
                color = SurfaceColor,
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Info, contentDescription = null, tint = Accent)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        if (catalogFromServer) {
                            "Каталог загружен из Supabase. Демо-цены ещё требуют подтверждения."
                        } else {
                            "Демо-меню: цены и состав блюд пока условные."
                        },
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

private data class HomePromoSlide(
    val eyebrow: String,
    val title: String,
    val subtitle: String,
    val action: String,
    val category: String,
    val imageRes: Int
)

private val homePromoSlides = listOf(
    HomePromoSlide(
        eyebrow = "ХИТЫ ВЕЧЕРА",
        title = "Сеты для хорошего вечера",
        subtitle = "Любимые сочетания в одном заказе",
        action = "Смотреть сеты",
        category = "Сеты",
        imageRes = R.drawable.banner_sets_evening
    ),
    HomePromoSlide(
        eyebrow = "ИЗ ПЕЧИ",
        title = "Запечённые роллы",
        subtitle = "Румяные и насыщенные по вкусу",
        action = "Смотреть роллы",
        category = "Роллы",
        imageRes = R.drawable.food_baked_roll
    ),
    HomePromoSlide(
        eyebrow = "ДЛЯ КОМПАНИИ",
        title = "Пицца, которой хочется делиться",
        subtitle = "Добавь любимое к заказу",
        action = "Выбрать пиццу",
        category = "Пицца",
        imageRes = R.drawable.food_pepperoni
    ),
    HomePromoSlide(
        eyebrow = "ГОРЯЧЕЕ МЕНЮ",
        title = "Вок для вкусного перерыва",
        subtitle = "Горячее блюдо с ярким вкусом",
        action = "Смотреть вок",
        category = "Вок",
        imageRes = R.drawable.food_chicken_wok
    )
)

@Composable
private fun HomePromoSlider(
    modifier: Modifier = Modifier,
    onCategory: (String) -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { homePromoSlides.size })

    LaunchedEffect(pagerState) {
        while (true) {
            delay(5_000L)
            if (!pagerState.isScrollInProgress) {
                val nextPage = (pagerState.currentPage + 1) % homePromoSlides.size
                pagerState.animateScrollToPage(
                    page = nextPage,
                    animationSpec = tween(
                        durationMillis = 760,
                        easing = FastOutSlowInEasing
                    )
                )
            }
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .height(150.dp),
            pageSpacing = 10.dp
        ) { page ->
            val slide = homePromoSlides[page]
            val pageOffset = kotlin.math.abs(
                (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
            ).coerceIn(0f, 1f)
            val pageProgress = 1f - pageOffset
            HomePromoSlideCard(
                slide = slide,
                modifier = Modifier.graphicsLayer {
                    alpha = pageProgress
                    val scale = 0.965f + (0.035f * pageProgress)
                    scaleX = scale
                    scaleY = scale
                },
                onClick = { onCategory(slide.category) }
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            homePromoSlides.indices.forEach { index ->
                val selected = pagerState.currentPage == index
                Box(
                    modifier = Modifier
                        .padding(horizontal = 3.dp)
                        .size(width = if (selected) 16.dp else 5.dp, height = 5.dp)
                        .clip(CircleShape)
                        .background(if (selected) Accent else Color(0xFF68686E))
                )
            }
        }
    }
}

@Composable
private fun HomePromoSlideCard(
    slide: HomePromoSlide,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF352019), Color(0xFF171719), Color(0xFF111113))
                )
            )
    ) {
        Image(
            painter = painterResource(slide.imageRes),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colorStops = arrayOf(
                            0.0f to Color(0xF20D0D0F),
                            0.43f to Color(0xD90D0D0F),
                            0.72f to Color(0x660D0D0F),
                            1.0f to Color.Transparent
                        )
                    )
                )
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0x22000000), Color.Transparent, Color(0x33000000))
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxWidth(0.72f)
                .align(Alignment.CenterStart)
                .padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                slide.eyebrow,
                color = Accent,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.1.sp,
                maxLines = 1
            )
            Text(
                slide.title,
                color = TextPrimary,
                fontSize = 18.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                slide.subtitle,
                color = Color(0xFFD0CDD0),
                fontSize = 10.sp,
                lineHeight = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Surface(
                color = Accent,
                shape = RoundedCornerShape(10.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        slide.action,
                        color = Background,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    Icon(
                        Icons.Filled.ArrowForward,
                        contentDescription = null,
                        tint = Background,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(
    title: String,
    action: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = if (modifier == Modifier) 16.dp else 0.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.weight(1f))
        if (action != null && onAction != null) {
            Text(
                action + "  ›",
                color = Accent,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clickable(onClick = onAction).padding(4.dp)
            )
        }
    }
}

@Composable
private fun CategoryTile(label: String, emoji: String, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .width(72.dp)
            .clip(RoundedCornerShape(15.dp))
            .background(SurfaceColor)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(emoji, fontSize = 28.sp)
        Text(label, color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun FoodArtwork(food: Food, modifier: Modifier = Modifier, large: Boolean = false) {
    val imageRes = when (food.id) {
        "philadelphia" -> R.drawable.food_philadelphia
        "dragon" -> R.drawable.food_dragon
        "california" -> R.drawable.food_california
        "baked" -> R.drawable.food_baked_roll
        "pepperoni" -> R.drawable.food_pepperoni
        "wok" -> R.drawable.food_chicken_wok
        else -> 0
    }

    if (imageRes != 0) {
        Image(
            painter = painterResource(imageRes),
            contentDescription = food.name,
            contentScale = ContentScale.Crop,
            modifier = modifier.clip(RoundedCornerShape(14.dp))
        )
    } else {
        Box(
            modifier = modifier
                .clip(RoundedCornerShape(14.dp))
                .background(
                    Brush.linearGradient(
                        listOf(
                            Color(0xFF6B3521),
                            Color(0xFF2B201D),
                            Color(0xFF171719)
                        )
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(if (large) 105.dp else 64.dp)
                    .clip(CircleShape)
                    .background(Brush.radialGradient(listOf(Color(0x66FF8C45), Color.Transparent)))
            )
            Text(food.emoji, fontSize = if (large) 62.sp else 37.sp)
        }
    }
}

@Composable
private fun CompactProductCard(
    food: Food,
    isFavorite: Boolean,
    quantity: Int,
    onOpen: () -> Unit,
    onFavorite: () -> Unit,
    onAdd: () -> Unit,
    onRemove: () -> Unit
) {
    Surface(
        modifier = Modifier.width(176.dp).clickable(onClick = onOpen),
        color = SurfaceColor,
        shape = RoundedCornerShape(17.dp)
    ) {
        Column {
            Box {
                FoodArtwork(food, Modifier.fillMaxWidth().height(112.dp), large = true)
                IconButton(
                    onClick = onFavorite,
                    modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).size(34.dp)
                ) {
                    Icon(
                        if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = if (isFavorite) "Убрать из избранного" else "В избранное",
                        tint = if (isFavorite) Accent else TextPrimary,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
            Column(Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(food.name, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(food.description, color = TextMuted, fontSize = 11.sp, maxLines = 2, minLines = 2, overflow = TextOverflow.Ellipsis)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(food.price.toString() + " ₽", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.weight(1f))
                    if (quantity > 0) {
                        CompactQuantityControl(
                            quantity = quantity,
                            onMinus = onRemove,
                            onPlus = onAdd
                        )
                    } else {
                        AddButton(onAdd)
                    }
                }
            }
        }
    }
}

@Composable
private fun AddButton(onClick: () -> Unit) {
    Surface(
        modifier = Modifier.size(34.dp).clickable(onClick = onClick),
        color = Accent,
        shape = RoundedCornerShape(11.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(Icons.Filled.Add, contentDescription = "Добавить", tint = Background, modifier = Modifier.size(21.dp))
        }
    }
}

@Composable
private fun CompactQuantityControl(
    quantity: Int,
    onMinus: () -> Unit,
    onPlus: () -> Unit
) {
    Surface(color = Elevated, shape = RoundedCornerShape(11.dp)) {
        Row(
            modifier = Modifier.height(34.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(32.dp).clip(RoundedCornerShape(8.dp)).clickable(onClick = onMinus),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.Remove,
                    contentDescription = "Уменьшить количество",
                    tint = TextPrimary,
                    modifier = Modifier.size(15.dp)
                )
            }
            Text(
                text = quantity.toString(),
                color = TextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.widthIn(min = 18.dp)
            )
            Box(
                modifier = Modifier.size(32.dp).clip(RoundedCornerShape(8.dp)).clickable(onClick = onPlus),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.Add,
                    contentDescription = "Увеличить количество",
                    tint = Accent,
                    modifier = Modifier.size(17.dp)
                )
            }
        }
    }
}

@Composable
private fun CategoryPill(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.clip(CircleShape).clickable(onClick = onClick),
        shape = CircleShape,
        color = if (selected) Accent else Elevated
    ) {
        Text(
            label,
            color = if (selected) Background else TextSecondary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 15.dp, vertical = 9.dp)
        )
    }
}

@Composable
private fun MenuScreen(
    products: List<Food>,
    categories: List<String>,
    initialCategory: String,
    favorites: List<String>,
    cart: Map<String, Int>,
    onCategory: (String) -> Unit,
    onProduct: (Food) -> Unit,
    onFavorite: (Food) -> Unit,
    onAdd: (Food) -> Unit,
    onRemove: (Food) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var category by remember(initialCategory) { mutableStateOf(initialCategory) }
    var sortOrder by remember { mutableStateOf(MenuSortOrder.POPULAR) }
    var showSortDialog by remember { mutableStateOf(false) }

    val filteredProducts = products.filter { food ->
        val matchesCategory = category == "Все" || food.category == category
        val matchesQuery = food.name.contains(query, ignoreCase = true) ||
            food.description.contains(query, ignoreCase = true)
        matchesCategory && matchesQuery
    }
    val visibleProducts = MenuRepository.sortProducts(filteredProducts, sortOrder)

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Меню", color = TextPrimary, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                Text("Выбери то, что хочется сегодня", color = TextMuted, fontSize = 11.sp)
            }
            Spacer(Modifier.weight(1f))
            IconButton(onClick = { showSortDialog = true }) {
                Icon(Icons.Filled.Tune, contentDescription = "Фильтры и сортировка", tint = Accent)
            }
        }
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            singleLine = true,
            placeholder = { Text("Поиск блюд", color = TextMuted, fontSize = 13.sp) },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = TextMuted) },
            trailingIcon = {
                if (query.isNotBlank()) {
                    IconButton(onClick = { query = "" }) {
                        Icon(Icons.Filled.Close, contentDescription = "Очистить поиск", tint = TextSecondary)
                    }
                }
            },
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Accent,
                unfocusedBorderColor = Stroke,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
                focusedContainerColor = SurfaceColor,
                unfocusedContainerColor = SurfaceColor,
                cursorColor = Accent
            )
        )
        Spacer(Modifier.height(13.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(categories) { item ->
                CategoryPill(item, item == category) {
                    category = item
                    onCategory(item)
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                if (category == "Все") "Все блюда" else category,
                color = TextPrimary,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                visibleProducts.size.toString() + " позиций",
                color = TextMuted,
                fontSize = 11.sp
            )
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            items(visibleProducts, key = { it.id }) { food ->
                ProductRow(
                    food = food,
                    isFavorite = favorites.contains(food.id),
                    quantity = cart[food.id] ?: 0,
                    onOpen = { onProduct(food) },
                    onFavorite = { onFavorite(food) },
                    onAdd = { onAdd(food) },
                    onRemove = { onRemove(food) }
                )
            }
            if (visibleProducts.isEmpty()) {
                item {
                    EmptyState(
                        title = "Ничего не найдено",
                        subtitle = "Попробуйте изменить запрос или выбрать другую категорию.",
                        icon = Icons.Filled.Search
                    )
                }
            }
        }
    }

    if (showSortDialog) {
        AlertDialog(
            onDismissRequest = { showSortDialog = false },
            containerColor = Elevated,
            title = { Text("Сортировка", color = TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    MenuSortOrder.entries.forEach { option ->
                        Row(
                            modifier = Modifier.fillMaxWidth()
                                .clip(RoundedCornerShape(11.dp))
                                .clickable {
                                    sortOrder = option
                                    showSortDialog = false
                                }
                                .padding(horizontal = 12.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                option.label,
                                color = if (sortOrder == option) Accent else TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = if (sortOrder == option) FontWeight.SemiBold else FontWeight.Normal
                            )
                            Spacer(Modifier.weight(1f))
                            if (sortOrder == option) {
                                Text("✓", color = Accent, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { showSortDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Background)
                ) {
                    Text("Готово", fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun FavoritesScreen(
    products: List<Food>,
    favorites: List<String>,
    cart: Map<String, Int>,
    onBack: () -> Unit,
    onBrowseMenu: () -> Unit,
    onProduct: (Food) -> Unit,
    onFavorite: (Food) -> Unit,
    onAdd: (Food) -> Unit,
    onRemove: (Food) -> Unit
) {
    val favoriteProducts = products.filter { favorites.contains(it.id) }

    Column(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Filled.ArrowBack, contentDescription = "Назад", tint = TextPrimary)
            }
            Column {
                Text("Избранное", color = TextPrimary, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                Text(
                    if (favoriteProducts.isEmpty()) "Сохранённые блюда появятся здесь"
                    else favoriteProducts.size.toString() + " блюд сохранено",
                    color = TextMuted,
                    fontSize = 11.sp
                )
            }
        }
        if (favoriteProducts.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                EmptyState(
                    title = "Пока ничего нет",
                    subtitle = "Нажимай на сердечко у понравившихся блюд — они соберутся здесь.",
                    action = "Открыть меню",
                    onAction = onBrowseMenu,
                    icon = Icons.Filled.FavoriteBorder
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                items(favoriteProducts, key = { it.id }) { food ->
                    ProductRow(
                        food = food,
                        isFavorite = true,
                        quantity = cart[food.id] ?: 0,
                        onOpen = { onProduct(food) },
                        onFavorite = { onFavorite(food) },
                        onAdd = { onAdd(food) },
                        onRemove = { onRemove(food) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ProductRow(
    food: Food,
    isFavorite: Boolean,
    quantity: Int,
    onOpen: () -> Unit,
    onFavorite: () -> Unit,
    onAdd: () -> Unit,
    onRemove: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onOpen),
        color = SurfaceColor,
        shape = RoundedCornerShape(17.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FoodArtwork(food, Modifier.size(104.dp), large = true)
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(food.name, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(food.description, color = TextMuted, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(food.weight + "  ·  " + food.pieces, color = TextSecondary, fontSize = 10.sp)
                Text(
                    food.price.toString() + " ₽",
                    color = TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                IconButton(onClick = onFavorite, modifier = Modifier.size(40.dp)) {
                    Icon(
                        if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = if (isFavorite) "Убрать из избранного" else "Добавить в избранное",
                        tint = if (isFavorite) Accent else TextSecondary,
                        modifier = Modifier.size(19.dp)
                    )
                }
                if (quantity > 0) {
                    CompactQuantityControl(
                        quantity = quantity,
                        onMinus = onRemove,
                        onPlus = onAdd
                    )
                } else {
                    AddButton(onAdd)
                }
            }
        }
    }
}

@Composable
private fun ProductDetailsScreen(
    food: Food,
    quantity: Int,
    isFavorite: Boolean,
    onBack: () -> Unit,
    onFavorite: () -> Unit,
    onAdd: () -> Unit,
    onRemove: () -> Unit
) {
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Filled.ArrowBack, contentDescription = "Назад", tint = TextPrimary)
            }
            Text("Блюдо", color = TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.weight(1f))
            IconButton(onClick = onFavorite) {
                Icon(
                    if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    contentDescription = "В избранное",
                    tint = if (isFavorite) Accent else TextPrimary
                )
            }
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)
        ) {
            FoodArtwork(food, Modifier.fillMaxWidth().height(245.dp), large = true)
            Spacer(Modifier.height(18.dp))
            Text(food.name, color = TextPrimary, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Text(food.description, color = TextSecondary, fontSize = 14.sp)
            Spacer(Modifier.height(15.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                InfoPill(food.weight)
                InfoPill(food.pieces)
            }
            Spacer(Modifier.height(24.dp))
            Text("Состав", color = TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Text(food.description + ". Подробный состав и сведения об аллергенах будут добавлены по данным ресторана.", color = TextSecondary, fontSize = 13.sp, lineHeight = 19.sp)
            Spacer(Modifier.height(18.dp))
            Surface(color = SurfaceColor, shape = RoundedCornerShape(15.dp)) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Info, contentDescription = null, tint = Accent)
                    Spacer(Modifier.width(9.dp))
                    Text("Информация о блюде демонстрационная.", color = TextSecondary, fontSize = 11.sp)
                }
            }
            Spacer(Modifier.height(24.dp))
        }
        Surface(color = SurfaceColor) {
            Row(
                Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                QuantityControl(quantity = maxOf(1, quantity), onMinus = onRemove, onPlus = onAdd)
                Spacer(Modifier.weight(1f))
                Text(food.price.toString() + " ₽", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(12.dp))
                Button(
                    onClick = onAdd,
                    colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Background),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Text("В корзину", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
private fun InfoPill(text: String) {
    Surface(color = Elevated, shape = RoundedCornerShape(12.dp)) {
        Text(text, color = TextSecondary, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp))
    }
}

@Composable
private fun QuantityControl(quantity: Int, onMinus: () -> Unit, onPlus: () -> Unit) {
    Surface(color = Elevated, shape = RoundedCornerShape(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onMinus, modifier = Modifier.size(38.dp)) {
                Icon(Icons.Filled.Remove, contentDescription = "Уменьшить", tint = TextPrimary)
            }
            Text(quantity.toString(), color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            IconButton(onClick = onPlus, modifier = Modifier.size(38.dp)) {
                Icon(Icons.Filled.Add, contentDescription = "Увеличить", tint = Accent)
            }
        }
    }
}

@Composable
private fun CartScreen(
    items: List<Pair<Food, Int>>,
    total: Int,
    draft: OrderDraft,
    onDraftChange: (OrderDraft) -> Unit,
    onBackToMenu: () -> Unit,
    onCheckout: () -> Unit,
    onAdd: (Food) -> Unit,
    onRemove: (Food) -> Unit,
    onDelete: (Food) -> Unit,
    onClear: () -> Unit
) {
    var showClearDialog by remember { mutableStateOf(false) }
    val itemCount = items.sumOf { it.second }

    Column(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().statusBarsPadding()
                .padding(start = 16.dp, end = 12.dp, top = 14.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Корзина", color = TextPrimary, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                Text(
                    if (itemCount == 0) "Пока нет выбранных блюд"
                    else "$itemCount поз. · ${items.size} наимен.",
                    color = TextMuted,
                    fontSize = 11.sp
                )
            }
            if (items.isNotEmpty()) {
                Text(
                    "Очистить",
                    color = Color(0xFFE78378),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clip(RoundedCornerShape(9.dp))
                        .clickable { showClearDialog = true }
                        .padding(horizontal = 8.dp, vertical = 9.dp)
                )
            }
        }

        if (items.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                EmptyState(
                    title = "Корзина пока пуста",
                    subtitle = "Добавьте любимые блюда из меню, и они появятся здесь.",
                    action = "Перейти в меню",
                    onAction = onBackToMenu
                )
            }
        } else {
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                items.forEach { (food, quantity) ->
                    Surface(color = SurfaceColor, shape = RoundedCornerShape(16.dp)) {
                        Row(
                            Modifier.fillMaxWidth().padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FoodArtwork(food, Modifier.size(76.dp))
                            Spacer(Modifier.width(10.dp))
                            Column(
                                Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    food.name,
                                    color = TextPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    food.price.toString() + " ₽ за шт. · " + food.weight,
                                    color = TextMuted,
                                    fontSize = 10.sp
                                )
                                Text(
                                    (food.price * quantity).toString() + " ₽",
                                    color = Accent,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                IconButton(
                                    onClick = { onDelete(food) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.DeleteOutline,
                                        contentDescription = "Удалить блюдо",
                                        tint = TextMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                QuantityControl(
                                    quantity,
                                    onMinus = { onRemove(food) },
                                    onPlus = { onAdd(food) }
                                )
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text(
                        "КОММЕНТАРИЙ К ЗАКАЗУ",
                        color = TextMuted,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    OutlinedTextField(
                        value = draft.orderComment,
                        onValueChange = { onDraftChange(draft.copy(orderComment = it.take(300))) },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = {
                            Text(
                                "Например: не класть васаби, соус отдельно…",
                                color = TextMuted,
                                fontSize = 12.sp
                            )
                        },
                        minLines = 2,
                        maxLines = 4,
                        supportingText = {
                            Text(
                                "${draft.orderComment.length}/300",
                                color = TextMuted,
                                modifier = Modifier.fillMaxWidth(),
                                textAlign = androidx.compose.ui.text.style.TextAlign.End
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Accent,
                            unfocusedBorderColor = Stroke,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            focusedContainerColor = SurfaceColor,
                            unfocusedContainerColor = SurfaceColor,
                            cursorColor = Accent
                        )
                    )
                }

                Surface(color = SurfaceColor, shape = RoundedCornerShape(15.dp)) {
                    Row(
                        Modifier.fillMaxWidth().padding(13.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            Icons.Filled.Info,
                            contentDescription = null,
                            tint = Accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(9.dp))
                        Text(
                            "Промокоды и скидки появятся после подключения подтверждённых акций Sushi_Time.",
                            color = TextMuted,
                            fontSize = 11.sp,
                            lineHeight = 16.sp
                        )
                    }
                }

                Surface(color = SurfaceColor, shape = RoundedCornerShape(16.dp)) {
                    Column(
                        Modifier.padding(15.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SummaryRow("Блюд в корзине", itemCount.toString() + " шт.")
                        SummaryRow("Сумма товаров", total.toString() + " ₽")
                        SummaryRow("Доставка", "Уточняется по адресу")
                        Divider(color = Stroke)
                        SummaryRow("Итого без доставки", total.toString() + " ₽", emphasize = true)
                        Text(
                            "Стоимость доставки будет указана после подключения зон и тарифов.",
                            color = TextMuted,
                            fontSize = 10.sp,
                            lineHeight = 14.sp
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
            }

            Surface(color = Background) {
                Column(
                    Modifier.fillMaxWidth().navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Button(
                        onClick = onCheckout,
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Accent,
                            contentColor = Background
                        ),
                        shape = RoundedCornerShape(15.dp)
                    ) {
                        Text(
                            "Перейти к оформлению  ·  $total ₽",
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        "Доставка рассчитывается отдельно",
                        color = TextMuted,
                        fontSize = 10.sp,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )
                }
            }
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            containerColor = Elevated,
            title = { Text("Очистить корзину?", color = TextPrimary) },
            text = {
                Text(
                    "Все выбранные блюда и комментарий к заказу будут удалены.",
                    color = TextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showClearDialog = false
                        onClear()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Accent,
                        contentColor = Background
                    )
                ) { Text("Очистить") }
            },
            dismissButton = {
                Button(
                    onClick = { showClearDialog = false },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SurfaceColor,
                        contentColor = TextPrimary
                    )
                ) { Text("Отмена") }
            }
        )
    }
}

@Composable
private fun SummaryRow(label: String, value: String, emphasize: Boolean = false) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            label,
            color = if (emphasize) TextPrimary else TextSecondary,
            fontSize = if (emphasize) 15.sp else 12.sp,
            fontWeight = if (emphasize) FontWeight.Bold else FontWeight.Normal
        )
        Spacer(Modifier.weight(1f))
        Text(
            value,
            color = if (emphasize) Accent else TextPrimary,
            fontSize = if (emphasize) 16.sp else 12.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun CheckoutScreen(
    items: List<Pair<Food, Int>>,
    total: Int,
    draft: OrderDraft,
    onDraftChange: (OrderDraft) -> Unit,
    onBack: () -> Unit
) {
    var showValidationErrors by remember { mutableStateOf(false) }
    var showReviewDialog by remember { mutableStateOf(false) }
    var showDemoNotice by remember { mutableStateOf(false) }
    val validationMessage = OrderDraftValidation.validationMessage(draft)
    val itemCount = items.sumOf { it.second }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().statusBarsPadding()
                .padding(horizontal = 8.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Filled.ArrowBack, contentDescription = "Назад", tint = TextPrimary)
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Оформление заказа", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text("Контакты и способ получения", color = TextMuted, fontSize = 10.sp)
            }
        }

        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(13.dp)
        ) {
            Text("КАК ПОЛУЧИТЬ ЗАКАЗ", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SelectionOption(
                    title = "Доставка",
                    subtitle = "Привезти по адресу",
                    selected = draft.fulfillmentMethod == FulfillmentMethod.DELIVERY,
                    modifier = Modifier.weight(1f),
                    onClick = { onDraftChange(draft.copy(fulfillmentMethod = FulfillmentMethod.DELIVERY)) }
                )
                SelectionOption(
                    title = "Самовывоз",
                    subtitle = "Забрать самостоятельно",
                    selected = draft.fulfillmentMethod == FulfillmentMethod.PICKUP,
                    modifier = Modifier.weight(1f),
                    onClick = { onDraftChange(draft.copy(fulfillmentMethod = FulfillmentMethod.PICKUP)) }
                )
            }

            Text("КОНТАКТЫ", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            CheckoutField(
                label = "Имя получателя",
                value = draft.customerName,
                onValueChange = { onDraftChange(draft.copy(customerName = it.take(60))) },
                placeholder = "Как к вам обращаться?"
            )
            CheckoutField(
                label = "Телефон для связи",
                value = draft.phone,
                onValueChange = { onDraftChange(draft.copy(phone = AuthValidation.normalizePhone(it).take(16))) },
                placeholder = "+49 151 1234 5678",
                keyboardType = KeyboardType.Phone
            )

            if (draft.fulfillmentMethod == FulfillmentMethod.DELIVERY) {
                Text("АДРЕС ДОСТАВКИ", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                CheckoutField(
                    label = "Город, улица и дом",
                    value = draft.address,
                    onValueChange = { onDraftChange(draft.copy(address = it.take(160))) },
                    placeholder = "Например: Берлин, Musterstraße 12"
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CheckoutField(
                        label = "Квартира",
                        value = draft.apartment,
                        onValueChange = { onDraftChange(draft.copy(apartment = it.take(20))) },
                        placeholder = "Кв. 12",
                        modifier = Modifier.weight(1f)
                    )
                    CheckoutField(
                        label = "Подъезд",
                        value = draft.entrance,
                        onValueChange = { onDraftChange(draft.copy(entrance = it.take(20))) },
                        placeholder = "2",
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CheckoutField(
                        label = "Этаж",
                        value = draft.floor,
                        onValueChange = { onDraftChange(draft.copy(floor = it.take(20))) },
                        placeholder = "5",
                        modifier = Modifier.weight(1f)
                    )
                    CheckoutField(
                        label = "Домофон",
                        value = draft.intercom,
                        onValueChange = { onDraftChange(draft.copy(intercom = it.take(30))) },
                        placeholder = "Код",
                        modifier = Modifier.weight(1f)
                    )
                }
                CheckoutField(
                    label = "Комментарий курьеру",
                    value = draft.courierComment,
                    onValueChange = { onDraftChange(draft.copy(courierComment = it.take(200))) },
                    placeholder = "Как найти вход, куда позвонить…",
                    singleLine = false
                )
            }

            Text("ПОЖЕЛАНИЯ К ЗАКАЗУ", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            CheckoutField(
                label = "Комментарий ресторану",
                value = draft.orderComment,
                onValueChange = { onDraftChange(draft.copy(orderComment = it.take(300))) },
                placeholder = "Например: соус отдельно, без палочек…",
                singleLine = false
            )

            Text("СПОСОБ ОПЛАТЫ", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            SelectionOption(
                title = PaymentPreference.CASH_ON_RECEIPT.title,
                subtitle = "Предпочтение для макета заказа",
                selected = draft.paymentPreference == PaymentPreference.CASH_ON_RECEIPT,
                modifier = Modifier.fillMaxWidth(),
                onClick = { onDraftChange(draft.copy(paymentPreference = PaymentPreference.CASH_ON_RECEIPT)) }
            )
            SelectionOption(
                title = PaymentPreference.CARD_ON_RECEIPT.title,
                subtitle = "Предпочтение для макета заказа",
                selected = draft.paymentPreference == PaymentPreference.CARD_ON_RECEIPT,
                modifier = Modifier.fillMaxWidth(),
                onClick = { onDraftChange(draft.copy(paymentPreference = PaymentPreference.CARD_ON_RECEIPT)) }
            )
            DemoNotice(
                "Пока демонстрационное оформление",
                "Выбор способа оплаты сохраняется только в форме. Оплата, расписание кухни и отправка заказа подключаются вместе с backend Sushi_Time."
            )

            if (showValidationErrors && validationMessage != null) {
                Text(
                    validationMessage,
                    color = Color(0xFFEF7770),
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )
            }

            Surface(color = SurfaceColor, shape = RoundedCornerShape(16.dp)) {
                Column(
                    Modifier.padding(15.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    Text("ВАШ ЗАКАЗ", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    items.forEach { (food, quantity) ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                food.name + " × " + quantity,
                                color = TextSecondary,
                                fontSize = 12.sp,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                (food.price * quantity).toString() + " ₽",
                                color = TextPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    Divider(color = Stroke)
                    SummaryRow("Блюд", "$itemCount шт.")
                    SummaryRow("Сумма товаров", "$total ₽")
                    SummaryRow("Доставка", "Уточняется")
                    SummaryRow("Итого без доставки", "$total ₽", emphasize = true)
                }
            }
            Spacer(Modifier.height(12.dp))
        }

        Surface(color = Background) {
            Column(
                Modifier.fillMaxWidth().navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Button(
                    onClick = {
                        showValidationErrors = true
                        if (OrderDraftValidation.canReview(draft)) showReviewDialog = true
                    },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Accent,
                        contentColor = Background
                    ),
                    shape = RoundedCornerShape(15.dp)
                ) {
                    Text("Проверить заказ  ·  $total ₽", fontWeight = FontWeight.Bold)
                }
                Text(
                    "Это ещё не отправка заказа в ресторан",
                    color = TextMuted,
                    fontSize = 10.sp,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            }
        }
    }

    if (showReviewDialog) {
        AlertDialog(
            onDismissRequest = { showReviewDialog = false },
            containerColor = Elevated,
            title = { Text("Проверьте заказ", color = TextPrimary) },
            text = {
                Column(
                    Modifier.heightIn(max = 430.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Text("Получение: ${draft.fulfillmentMethod.title}", color = TextPrimary, fontSize = 13.sp)
                    Text("Получатель: ${draft.customerName}", color = TextSecondary, fontSize = 12.sp)
                    Text("Телефон: ${draft.phone}", color = TextSecondary, fontSize = 12.sp)
                    if (draft.fulfillmentMethod == FulfillmentMethod.DELIVERY) {
                        Text("Адрес: ${draft.address}", color = TextSecondary, fontSize = 12.sp)
                        val details = listOfNotNull(
                            draft.apartment.takeIf { it.isNotBlank() }?.let { "Кв. $it" },
                            draft.entrance.takeIf { it.isNotBlank() }?.let { "подъезд $it" },
                            draft.floor.takeIf { it.isNotBlank() }?.let { "этаж $it" },
                            draft.intercom.takeIf { it.isNotBlank() }?.let { "домофон $it" }
                        )
                        if (details.isNotEmpty()) {
                            Text(details.joinToString(" · "), color = TextSecondary, fontSize = 11.sp)
                        }
                        if (draft.courierComment.isNotBlank()) {
                            Text("Курьеру: ${draft.courierComment}", color = TextSecondary, fontSize = 12.sp)
                        }
                    }
                    if (draft.orderComment.isNotBlank()) {
                        Text("Комментарий к заказу: ${draft.orderComment}", color = TextSecondary, fontSize = 12.sp)
                    }
                    Text("Оплата: ${draft.paymentPreference.title}", color = TextSecondary, fontSize = 12.sp)
                    Divider(color = Stroke)
                    items.forEach { (food, quantity) ->
                        Text(
                            "${food.name} × $quantity — ${food.price * quantity} ₽",
                            color = TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                    SummaryRow("Итого без доставки", "$total ₽", emphasize = true)
                    DemoNotice(
                        "Заказ не отправлен",
                        "Данные проверены только на устройстве. После подключения сервера появится реальная отправка заказа и подтверждение ресторана."
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { showReviewDialog = false; showDemoNotice = true },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Accent,
                        contentColor = Background
                    )
                ) { Text("Готово") }
            },
            dismissButton = {
                Button(
                    onClick = { showReviewDialog = false },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SurfaceColor,
                        contentColor = TextPrimary
                    )
                ) { Text("Изменить") }
            }
        )
    }

    if (showDemoNotice) {
        AlertDialog(
            onDismissRequest = { showDemoNotice = false },
            containerColor = Elevated,
            title = { Text("Проверка пройдена", color = TextPrimary) },
            text = {
                Text(
                    "Форма заказа заполнена. Корзина сохранена, но заказ не отправлен и оплата не выполнена — это локальный демонстрационный режим.",
                    color = TextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = { showDemoNotice = false },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Accent,
                        contentColor = Background
                    )
                ) { Text("Понятно") }
            }
        )
    }
}

@Composable
private fun SelectionOption(
    title: String,
    subtitle: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier.clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick),
        color = if (selected) Color(0xFF3A251E) else SurfaceColor,
        shape = RoundedCornerShape(14.dp),
        border = androidx.compose.foundation.BorderStroke(
            width = 1.dp,
            color = if (selected) Accent else Stroke
        )
    ) {
        Row(
            Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(title, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Text(subtitle, color = TextMuted, fontSize = 10.sp)
            }
            if (selected) {
                Icon(Icons.Filled.Info, contentDescription = "Выбрано", tint = Accent, modifier = Modifier.size(17.dp))
            }
        }
    }
}

@Composable
private fun CheckoutField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text,
    singleLine: Boolean = true
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, color = TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = singleLine,
            maxLines = if (singleLine) 1 else 4,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            placeholder = { Text(placeholder, color = TextMuted, fontSize = 12.sp) },
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Accent,
                unfocusedBorderColor = Stroke,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
                focusedContainerColor = SurfaceColor,
                unfocusedContainerColor = SurfaceColor,
                cursorColor = Accent
            )
        )
    }
}


@Composable
private fun OrdersScreen() {
    Column(Modifier.fillMaxSize()) {
        ScreenHeader("Мои заказы")
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            EmptyState(
                title = "Заказов пока нет",
                subtitle = "Когда вы оформите первый заказ, здесь появится его статус и история."
            )
        }
    }
}

@Composable
private fun ProfileScreen(
    favoriteCount: Int,
    demoProfileActive: Boolean,
    profileName: String,
    onSignIn: () -> Unit,
    onEditProfile: () -> Unit,
    onFavorites: () -> Unit,
    onOrders: () -> Unit
) {
    var dialogTitle by remember { mutableStateOf<String?>(null) }
    var dialogMessage by remember { mutableStateOf("") }
    val showInfo: (String, String) -> Unit = { title, message ->
        dialogTitle = title
        dialogMessage = message
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)
    ) {
        ScreenHeader("Профиль", horizontalPadding = 0.dp)
        Spacer(Modifier.height(8.dp))
        Box(
            modifier = Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF42271D), Color(0xFF252124), Color(0xFF1B1B1F))))
                .clickable { if (demoProfileActive) onEditProfile() else onSignIn() }
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(62.dp).clip(CircleShape)
                        .background(Brush.linearGradient(listOf(Accent, Color(0xFF7A351B)))),
                    contentAlignment = Alignment.Center
                ) {
                    if (demoProfileActive) {
                        Text(profileName.trim().take(1).uppercase().ifBlank { "S" }, color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                    } else {
                        Icon(Icons.Filled.Person, contentDescription = null, tint = Color.White, modifier = Modifier.size(32.dp))
                    }
                }
                Spacer(Modifier.width(13.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(if (demoProfileActive) profileName else "Гость Sushi_Time", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text(if (demoProfileActive) "Локальный демо-профиль" else "Создайте профиль для тестирования", color = TextSecondary, fontSize = 11.sp)
                    Text(
                        if (demoProfileActive) "Редактировать профиль  →" else "Войти или создать профиль  →",
                        color = Accent, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 3.dp)
                    )
                }
                Icon(Icons.Filled.KeyboardArrowRight, contentDescription = null, tint = TextSecondary)
            }
        }

        Spacer(Modifier.height(22.dp))
        Text("МОЙ АККАУНТ", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.1.sp)
        Spacer(Modifier.height(9.dp))
        ProfileMenuRow(
            title = "Мои адреса",
            subtitle = "Адрес доставки и география",
            icon = Icons.Filled.LocationOn,
            onClick = { showInfo("Мои адреса", "Раздел адресов появится после подключения сервера и настройки фактических зон доставки Sushi_Time.") }
        )
        ProfileMenuRow(
            title = "Избранные блюда",
            subtitle = if (favoriteCount == 0) "Пока нет сохранённых блюд" else "$favoriteCount блюд сохранено",
            icon = Icons.Filled.FavoriteBorder,
            trailing = if (favoriteCount > 0) favoriteCount.toString() else null,
            onClick = onFavorites
        )
        ProfileMenuRow(
            title = "История заказов",
            subtitle = "Текущие и завершённые заказы",
            icon = Icons.Filled.ReceiptLong,
            onClick = onOrders
        )

        Spacer(Modifier.height(18.dp))
        Text("ПОМОЩЬ И ИНФОРМАЦИЯ", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.1.sp)
        Spacer(Modifier.height(9.dp))
        ProfileMenuRow(
            title = "Уведомления",
            subtitle = "Статусы заказов и новости",
            icon = Icons.Filled.NotificationsNone,
            onClick = { showInfo("Уведомления", "Настройки push-уведомлений подключим вместе с сервером и системой заказов. Важные сервисные уведомления будут отделены от рекламных.") }
        )
        ProfileMenuRow(
            title = "Поддержка",
            subtitle = "Помощь по заказам и доставке",
            icon = Icons.Filled.Info,
            onClick = { showInfo("Поддержка", "Контакты и форма обращения появятся после подтверждения официальных каналов поддержки Sushi_Time.") }
        )
        ProfileMenuRow(
            title = "О приложении",
            subtitle = "Sushi_Time · версия 0.4.5",
            icon = Icons.Filled.Storefront,
            onClick = { showInfo("Sushi_Time", "Версия 0.4.5 — каталог блюд загружается из отдельного проекта Supabase с локальным резервом при отсутствии сети. Корзина, избранное, демо-профиль и проверка заказа пока работают локально; реальные SMS и отправка заказа ещё не подключены.") }
        )

        Spacer(Modifier.height(14.dp))
        Text("Sushi_Time  ·  сделано с заботой о вкусе", color = TextMuted, fontSize = 10.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
        Spacer(Modifier.height(12.dp))
    }

    if (dialogTitle != null) {
        AlertDialog(
            onDismissRequest = { dialogTitle = null },
            containerColor = Elevated,
            title = { Text(dialogTitle.orEmpty(), color = TextPrimary, fontWeight = FontWeight.Bold) },
            text = { Text(dialogMessage, color = TextSecondary, fontSize = 13.sp, lineHeight = 19.sp) },
            confirmButton = {
                Button(onClick = { dialogTitle = null }, colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Background)) {
                    Text("Понятно", fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

private enum class AuthStep { PHONE, CODE, REGISTER }

@Composable
private fun AuthFlowScreen(
    onBack: () -> Unit,
    onComplete: (name: String, phone: String) -> Unit
) {
    var step by remember { mutableStateOf(AuthStep.PHONE) }
    var phone by remember { mutableStateOf("+") }
    var code by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = {
                when (step) {
                    AuthStep.PHONE -> onBack()
                    AuthStep.CODE -> { step = AuthStep.PHONE; error = null }
                    AuthStep.REGISTER -> { step = AuthStep.CODE; error = null }
                }
            }) {
                Icon(Icons.Filled.ArrowBack, contentDescription = "Назад", tint = TextPrimary)
            }
            Column {
                Text("Sushi_Time", color = TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Text("Личный профиль", color = TextMuted, fontSize = 10.sp)
            }
        }

        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Spacer(Modifier.height(12.dp))
            Box(
                Modifier.size(66.dp).clip(RoundedCornerShape(20.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF4A2517), Color(0xFF171719)))),
                contentAlignment = Alignment.Center
            ) { Text("🍣", fontSize = 34.sp) }

            when (step) {
                AuthStep.PHONE -> {
                    Text("Вход или регистрация", color = TextPrimary, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                    Text("Укажи номер телефона в международном формате. Он понадобится для связи по заказу.", color = TextSecondary, fontSize = 13.sp, lineHeight = 19.sp)
                    Text("НОМЕР ТЕЛЕФОНА", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = AuthValidation.normalizePhone(it).take(16); error = null },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        placeholder = { Text("+49 151 1234 5678", color = TextMuted) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Accent, unfocusedBorderColor = Stroke,
                            focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary,
                            focusedContainerColor = SurfaceColor, unfocusedContainerColor = SurfaceColor,
                            cursorColor = Accent
                        )
                    )
                    if (error != null) Text(error.orEmpty(), color = Color(0xFFEF4444), fontSize = 11.sp)
                    Button(
                        onClick = {
                            if (AuthValidation.isValidPhone(phone)) {
                                phone = AuthValidation.normalizePhone(phone)
                                step = AuthStep.CODE
                                error = null
                            } else error = "Проверь номер: нужен код страны и 10–15 цифр."
                        },
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        enabled = AuthValidation.isValidPhone(phone),
                        colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Background, disabledContainerColor = Elevated, disabledContentColor = TextMuted),
                        shape = RoundedCornerShape(15.dp)
                    ) { Text("Продолжить", fontWeight = FontWeight.Bold) }
                    DemoNotice("Демонстрационный режим", "Реальное SMS пока не отправляется. На следующем экране будет показан тестовый код.")
                }
                AuthStep.CODE -> {
                    Text("Подтверждение номера", color = TextPrimary, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                    Text("Введи шестизначный код для номера $phone.", color = TextSecondary, fontSize = 13.sp, lineHeight = 19.sp)
                    OutlinedTextField(
                        value = code,
                        onValueChange = { code = it.filter(Char::isDigit).take(6); error = null },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        placeholder = { Text("000000", color = TextMuted) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Accent, unfocusedBorderColor = Stroke,
                            focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary,
                            focusedContainerColor = SurfaceColor, unfocusedContainerColor = SurfaceColor,
                            cursorColor = Accent
                        )
                    )
                    if (error != null) Text(error.orEmpty(), color = Color(0xFFEF4444), fontSize = 11.sp)
                    DemoNotice("Тестовый код: 000000", "Это локальная проверка интерфейса. Номер не подтверждается SMS-сервисом и не создаёт реальный аккаунт.")
                    Button(
                        onClick = {
                            if (AuthValidation.isValidCode(code) && code == AuthValidation.DEMO_CODE) {
                                step = AuthStep.REGISTER
                                error = null
                            } else error = "Неверный код. Для теста введи 000000."
                        },
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        enabled = AuthValidation.isValidCode(code),
                        colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Background, disabledContainerColor = Elevated, disabledContentColor = TextMuted),
                        shape = RoundedCornerShape(15.dp)
                    ) { Text("Подтвердить код", fontWeight = FontWeight.Bold) }
                    Text(
                        "Изменить номер", color = Accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.align(Alignment.CenterHorizontally).clickable { step = AuthStep.PHONE; code = ""; error = null }.padding(8.dp)
                    )
                }
                AuthStep.REGISTER -> {
                    Text("Как к тебе обращаться?", color = TextPrimary, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                    Text("Имя будет отображаться в твоём локальном профиле Sushi_Time.", color = TextSecondary, fontSize = 13.sp, lineHeight = 19.sp)
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it.take(60); error = null },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        placeholder = { Text("Твоё имя", color = TextMuted) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Accent, unfocusedBorderColor = Stroke,
                            focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary,
                            focusedContainerColor = SurfaceColor, unfocusedContainerColor = SurfaceColor,
                            cursorColor = Accent
                        )
                    )
                    if (error != null) Text(error.orEmpty(), color = Color(0xFFEF4444), fontSize = 11.sp)
                    DemoNotice("Сохранение на устройстве", "Пока создаётся только демонстрационный профиль. Он не синхронизируется с другими устройствами.")
                    Button(
                        onClick = {
                            if (AuthValidation.isValidName(name)) onComplete(name.trim(), phone)
                            else error = "Введи имя длиной от 2 до 60 символов."
                        },
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        enabled = AuthValidation.isValidName(name),
                        colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Background, disabledContainerColor = Elevated, disabledContentColor = TextMuted),
                        shape = RoundedCornerShape(15.dp)
                    ) { Text("Создать демо-профиль", fontWeight = FontWeight.Bold) }
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun ProfileEditScreen(
    initialName: String,
    sessionPhone: String,
    onBack: () -> Unit,
    onSave: (String) -> Unit,
    onSignOut: () -> Unit
) {
    var name by remember(initialName) { mutableStateOf(initialName) }
    var showSignOutDialog by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, contentDescription = "Назад", tint = TextPrimary) }
            Text("Редактирование профиля", color = TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Spacer(Modifier.height(12.dp))
            Text("Твоё имя", color = TextPrimary, fontSize = 21.sp, fontWeight = FontWeight.Bold)
            Text("Измени имя, которое отображается в приложении.", color = TextSecondary, fontSize = 13.sp)
            OutlinedTextField(
                value = name, onValueChange = { name = it.take(60) },
                modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("Имя") },
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Accent, unfocusedBorderColor = Stroke,
                    focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary,
                    focusedContainerColor = SurfaceColor, unfocusedContainerColor = SurfaceColor,
                    cursorColor = Accent
                )
            )
            Surface(color = SurfaceColor, shape = RoundedCornerShape(14.dp)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("Телефон", color = TextMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    Text(if (sessionPhone.isNotBlank()) sessionPhone else "Не сохранён в локальном демо-профиле", color = TextPrimary, fontSize = 13.sp)
                    Text("Для изменения номера и его подтверждения потребуется реальный SMS-сервис.", color = TextMuted, fontSize = 10.sp, lineHeight = 15.sp)
                }
            }
            DemoNotice("Локальный профиль", "Имя сохраняется только на этом устройстве. Настоящая авторизация, защита сессии и облачная синхронизация ещё не подключены.")
            Button(
                onClick = { if (AuthValidation.isValidName(name)) onSave(name.trim()) },
                enabled = AuthValidation.isValidName(name),
                modifier = Modifier.fillMaxWidth().height(52.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Background, disabledContainerColor = Elevated, disabledContentColor = TextMuted),
                shape = RoundedCornerShape(15.dp)
            ) { Text("Сохранить изменения", fontWeight = FontWeight.Bold) }
            Button(
                onClick = { showSignOutDialog = true },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Elevated, contentColor = Color(0xFFEF7770)),
                shape = RoundedCornerShape(15.dp)
            ) { Text("Выйти из демо-профиля", fontWeight = FontWeight.SemiBold) }
        }
    }

    if (showSignOutDialog) {
        AlertDialog(
            onDismissRequest = { showSignOutDialog = false },
            containerColor = Elevated,
            title = { Text("Выйти из профиля?", color = TextPrimary) },
            text = { Text("Имя профиля будет удалено с этого устройства. Корзина и избранное останутся на месте.", color = TextSecondary) },
            confirmButton = {
                Button(onClick = { showSignOutDialog = false; onSignOut() }, colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Background)) {
                    Text("Выйти")
                }
            },
            dismissButton = {
                Button(onClick = { showSignOutDialog = false }, colors = ButtonDefaults.buttonColors(containerColor = SurfaceColor, contentColor = TextPrimary)) {
                    Text("Отмена")
                }
            }
        )
    }
}

@Composable
private fun DemoNotice(title: String, message: String) {
    Surface(modifier = Modifier.fillMaxWidth(), color = SurfaceColor, shape = RoundedCornerShape(14.dp)) {
        Row(Modifier.padding(13.dp), verticalAlignment = Alignment.Top) {
            Icon(Icons.Filled.Info, contentDescription = null, tint = Accent, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(9.dp))
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(title, color = Accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Text(message, color = TextSecondary, fontSize = 11.sp, lineHeight = 16.sp)
            }
        }
    }
}

@Composable
private fun ProfileMenuRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    trailing: String? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth()
            .padding(bottom = 8.dp)
            .clip(RoundedCornerShape(15.dp))
            .background(SurfaceColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(Elevated),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = Accent, modifier = Modifier.size(19.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = TextMuted, fontSize = 10.sp)
        }
        if (!trailing.isNullOrBlank()) {
            Text(
                trailing,
                color = Background,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.clip(CircleShape).background(Accent).padding(horizontal = 7.dp, vertical = 4.dp)
            )
            Spacer(Modifier.width(6.dp))
        }
        Icon(Icons.Filled.KeyboardArrowRight, contentDescription = null, tint = TextMuted)
    }
}

@Composable
private fun ScreenHeader(title: String, horizontalPadding: androidx.compose.ui.unit.Dp = 16.dp) {
    Row(
        Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = horizontalPadding, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, color = TextPrimary, fontSize = 24.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun EmptyState(
    title: String,
    subtitle: String,
    action: String? = null,
    onAction: (() -> Unit)? = null,
    icon: ImageVector = Icons.Filled.ShoppingCart
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            Modifier.size(76.dp).clip(CircleShape).background(Elevated),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = Accent, modifier = Modifier.size(32.dp))
        }
        Text(title, color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Text(subtitle, color = TextMuted, fontSize = 12.sp, lineHeight = 18.sp, maxLines = 4)
        if (action != null && onAction != null) {
            Button(
                onClick = onAction,
                colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Background),
                shape = RoundedCornerShape(13.dp)
            ) {
                Text(action, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }
    }
}
